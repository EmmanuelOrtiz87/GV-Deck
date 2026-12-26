using System.Runtime.InteropServices;
using MacroDeckHost.Application.Auth;
using MacroDeckHost.Application.HostLocking;
using MacroDeckHost.Application.MusicPlayer;
using MacroDeckHost.Auth;
using MacroDeckHost.Integrations.Keyboard.Native;
using MacroDeckHost.Integrations.System.Volume;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace MacroDeckHost.Api.Controllers;

[ApiController]
[Route("api/gv-live")]
[Authorize(Policy = AuthPolicies.ClientAccess)]
[ResponseCache(NoStore = true, Location = ResponseCacheLocation.None)]
public sealed partial class GvLiveController(IHostLockState host, IVolumeService volume, IMusicPlayerStateCache music) : ControllerBase
{
	public sealed record Command(string Id, string Action);

	private IActionResult? Denied()
	{
		if (!Request.IsHttps || !Request.Headers.Authorization.ToString().StartsWith("Bearer ", StringComparison.OrdinalIgnoreCase)
			|| !Guid.TryParse(User.FindFirst(AuthDefaults.DeviceClaim)?.Value, out var id) || id == Guid.Empty)
			return Forbid();
		return host.IsLocked ? StatusCode(423) : null;
	}

	[HttpPost]
	public async Task<IActionResult> Read(CancellationToken ct)
	{
		if (Denied() is { } failure) return failure;
		float? level = null;
		bool? muted = null;
		if (volume.IsSupported)
		{
			try
			{
				level = await volume.GetVolumeAsync(AudioTarget.DefaultOutput, ct);
				muted = await volume.GetMuteAsync(AudioTarget.DefaultOutput, ct);
			}
			catch (COMException) { /* Audio device was disconnected. */ }
		}
		var player = music.GetAll().Where(p => p.IsConnected && !p.IsUnavailable)
			.OrderByDescending(p => p.IsPlaying).FirstOrDefault();
		string? media = player is null ? null : player.IsPlaying ? "▶" : "Ⅱ";
		if (player?.TrackName is { Length: > 0 and <= 70 } track && !track.Any(char.IsControl)
			&& track.IndexOfAny(['/', '\\', ':']) < 0) media += " " + track;
		var app = OperatingSystem.IsWindows() ? new WindowsKeyboardInputProvider().GetForegroundProcessName() : null;
		var (cpu, ram, battery) = GvStats.Sample();
		var telemetry = GvTelemetry.Read();
		var hardware = GvHardware.Read();
		return Denied() ?? Ok(new {
			gpu = hardware.Gpu, gpuC = hardware.GpuC, otherDisk = hardware.OtherDisk,
			disk = telemetry.Disk, rxMbps = telemetry.RxMbps, txMbps = telemetry.TxMbps,
			cpu, ram, battery, muted, media, app, design = GvDesign.Read(),
			volume = level is null ? (int?)null : Math.Clamp((int)MathF.Round(level.Value * 100), 0, 100)
		});
	}
}

internal static class GvStats
{
	private static readonly object Sync = new();
	private static ulong _lastIdle, _lastTotal;
	private static int? _usage;
	private static long _lastTick;

	internal static (int? Cpu, int? Ram, int? Battery) Sample()
	{
		if (!OperatingSystem.IsWindows()) return default;
		lock (Sync)
		{
			if (GetSystemTimes(out var idle, out var kernel, out var user))
			{
				var now = Environment.TickCount64;
				var total = kernel + user;
				if (now - _lastTick > 12000 || total < _lastTotal || idle < _lastIdle)
					_usage = null;
				else if (_lastTotal > 0 && total > _lastTotal)
					_usage = Math.Clamp((int)Math.Round(100 - 100d * (idle - _lastIdle) / (total - _lastTotal)), 0, 100);
				_lastTick = now;
				_lastIdle = idle;
				_lastTotal = total;
			}
			else
			{
				_lastTotal = 0;
				_usage = null;
			}
			var memory = new Memory { Length = 64 };
			int? ram = GlobalMemoryStatusEx(ref memory) ? memory.Load : null;
			int? battery = GetSystemPowerStatus(out var power) && power.Percent <= 100 && (power.Flag & 128) == 0 ? power.Percent : null;
			return (_usage, ram, battery);
		}
	}

	[StructLayout(LayoutKind.Sequential, Size = 64)]
	private struct Memory { public int Length, Load; }
	[StructLayout(LayoutKind.Sequential, Size = 12)]
	private struct Power { public byte Ac, Flag, Percent; }

	[DllImport("kernel32.dll")] private static extern bool GetSystemTimes(out ulong idle, out ulong kernel, out ulong user);
	[DllImport("kernel32.dll")] private static extern bool GlobalMemoryStatusEx(ref Memory status);
	[DllImport("kernel32.dll")] private static extern bool GetSystemPowerStatus(out Power status);
}
