using System.Runtime.InteropServices;
using System.Runtime.Versioning;

namespace MacroDeckHost.Integrations.System.Volume;

[SupportedOSPlatform("windows")]
public static class GvAudioDevices
{
    // Core Audio may return a shared COM identity. Never reuse the typed RCW
    // held by a concurrent NAudio loopback capture or another mixer request.
    public static object CreateEnumerator()
    {
        var clsid = new Guid("BCDE0395-E52F-467C-8E3D-C4579291692E");
        var iid = new Guid("A95664D2-9614-4F35-A746-DE8DB63617E6");
        Marshal.ThrowExceptionForHR(CoCreateInstance(ref clsid, 0, 1, ref iid, out var ptr));
        try { return Marshal.GetUniqueObjectForIUnknown(ptr); }
        finally { Marshal.Release(ptr); }
    }

    [DllImport("ole32.dll")]
    private static extern int CoCreateInstance(ref Guid clsid, nint outer, uint context, ref Guid iid, out nint result);
}
