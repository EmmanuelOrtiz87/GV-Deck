using MacroDeckHost.Application.Configuration;

using MacroDeckHost.Auth;

using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Authorization;
using MacroDeckHost.Application.Auth;
using MacroDeckHost.Application.HostLocking;

namespace MacroDeckHost.Api.Controllers;

[ApiController]
[Route("api/gv-phone")]
public sealed class GvPhoneController(IHostLockState host) : ControllerBase
{
    // Only the desktop process on the private listener. Never accept a browser cookie alone.
    private bool Desktop => LoopbackSecret.MatchesHeader(Request.Headers[LoopbackSecret.HeaderName].ToString())
        && LoopbackConnection.IsTrusted(HttpContext);

    public sealed record Panel(int? BatteryLevelPercent, bool Charging, string Orientation,
        int? ScreenBrightnessPercent, Guid Session);
    private sealed record Active(Panel Report, long Seen, string? Command = null);
    private static readonly object Gate = new();
    private static readonly Dictionary<Guid, Active> Phones = new();

    private static void Expire()
    {
        foreach (var id in Phones.Where(p => Environment.TickCount64 - p.Value.Seen > 6500)
                     .Select(p => p.Key).ToArray())
            Phones.Remove(id);
    }

    // Short-lived foreground poll. A command is consumed once, by the same device and panel.
    [HttpPost("panel")]
    [Authorize(Policy = AuthPolicies.ClientAccess)]
    [ResponseCache(NoStore = true, Location = ResponseCacheLocation.None)]
    public IActionResult Report(Panel panel)
    {
        if (!Request.IsHttps || host.IsLocked ||
            !Guid.TryParse(User.FindFirst(AuthDefaults.DeviceClaim)?.Value, out var id)) return Forbid();
        if (panel.Orientation is not ("portrait" or "landscape") || panel.Session == Guid.Empty ||
            panel.BatteryLevelPercent is < 0 or > 100 || panel.ScreenBrightnessPercent is < 0 or > 100)
            return BadRequest();
        lock (Gate)
        {
            Expire();
            Phones.TryGetValue(id, out var previous);
            var operation = previous?.Report.Session == panel.Session ? previous.Command : null;
            Phones[id] = new Active(panel, Environment.TickCount64);
            return Ok(new { operation });
        }
    }

    [HttpGet("history")]
    [ResponseCache(NoStore = true, Location = ResponseCacheLocation.None)]
    public IActionResult History() => Desktop
        ? Ok(MacroDeckHost.Application.Actions.DeckActivityLog.Read()) : Forbid();

    [HttpGet]
    public IActionResult Read()
    {
        if (!Desktop) return Forbid();
        lock (Gate)
        {
            Expire();
            if (host.IsLocked || Phones.Count != 1) return Ok(new { connected = false });
            var (id, active) = Phones.Single();
            var state = active.Report;
            return Ok(new { connected = true, id, state.BatteryLevelPercent, isCharging = state.Charging,
                state.Orientation, state.ScreenBrightnessPercent });
        }
    }

    [HttpPost("{id:guid}/{operation}")]
    public IActionResult Send(Guid id, string operation)
    {
        if (!Desktop || host.IsLocked) return Forbid();
        var command = operation switch
        {
            "vibrate" => "vibrate",
            "portrait" or "landscape" or "automatic" => "orientation:" + operation,
            "25" or "50" or "75" or "100" => "brightness:" + operation,
            _ => null
        };
        if (command is null) return BadRequest();
        lock (Gate)
        {
            Expire();
            if (Phones.Count != 1 || !Phones.TryGetValue(id, out var active) || active.Command != null)
                return Conflict();
            Phones[id] = active with { Command = command };
            return Accepted();
        }
    }
}
