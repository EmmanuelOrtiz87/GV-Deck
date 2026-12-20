using System.Collections.Concurrent;
using System.Runtime.InteropServices;

namespace MacroDeckHost.Integrations.System.Actions;

public static class GvWindowTarget
{
    private sealed record Target(nint Handle, uint Pid, string Caption, long Expires);
    private static readonly ConcurrentDictionary<Guid, (Guid Token, Target Target)> Pending = new();
    private static readonly AsyncLocal<Target?> Expected = new();

    private static Target? Read()
    {
        if (!OperatingSystem.IsWindows()) return null;
        var handle = GetForegroundWindow();
        if (handle == 0 || GetWindowThreadProcessId(handle, out var pid) == 0) return null;
        var chars = new char[513];
        int n = GetWindowTextW(handle, chars, chars.Length);
        if (n == 0 || n >= 512 || handle != GetForegroundWindow()) return null;
        return new Target(handle, pid, new string(chars, 0, n), Environment.TickCount64 + 15000);
    }

    public static object? Preview(Guid device)
    {
        var target = Read();
        if (target is null) return null;
        var nonce = Guid.NewGuid();
        Pending[device] = (nonce, target);
        return new { token = nonce, title = target.Caption };
    }



    public static bool Begin(Guid device, Guid token)
    {
        Expected.Value = null;
        if (!Pending.TryRemove(device, out var pending) || pending.Token != token) return false;
        var target = pending.Target;
        Expected.Value = target;
        return Matches(target.Handle);
    }

    public static void End() => Expected.Value = null;

    internal static bool Matches(nint handle) =>
        Expected.Value is { } expected && expected.Expires >= Environment.TickCount64 &&
        expected.Handle == handle && Read() is { } current && current.Handle == handle &&
        current.Pid == expected.Pid && current.Caption == expected.Caption;

    [DllImport("user32.dll")] private static extern nint GetForegroundWindow();
    [DllImport("user32.dll")] private static extern uint GetWindowThreadProcessId(nint handle, out uint pid);
    [DllImport("user32.dll", ExactSpelling = true, CharSet = CharSet.Unicode)]
    private static extern int GetWindowTextW(nint handle, [Out] char[] caption, int length);
}
