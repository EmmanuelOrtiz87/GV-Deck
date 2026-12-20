using System.Diagnostics;
using System.Runtime.InteropServices;
using System.Runtime.Versioning;
using MacroDeckHost.Platform.Native;
using Serilog;

namespace MacroDeckHost.Platform.Applications;

[SupportedOSPlatform("windows")]
internal sealed class WindowsApplicationService(ILogger logger) : ApplicationServiceBase(logger)
{
	private static long _request;

	internal static string? PackagedId(string path, string? arguments)
	{
		const string prefix = @"shell:AppsFolder\";
		var value = arguments?.Trim().Trim('"');
		return Path.GetFileName(path).Equals("explorer.exe", StringComparison.OrdinalIgnoreCase)
			&& value?.StartsWith(prefix, StringComparison.OrdinalIgnoreCase) == true
			&& value.Contains('!') ? value[prefix.Length..] : null;
	}

	private static bool Matches(nint window, ApplicationTarget target, string? appId)
	{
		if (Win32Windows.GetWindowThreadProcessId(window, out var pid) == 0) return false;
		if (appId != null)
		{
			var handle = OpenProcess(0x1000, false, pid);
			if (handle == 0) return false;
			try
			{
				uint size = 256;
				var buffer = new char[size];
				return GetApplicationUserModelId(handle, ref size, buffer) == 0 &&
					new string(buffer, 0, (int)size - 1).Equals(appId, StringComparison.OrdinalIgnoreCase);
			}
			finally { CloseHandle(handle); }
		}

		var image = Win32Windows.TryQueryFullProcessImagePath(pid);
		if (image == null) return false;
		if (Path.GetFileName(image).Equals("explorer.exe", StringComparison.OrdinalIgnoreCase))
		{
			var name = new char[64];
			var length = GetClassNameW(window, name, name.Length);
			if (new string(name, 0, length) is not ("CabinetWClass" or "ExploreWClass")) return false;
		}
		return target.IsPath ? target.MatchesPath(image) : target.MatchesName(Path.GetFileNameWithoutExtension(image));
	}

	internal static nint Pick(List<nint> matches, List<nint> before, bool allowExisting)
	{
		var fresh = matches.FirstOrDefault(hwnd => !before.Contains(hwnd));
		return fresh != 0 || !allowExisting ? fresh : matches.FirstOrDefault();
	}

	public override async Task LaunchAsync(string path, string? arguments, string? workingDirectory,
		LaunchMode mode, bool runAsAdmin, CancellationToken cancellationToken = default)
	{
		var request = Interlocked.Increment(ref _request);
		if (mode == LaunchMode.StartStop || runAsAdmin || ApplicationTarget.Resolve(path) is not { } target)
		{
			await base.LaunchAsync(path, arguments, workingDirectory, mode, runAsAdmin, cancellationToken);
			return;
		}

		cancellationToken.ThrowIfCancellationRequested();
		var appId = PackagedId(path, arguments);
		bool Match(nint hwnd) => Matches(hwnd, target, appId);
		var active = GvForeground.GetForegroundWindow();
		var before = GvForeground.Windows().FindAll(Match);
		if (mode == LaunchMode.StartFocus && before.Count > 0)
		{
			if (GvForeground.Activate(before[0], active)) return;
			// Shell transitions can briefly have no foreground, or a different window of the same app.
			// Observe without activating again, so a subsequent user action always wins.
			for (int i = 0; i < 10; i++)
			{
				await Task.Delay(50, cancellationToken);
				if (request != Interlocked.Read(ref _request) || Match(GvForeground.GetForegroundWindow())) return;
			}
			Logger.Warning("Foreground could not be confirmed for the selected application");
			return;
		}

		await base.LaunchAsync(path, arguments, workingDirectory, LaunchMode.Start, false, cancellationToken);
		// Give new windows priority. Single-instance apps can reuse an existing one.
		var started = Environment.TickCount64;
		while (Environment.TickCount64 - started < 5000)
		{
			await Task.Delay(100, cancellationToken);
			if (request != Interlocked.Read(ref _request)) return;
			var current = GvForeground.GetForegroundWindow();
			if (current != 0 && Match(current) && (current != active || before.Count == 0)) return;
			if (current != active) return; // Respect a later manual switch.
			var candidate = Pick(GvForeground.Windows().FindAll(Match), before,
				Environment.TickCount64 - started >= 700);
			if (candidate == 0) continue;
			if (request == Interlocked.Read(ref _request) && Match(candidate) &&
				GvForeground.Activate(candidate, active)) return;
			break;
		}
		Logger.Warning("No foreground window confirmed after application launch");
	}

	[DllImport("kernel32.dll")] private static extern nint OpenProcess(uint access, bool inherit, uint pid);
	[DllImport("kernel32.dll")] private static extern bool CloseHandle(nint handle);
	[DllImport("kernel32.dll", ExactSpelling = true, CharSet = CharSet.Unicode)]
	private static extern int GetApplicationUserModelId(nint process, ref uint size, [Out] char[] value);
	[DllImport("user32.dll", ExactSpelling = true, CharSet = CharSet.Unicode)]
	private static extern int GetClassNameW(nint window, [Out] char[] value, int size);

	protected override void StartProcess(string path, string? arguments, string? workingDirectory, bool runAsAdmin)
	{
		WindowsApplicationLauncher.Start(path, arguments, workingDirectory, runAsAdmin, Process.Start);
	}

	public override void OpenFolder(string path)
	{
		if (string.IsNullOrWhiteSpace(path))
		{
			return;
		}

		Process.Start(new ProcessStartInfo("explorer.exe", $"\"{path}\"") { UseShellExecute = true });
	}

	protected override Task FocusAsync(string path, CancellationToken cancellationToken)
	{
		if (ApplicationTarget.Resolve(path) is { } target)
		{
			var active = GvForeground.GetForegroundWindow();
			var window = GvForeground.Windows().FirstOrDefault(hwnd => Matches(hwnd, target, null));
			if (window != 0) GvForeground.Activate(window, active);
		}
		return Task.CompletedTask;
	}
}
