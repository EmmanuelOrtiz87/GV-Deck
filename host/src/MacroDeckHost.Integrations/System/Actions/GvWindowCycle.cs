using MacroDeckHost.Platform.Applications;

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
            if (!OperatingSystem.IsWindows()) return false;
            var active = GvForeground.GetForegroundWindow();
            var target = Choose(Order, GvForeground.Windows(), active, reverse);
            return target != 0 && target != active && GvForeground.Activate(target, active);
        }
    }
}
