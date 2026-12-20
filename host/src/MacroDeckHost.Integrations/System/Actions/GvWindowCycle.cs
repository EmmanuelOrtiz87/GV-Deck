using System.Runtime.InteropServices;

namespace MacroDeckHost.Integrations.System.Actions;

// Keep the last observed order even when switching focus moves a window to the front.
internal static class GvWindowCycle
{
    private static readonly object Gate = new();
    private static readonly List<nint> Order = [];

    internal static nint Choose(List<nint> order, List<nint> visible, nint active, bool reverse)
    {
        order.RemoveAll(handle => !visible.Contains(handle));
        foreach (var handle in visible)
            if (!order.Contains(handle)) order.Add(handle);
        if (order.Count == 0) return 0;
        int at = order.IndexOf(active);
        if (at < 0) return reverse ? order[^1] : order[0];
        return order[(at + (reverse ? -1 : 1) + order.Count) % order.Count];
    }

    internal static bool Move(bool reverse)
    {
        lock (Gate)
        {
            var active = GetForegroundWindow();
            List<nint> visible = [];
            if (!EnumWindows((handle, _) => {
                if (Eligible(handle)) visible.Add(handle);
                return true;
            }, 0)) return false;
            var target = Choose(Order, visible, active, reverse);
            if (target == 0 || target == active || !Eligible(target) || active != GetForegroundWindow()) return false;
            if (IsIconic(target)) ShowWindowAsync(target, 9);
            if (SetForegroundWindow(target) || GetForegroundWindow() == target) return true;
            // A background server can be denied foreground activation. Ask Windows UI
            // Automation to focus only the selected top-level window, never a child control.
            if (active != GetForegroundWindow() || UiaNodeFromHandle(target, out nint node) < 0 || node == 0)
                return false;
            try
            {
                return active == GetForegroundWindow() && Eligible(target) &&
                    UiaSetFocus(node) >= 0 && GetForegroundWindow() == target;
            }
            finally { UiaNodeRelease(node); }
        }
    }

    private static bool Eligible(nint handle)
    {
        if (!IsWindowVisible(handle) || !IsWindowEnabled(handle) || GetWindowTextLengthW(handle) <= 0 ||
            handle == GetShellWindow()) return false;
        int style = GetWindowLongW(handle, -20);
        const int Tool = 0x80, NoActivate = 0x8000000, AppWindow = 0x40000;
        if ((style & (Tool | NoActivate)) != 0 || ((style & AppWindow) == 0 && GetWindow(handle, 4) != 0)) return false;
        // DWMWA_CLOAKED includes windows on another virtual desktop.
        return DwmGetWindowAttribute(handle, 14, out int cloaked, sizeof(int)) == 0 && cloaked == 0;
    }

    private delegate bool Callback(nint handle, nint data);
    [DllImport("UIAutomationCore.dll")] private static extern int UiaNodeFromHandle(nint handle, out nint node);
    [DllImport("UIAutomationCore.dll")] private static extern int UiaSetFocus(nint node);
    [DllImport("UIAutomationCore.dll")] private static extern bool UiaNodeRelease(nint node);
    [DllImport("user32.dll")] private static extern bool EnumWindows(Callback callback, nint data);
    [DllImport("user32.dll")] private static extern nint GetWindow(nint handle, uint mode);
    [DllImport("user32.dll")] private static extern nint GetForegroundWindow();
    [DllImport("user32.dll")] private static extern nint GetShellWindow();
    [DllImport("user32.dll")] private static extern bool SetForegroundWindow(nint handle);
    [DllImport("user32.dll")] private static extern bool IsWindowVisible(nint handle);
    [DllImport("user32.dll")] private static extern bool IsWindowEnabled(nint handle);
    [DllImport("user32.dll")] private static extern bool IsIconic(nint handle);
    [DllImport("user32.dll")] private static extern bool ShowWindowAsync(nint handle, int cmd);
    [DllImport("user32.dll", ExactSpelling = true)] private static extern int GetWindowLongW(nint handle, int index);
    [DllImport("user32.dll", ExactSpelling = true)] private static extern int GetWindowTextLengthW(nint handle);
    [DllImport("dwmapi.dll")] private static extern int DwmGetWindowAttribute(nint handle, int attr, out int value, int size);
}
