using System.Runtime.InteropServices;
using System.Runtime.Versioning;

namespace MacroDeckHost.Platform.Applications;

[SupportedOSPlatform("windows")]
internal static class GvForeground
{
    internal static List<nint> Windows()
    {
        List<nint> visible = [];
        return EnumWindows((handle, _) => {
            if (Eligible(handle)) visible.Add(handle);
            return true;
        }, 0) ? visible : [];
    }

    internal static bool Activate(nint target, nint active)
    {
        if (!Eligible(target) || active != GetForegroundWindow()) return false;
        if (active == target && !IsIconic(target)) return true;
        if (IsIconic(target)) ShowWindowAsync(target, 9);
        _ = SetForegroundWindow(target);
        if (GetForegroundWindow() == target) return true;
        // A background server can be denied foreground activation. Ask Windows UI
        // Automation to focus only the selected top-level window, never a child control.
        if (active != GetForegroundWindow() || UiaNodeFromHandle(target, out nint node) < 0 || node == 0)
            return false;
        try
        {
            if (active == GetForegroundWindow() && Eligible(target)) _ = UiaSetFocus(node);
        }
        finally { UiaNodeRelease(node); }
        // Activation is posted to the window thread. Check the actual foreground after dispatch.
        for (int attempt = 0; attempt < 25; attempt++)
        {
            var current = GetForegroundWindow();
            if (current == target) return true;
            if (current != 0 && current != active) return false;
            Thread.Sleep(10);
        }
        return GetForegroundWindow() == target;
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
    [DllImport("user32.dll")] internal static extern nint GetForegroundWindow();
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
