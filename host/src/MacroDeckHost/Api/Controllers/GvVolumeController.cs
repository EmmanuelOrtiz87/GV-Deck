using MacroDeckHost.Application.HostLocking;
using MacroDeckHost.Auth;
using MacroDeckHost.Integrations.System.Volume;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace MacroDeckHost.Api.Controllers;

[ApiController]
[Route("api/gv-volume")]
[Authorize(Policy = AuthPolicies.ClientAccess)]
[ResponseCache(NoStore = true)]
public sealed class GvVolumeController(IVolumeService volume, IHostLockState host) : ControllerBase
{
	public sealed record VolumeChange(int? Level);

	[HttpGet]
	public async Task<IActionResult> Read(CancellationToken ct)
	{
		if (host.IsLocked) return StatusCode(423);
		if (!volume.IsSupported || await volume.GetVolumeAsync(AudioTarget.DefaultOutput, ct) is not { } level)
			return StatusCode(503);
		return Ok(new { level = (int)MathF.Round(level * 100) });
	}

	[HttpPost]
	public async Task<IActionResult> Write(VolumeChange request, CancellationToken ct)
	{
		if (host.IsLocked) return StatusCode(423);
		if (request.Level is not (>= 0 and <= 100)) return BadRequest();
		if (!volume.IsSupported || !await volume.SetVolumeAsync(AudioTarget.DefaultOutput, request.Level.Value / 100f, ct))
			return StatusCode(503);
		return await Read(ct);
	}
}
