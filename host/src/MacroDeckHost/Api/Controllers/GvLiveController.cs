using System.Text.Json;
using System.ComponentModel;
using System.Diagnostics;
using System.Net.NetworkInformation;
using System.Security.Principal;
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
		var ports = GvTool.Ports();
		var tools = await Task.WhenAll(GvTool.List.Select(tool => tool.Inspect(ports, ct)));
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
		var agents = GvTool.Agents();
		return Denied() ?? Ok(new {
			cpu, ram, battery, muted, media, app, tools, agents, design = GvDesign.Read(), activity = GvActivity.Read(@"C:\Workspace_local\gentle-vanguard\.session", agents, DateTimeOffset.UtcNow),
			volume = level is null ? (int?)null : Math.Clamp((int)MathF.Round(level.Value * 100), 0, 100)
		});
	}

	private static readonly SemaphoreSlim Gate = new(1, 1);
	private static long _next;

	[HttpPost("control")]
	public async Task<IActionResult> Control(Command request, CancellationToken ct)
	{
		if (Denied() is { } failure) return failure;
		var tool = GvTool.List.SingleOrDefault(t => t.Id == request.Id);
		if (tool is null || request.Action is not ("start" or "open")) return BadRequest();
		if (!await Gate.WaitAsync(0, ct)) return StatusCode(429);
		try
		{
			if (Environment.TickCount64 < _next) return StatusCode(429);
			var current = await tool.Inspect(GvTool.Ports(), ct);
			if (current.Action != request.Action) return Conflict();
			if (Denied() is { } blocked) return blocked;
			ct.ThrowIfCancellationRequested();
			_next = Environment.TickCount64 + 4000;
			using var launched = Process.Start(tool.Launch(current));
			return Ok(new { success = launched != null || current.Action == "open" });
		}
		catch (Win32Exception) { return StatusCode(503); }
		finally { Gate.Release(); }
	}
}

// Only fixed local applications. A foreign listener must neither open nor trigger a second launch.
internal sealed class GvTool(string id, string name, int port, string title, string? script)
{
	internal static string[] Agents()
	{
		try
		{
			return Directory.EnumerateFiles(@"C:\Workspace_local\gentle-vanguard\.opencode\agents", "*.md")
				.Select(Path.GetFileNameWithoutExtension).OfType<string>()
				.Where(name => name.Length is > 0 and <= 60 && name.All(c => c is >= 'a' and <= 'z' or >= '0' and <= '9' or '_' or '-'))
				.Order(StringComparer.Ordinal).Take(40).ToArray();
		}
		catch (IOException) { return []; }
		catch (UnauthorizedAccessException) { return []; }
	}

	internal static readonly GvTool[] List = [
		new("command", "Command Center", 8090, "GentleVanguard — Command Center", null),
		new("agenda", "GV Agenda", 4196, "GV Agenda — GentleVanguard", "server/server.mjs"),
		new("music", "Gentle Music", 1420, "Gentle Music · GentleVanguard", "node_modules/vite/bin/vite.js")
	];
	internal string Id => id;
	internal sealed record State(string Id, string Name, bool Online, string Action);
	private static readonly HttpClient Client = new(new SocketsHttpHandler {
		AllowAutoRedirect = false, UseProxy = false, UseCookies = false
	}) { Timeout = TimeSpan.FromMilliseconds(850), MaxResponseContentBufferSize = 512 * 1024 };
	private string Url => $"http://127.0.0.1:{port}/";
	private string DirectoryPath => Path.Combine(@"C:\Workspace_local\gentle-vanguard\apps", "gv-" + id);
	private static readonly string Node = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles), "nodejs", "node.exe");

	internal static HashSet<int> Ports() => IPGlobalProperties.GetIPGlobalProperties().GetActiveTcpListeners()
		.Select(endpoint => endpoint.Port).ToHashSet();

	internal async Task<State> Inspect(HashSet<int> ports, CancellationToken ct)
	{
		if (!ports.Contains(port))
		{
			if (OperatingSystem.IsWindows() && script != null && File.Exists(Node) && File.Exists(Path.Combine(DirectoryPath, script)))
			{
				using var account = WindowsIdentity.GetCurrent();
				if (!new WindowsPrincipal(account).IsInRole(WindowsBuiltInRole.Administrator))
					return new(id, name, false, "start");
			}
			return new(id, name, false, "none");
		}
		try
		{
			using var response = await Client.GetAsync(Url, ct);
			if (response.IsSuccessStatusCode && (await response.Content.ReadAsStringAsync(ct)).Contains("<title>" + title + "</title>", StringComparison.Ordinal))
				return new(id, name, true, OperatingSystem.IsWindows() ? "open" : "none");
		}
		catch (HttpRequestException) { /* not a reachable HTTP app */ }
		catch (OperationCanceledException) when (!ct.IsCancellationRequested) { /* slow or unknown listener */ }
		return new(id, name, false, "none");
	}

	internal ProcessStartInfo Launch(State state)
	{
		if (state.Id != id) throw new InvalidOperationException();
		if (state.Online && state.Action == "open") return new(Url) { UseShellExecute = true };
		if (script == null || state.Online || state.Action != "start") throw new InvalidOperationException();
		var info = new ProcessStartInfo(Node) {
			WorkingDirectory = DirectoryPath, UseShellExecute = false, CreateNoWindow = true,
			WindowStyle = ProcessWindowStyle.Hidden
		};
		// Do not pass host authentication keys, node overrides or desktop launch credentials.
		info.Environment.Clear();
		foreach (var key in new[] { "SystemRoot", "TEMP", "TMP", "USERPROFILE", "LOCALAPPDATA", "APPDATA", "ProgramData" })
			info.Environment[key] = Environment.GetEnvironmentVariable(key);
		info.Environment["PATH"] = Path.GetDirectoryName(Node) + ";" + Environment.SystemDirectory;
		info.ArgumentList.Add(script);
		if (id == "music")
			foreach (var arg in new[] { "--host", "127.0.0.1", "--port", "1420", "--strictPort" }) info.ArgumentList.Add(arg);
		return info;
	}
}

internal static class GvStats
{
	private static readonly object Sync = new();
	private static ulong _lastIdle, _lastTotal;
	private static int? _usage;

	internal static (int? Cpu, int? Ram, int? Battery) Sample()
	{
		if (!OperatingSystem.IsWindows()) return default;
		lock (Sync)
		{
			if (GetSystemTimes(out var idle, out var kernel, out var user))
			{
				var total = kernel + user;
				if (_lastTotal > 0 && total > _lastTotal && idle >= _lastIdle)
					_usage = Math.Clamp((int)Math.Round(100 - 100d * (idle - _lastIdle) / (total - _lastTotal)), 0, 100);
				_lastIdle = idle;
				_lastTotal = total;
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


// Only aggregate recently observed turns and completed delegations. No tasks, IDs or model names.
internal sealed record GvActivity(int? RecentSessions, GvActivity.Outcome[] Results,
	GvActivity.Startup? Boot, int? RecentTurns, long? RecentTools)
{
	public Step[] Tasks { get; init; } = [];
	internal sealed record Step(string Name, string Status, int AgeSeconds, long? DurationMs);
	private static readonly string[] Monitored = [
		"mcp-operability", "model-health-probe", "agent-operability", "maintenance-watchtower",
		"db-health-check", "tool-interoperability-audit", "engram-judge-semantic", "graphify-refresh"
	];

	// Read the runner's individual receipts. Aggregate lazy-status can be weeks out of date.
	internal static Step[] Steps(string folder, DateTimeOffset now)
	{
		var steps = new List<Step>();
		foreach (var name in Monitored)
		{
			try
			{
				var file = new FileInfo(Path.Combine(folder, name + ".json"));
				if (!file.Exists || (file.Attributes & FileAttributes.ReparsePoint) != 0 || file.Length > 16384) continue;
				using var stream = file.Open(FileMode.Open, FileAccess.Read, FileShare.ReadWrite | FileShare.Delete);
				using var doc = JsonDocument.Parse(stream);
				var item = doc.RootElement;
				if (!Stamp(item, "startedAt", out var start) || start > now || now - start >= TimeSpan.FromDays(1)
					|| !item.TryGetProperty("id", out var id) || id.ValueKind != JsonValueKind.String || id.GetString() != name
					|| !item.TryGetProperty("status", out var state) || state.ValueKind != JsonValueKind.String
					|| state.GetString() is not ("ok" or "failed" or "timeout" or "running")) continue;
				var status = state.GetString()!;
				if (status == "running")
				{
					// A start receipt is not proof the worker is still running.
					if (!item.TryGetProperty("timeoutMs", out var limit) || limit.ValueKind != JsonValueKind.Number
						|| !limit.TryGetInt32(out var ms) || ms <= 0 || (now - start).TotalMilliseconds >= Math.Min(ms, 3600000))
						status = "stale";
					steps.Add(new(name, status, (int)(now - start).TotalSeconds, null));
				}
				else if (Stamp(item, "finishedAt", out var end) && end >= start && end <= now)
					steps.Add(new(name, status, (int)(now - end).TotalSeconds, (long)(end - start).TotalMilliseconds));
			}
			catch (Exception ex) when (ex is IOException or UnauthorizedAccessException or JsonException) { /* Optional or partial receipt. */ }
		}
		return steps.OrderBy(x => x.AgeSeconds).ToArray();
	}

	internal sealed record Outcome(string Name, string Result, int AgeSeconds);
	private static bool Stamp(JsonElement obj, string key, out DateTimeOffset time)
	{
		time = default;
		return obj.ValueKind == JsonValueKind.Object && obj.TryGetProperty(key, out var field)
			&& field.ValueKind == JsonValueKind.String && field.TryGetDateTimeOffset(out time);
	}

	internal static GvActivity Read(string directory, string[] agents, DateTimeOffset now)
	{
		var latest = new Dictionary<string, Outcome>(StringComparer.Ordinal);
		try
		{
			using var stream = new FileStream(Path.Combine(directory, "inter-agent-calls.jsonl"), FileMode.Open,
				FileAccess.Read, FileShare.ReadWrite | FileShare.Delete);
			var buffer = new byte[(int)Math.Min(stream.Length, 256 * 1024)];
			stream.Seek(-buffer.Length, SeekOrigin.End);
			stream.ReadExactly(buffer);
			foreach (var line in System.Text.Encoding.UTF8.GetString(buffer).Split('\n', StringSplitOptions.RemoveEmptyEntries))
			{
				try
				{
					using var doc = JsonDocument.Parse(line);
					var entry = doc.RootElement;
					if (!Stamp(entry, "timestamp", out var when) || when > now || now - when > TimeSpan.FromDays(30)
						|| !entry.TryGetProperty("target", out var target) || target.ValueKind != JsonValueKind.String
						|| target.GetString() is not { } name || !agents.Contains(name, StringComparer.Ordinal)
						|| !entry.TryGetProperty("result", out var result) || result.ValueKind != JsonValueKind.String
						|| result.GetString() is not ("ok" or "fail")) continue;
					var age = (int)(now - when).TotalSeconds;
					if (!latest.TryGetValue(name, out var old) || old.AgeSeconds >= age)
						latest[name] = new(name, result.GetString()!, age);
				}
				catch (JsonException) { /* partial line during rotation or append */ }
			}
		}
		catch (Exception ex) when (ex is IOException or UnauthorizedAccessException) { /* optional log */ }
		var recent = Recent(directory, now);
		return new(recent?.Sessions, latest.Values.OrderBy(x => x.AgeSeconds).ToArray(),
			ReadStartup(Path.Combine(directory, "..", ".runtime", "autostart-progress.json"), now), recent?.Turns, recent?.Tools)
		{
			Tasks = Steps(Path.Combine(directory, "..", ".runtime", "autostart-lazy-results"), now)
		};
	}

	internal sealed record Startup(string Status, int Step, int Total, int Launched, int LazyTotal, int Failures, int AgeSeconds);

	// Stack AutostartProgress reports dispatched work. Never export step IDs, failures or commands.
	internal static Startup? ReadStartup(string path, DateTimeOffset now)
	{
		try
		{
			var file = new FileInfo(path);
			if (!file.Exists || (file.Attributes & FileAttributes.ReparsePoint) != 0 || file.Length > 65536) return null;
			using var stream = file.Open(FileMode.Open, FileAccess.Read, FileShare.ReadWrite | FileShare.Delete);
			using var doc = JsonDocument.Parse(stream);
			var obj = doc.RootElement;
			if (!Stamp(obj, "updatedAt", out var when) || when > now || now - when > TimeSpan.FromDays(30)
				|| !obj.TryGetProperty("status", out var state) || state.ValueKind != JsonValueKind.String
				|| state.GetString() is not ("running" or "failed" or "done")
				|| !obj.TryGetProperty("failed", out var failed) || failed.ValueKind != JsonValueKind.Array) return null;
			int Count(string key) => obj.TryGetProperty(key, out var prop) && prop.ValueKind == JsonValueKind.Number
				&& prop.TryGetInt32(out var value) && value is >= 0 and <= 100000 ? value : -1;
			var step = Count("stepNum");
			var total = Count("totalSteps");
			var launched = Count("lazyLaunched");
			var lazy = Count("lazyTotal");
			if (total < 1 || step < 0 || step > total || launched < 0 || launched > lazy) return null;
			var age = (int)(now - when).TotalSeconds;
			var status = state.GetString()!;
			if (status == "running" && age >= 120) status = "stale";
			return new(status, step, total, launched, lazy, failed.GetArrayLength(), age);
		}
		catch (Exception ex) when (ex is IOException or UnauthorizedAccessException or JsonException) { return null; }
	}

	private static (int Sessions, int Turns, long Tools)? Recent(string directory, DateTimeOffset now)
	{
		try
		{
			var cutoff = now.AddMinutes(-5);
			var count = 0;
			var observed = 0;
			long calls = 0;
			foreach (var file in new DirectoryInfo(Path.Combine(directory, "live-metrics")).EnumerateFiles("*.json")
				.Where(f => f.LastWriteTimeUtc >= cutoff.UtcDateTime).OrderByDescending(f => f.LastWriteTimeUtc).Take(64))
			{
				if ((file.Attributes & FileAttributes.ReparsePoint) != 0 || file.Length > 512 * 1024) continue;
				try
				{
					using var stream = file.Open(FileMode.Open, FileAccess.Read, FileShare.ReadWrite | FileShare.Delete);
					using var doc = JsonDocument.Parse(stream);
					if (doc.RootElement.ValueKind != JsonValueKind.Object || !doc.RootElement.TryGetProperty("turns", out var turns)
						|| turns.ValueKind != JsonValueKind.Array) continue;
					var before = observed;
					foreach (var turn in turns.EnumerateArray())
					{
						if (!Stamp(turn, "timestamp", out var time) || time < cutoff || time > now) continue;
						observed++;
						if (turn.TryGetProperty("toolCalls", out var tools) && tools.ValueKind == JsonValueKind.Number
							&& tools.TryGetInt32(out var n) && n >= 0) calls += n;
					}
					if (observed > before) count++;
				}
				catch (JsonException) { /* writer still flushing */ }
			}
			return (count, observed, calls);
		}
		catch (Exception ex) when (ex is IOException or UnauthorizedAccessException) { return null; }
	}
}
