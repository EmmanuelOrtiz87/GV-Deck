using System.Text.Json;
using MacroDeckHost.Application.Auth;
using MacroDeckHost.Application.HostLocking;
using MacroDeckHost.Auth;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace MacroDeckHost.Api.Controllers;

// Separate inbox and outbox. A client can never read another phone's design.
[ApiController, Route("api/gv-studio")]
[Authorize(Policy = AuthPolicies.ClientAccess)]
[ResponseCache(NoStore = true, Location = ResponseCacheLocation.None)]
public sealed class GvStudioController(IHostLockState host) : ControllerBase
{
    [HttpPost, RequestSizeLimit(12582912)]
    public async Task<IActionResult> Exchange([FromBody] JsonElement data, CancellationToken ct)
    {
        if (!Request.IsHttps || !Request.Headers.Authorization.ToString().StartsWith("Bearer ", StringComparison.OrdinalIgnoreCase)
            || !Guid.TryParse(User.FindFirst(AuthDefaults.DeviceClaim)?.Value, out var id) || id == Guid.Empty)
            return Forbid();
        if (host.IsLocked) return StatusCode(423);
        if (data.ValueKind != JsonValueKind.Object) return BadRequest();
        var path = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
            "GVDeck", "Studio", id.ToString("N"));
        if (!data.TryGetProperty("push", out var packet))
        {
            var file = path + ".out";
            if (data.TryGetProperty("since", out var since) && since.ValueKind == JsonValueKind.String)
            {
                // Timestamp is only a cache validator. The authenticated device determines the path.
                if (!System.IO.File.Exists(file)) return Ok(new { revision = "0" });
                var revision = System.IO.File.GetLastWriteTimeUtc(file).Ticks.ToString(System.Globalization.CultureInfo.InvariantCulture);
                if (since.GetString() is "" || since.GetString() == revision) return Ok(new { revision });
                using var content = JsonDocument.Parse(await System.IO.File.ReadAllBytesAsync(file, ct));
                if (host.IsLocked) return StatusCode(423);
                return Ok(new { revision, styles = content.RootElement.Clone() });
            }
            if (!System.IO.File.Exists(file)) return NotFound();
            return PhysicalFile(file, "application/json");
        }
        if (packet.ValueKind != JsonValueKind.Object || !packet.TryGetProperty("styles", out var styles)
            || styles.ValueKind != JsonValueKind.Object || !packet.TryGetProperty("layout", out var layout)
            || layout.ValueKind != JsonValueKind.Array || layout.GetArrayLength() > 256) return BadRequest();
        Directory.CreateDirectory(Path.GetDirectoryName(path)!);
        string temp = path + Guid.NewGuid().ToString("N") + ".tmp";
        try
        {
            await System.IO.File.WriteAllTextAsync(temp, packet.GetRawText(), ct);
            if (host.IsLocked) return StatusCode(423);
            System.IO.File.Move(temp, path + ".in", true);
        }
        finally { System.IO.File.Delete(temp); }
        return Ok(new { saved = true });
    }
}
