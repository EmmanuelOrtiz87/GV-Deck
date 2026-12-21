using System.Diagnostics;
using System.Runtime.InteropServices;
using System.Runtime.Versioning;

namespace MacroDeckHost.Api.Controllers;

// Enumerate the current render endpoint on each request. A session instance key
// expires when Windows replaces it, even if the process name/PID is reused.
[SupportedOSPlatform("windows")]
internal static class GvMixer
{
	internal sealed record Channel(string Key, string Name, int Volume, bool Muted);

	internal static List<Channel> Visit(string? selected, int? value)
	{
		var result = new List<Channel>();
		var owned = new Stack<object>();
		T Own<T>(T item) where T : class { owned.Push(item); return item; }
		try
		{
			var devices = Own((IDevices)new Devices());
			devices.Default(0, 1, out var output);
			var iid = typeof(IManager).GUID;
			Own(output).Activate(ref iid, 23, IntPtr.Zero, out var manager);
			Own(manager).Sessions(out var list);
			Own(list).Count(out var n);
			for (int i = 0; i < Math.Min(n, 256) && result.Count < 32; i++)
			{
				list.At(i, out var session);
				var control = (ISession)Own(session);
				control.State(out var state);
				if (state == 2) continue;
				control.Pid(out var pid);
				if (pid <= 0) continue;
				string name;
				try { using var proc = Process.GetProcessById(pid); name = proc.ProcessName; }
				catch (Exception ex) when (ex is ArgumentException or InvalidOperationException or System.ComponentModel.Win32Exception) { continue; }
				control.Instance(out var instance);
				if (string.IsNullOrEmpty(instance)) continue;
				var key = GvLiveController.MediaKey(instance);
				if (selected != null && selected != key) continue;
				var audio = (ISimpleVolume)session;
				if (selected != null && value is >= 0 and <= 100) audio.Set(value.Value / 100f, IntPtr.Zero);
				audio.Get(out var level);
				audio.Mute(out var muted);
				result.Add(new(key, name, (int)MathF.Round(level * 100), muted != 0));
				if (selected != null) break;
			}
			return result;
		}
		finally { while (owned.TryPop(out var item)) Marshal.ReleaseComObject(item); }
	}

	// Unused slots retain the vtable order from mmdeviceapi.h and audiopolicy.h.
	[ComImport, Guid("BCDE0395-E52F-467C-8E3D-C4579291692E")] class Devices { }
	[ComImport, Guid("A95664D2-9614-4F35-A746-DE8DB63617E6"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
	interface IDevices { void Skip(); void Default(int flow, int role, out IOutput output); }
	[ComImport, Guid("D666063F-1587-4E43-81F1-B948E807363F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
	interface IOutput { void Activate(ref Guid id, int flags, IntPtr options, out IManager manager); }
	[ComImport, Guid("77AA99A0-1BD6-484F-8BC7-2C654C9A9B6F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
	interface IManager { void A(); void B(); void Sessions(out ISessions list); }
	[ComImport, Guid("E2F5BB11-0570-40CA-ACDD-3AA01277DEE8"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
	interface ISessions { void Count(out int count); void At(int index, [MarshalAs(UnmanagedType.IUnknown)] out object session); }
	[ComImport, Guid("BFB7FF88-7239-4FC9-8FA2-07C950BE9C6D"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
	interface ISession
	{
		void State(out int state);
		void A(); void B(); void C(); void D(); void E(); void F(); void G(); void H(); void I();
		void Instance([MarshalAs(UnmanagedType.LPWStr)] out string id);
		void Pid(out int pid);
	}
	[ComImport, Guid("87CE5498-68D6-44E5-9215-6DA47EF883D8"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
	interface ISimpleVolume
	{
		void Set(float value, IntPtr context); void Get(out float value);
		void Skip(); void Mute(out int muted);
	}
}
