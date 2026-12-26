using System.Runtime.InteropServices;

namespace MacroDeckHost.Api.Controllers;

internal static class GvHardware
{
	internal readonly record struct Sample(int? Gpu, int? GpuC, int? OtherDisk);
	private static readonly object Gate = new();
	private static Task<Sample>? _work;
	private static long _started;
	private static Sample _latest;
	private static long _captured;
	private static IntPtr _query, _counter;

	// Single flight, only while a client requests data. Never wait for a driver on the HTTP thread.
	internal static Sample Read()
	{
		if (!OperatingSystem.IsWindows() || !Environment.Is64BitProcess) return default;
		lock (Gate)
		{
			var now = Environment.TickCount64;
			if (_work is { IsCompleted: true })
			{
				if (_work.IsFaulted) System.Diagnostics.Trace.TraceWarning(_work.Exception!.GetBaseException().Message);
				_latest = _work.IsCompletedSuccessfully ? _work.Result : default;
				_captured = _started;
				_work = null;
			}
			if (_work is null && now - _started >= 2000)
			{
				var reset = now - _started > 12000;
				_started = now;
				_work = Task.Run(() => Collect(reset));
			}
			return now - _captured <= 12000 ? _latest : default;
		}
	}

	internal static Sample Collect(bool reset)
	{
		int? gpu = null, temp = null, other = null;
		try { gpu = Utilization(reset); }
		catch (EntryPointNotFoundException) { /* Older PDH. */ }
		try { temp = Temperature(); }
		catch (EntryPointNotFoundException) { /* No WDDM performance API. */ }
		try
		{
			var system = Path.GetPathRoot(Environment.SystemDirectory);
			foreach (var drive in DriveInfo.GetDrives())
			{
				if (string.Equals(drive.Name, system, StringComparison.OrdinalIgnoreCase)
					|| drive.DriveType != DriveType.Fixed) continue;
				var usage = GvTelemetry.DiskUsage(drive);
				if (usage > (other ?? -1)) other = usage;
			}
		}
		catch (IOException) { /* Volume list changed. */ }
		return new(gpu, temp, other);
	}

	internal static int? Peak(IEnumerable<(string Name, double Load)> samples)
	{
		var totals = new Dictionary<string, double>(StringComparer.OrdinalIgnoreCase);
		foreach (var (name, load) in samples)
		{
			var start = name.IndexOf("luid_", StringComparison.OrdinalIgnoreCase);
			var end = name.IndexOf("_engtype_", StringComparison.OrdinalIgnoreCase);
			if (start < 0 || end <= start || !double.IsFinite(load) || load < 0) continue;
			var engine = name[start..end];
			totals[engine] = totals.GetValueOrDefault(engine) + load;
		}
		return totals.Count == 0 ? null : (int)Math.Round(Math.Min(100, totals.Values.Max()));
	}

	private static int? Utilization(bool reset)
	{
		if (reset && _query != IntPtr.Zero) Close();
		if (_query == IntPtr.Zero)
		{
			if (PdhOpenQueryW(null, 0, out _query) != 0) return null;
			if (PdhAddEnglishCounterW(_query, @"\GPU Engine(*)\Utilization Percentage", 0, out _counter) != 0)
				return Close();
			reset = true;
		}
		if (PdhCollectQueryData(_query) != 0) return Close();
		if (reset) return null;
		uint bytes = 0;
		const uint format = 0x200; // PDH_FMT_DOUBLE
		if (PdhGetFormattedCounterArrayW(_counter, format, ref bytes, out _, IntPtr.Zero) != 0x800007D2
			|| bytes is 0 or > 8388608) return Close();
		var capacity = (int)bytes;
		var buffer = Marshal.AllocHGlobal(capacity);
		try
		{
			if (PdhGetFormattedCounterArrayW(_counter, format, ref bytes, out var count, buffer) != 0
				|| count > capacity / 24) return null;
			var samples = new List<(string, double)>();
			for (int i = 0; i < count; i++)
			{
				// PDH_FMT_COUNTERVALUE_ITEM_W on x64: name pointer, status, padding, double.
				var item = buffer + i * 24;
				if (Marshal.ReadInt32(item, 8) is not (0 or 1)) continue;
				var name = Marshal.PtrToStringUni(Marshal.ReadIntPtr(item));
				if (name != null) samples.Add((name, BitConverter.Int64BitsToDouble(Marshal.ReadInt64(item, 16))));
			}
			return Peak(samples);
		}
		finally { Marshal.FreeHGlobal(buffer); }
	}

	private static int? Close()
	{
		if (PdhCloseQuery(_query) != 0) System.Diagnostics.Trace.TraceWarning("PDH close failed");
		_query = _counter = IntPtr.Zero;
		return null;
	}

	// Windows SDK d3dkmthk.h, D3DKMT_ADAPTER_PERFDATA.Temperature in deci-Celsius.
	internal static int? Celsius(int raw) => raw is >= 10 and <= 1500 ? (int)Math.Round(raw / 10d) : null;

	private static int? Temperature()
	{
		const int capacity = 16, stride = 20;
		var buffer = Marshal.AllocHGlobal(capacity * stride + 64);
		try
		{
			var list = new AdapterList { Count = capacity, Items = buffer };
			if (D3DKMTEnumAdapters2(ref list) != 0) return null;
			int? peak = null;
			try
			{
				for (int i = 0; i < Math.Min(capacity, list.Count); i++)
				{
					var query = new AdapterQuery { Handle = Marshal.ReadInt32(buffer, stride * i),
						Type = 62, Data = buffer + capacity * stride, Size = 64 };
					Marshal.Copy(new byte[64], 0, query.Data, 64);
					if (D3DKMTQueryAdapterInfo(ref query) != 0) continue;
					var value = Celsius(Marshal.ReadInt32(query.Data, 56));
					if (value > (peak ?? 0)) peak = value;
				}
				return peak;
			}
			finally
			{
				for (int i = 0; i < Math.Min(capacity, list.Count); i++)
				{
					var handle = Marshal.ReadInt32(buffer, stride * i);
					if (D3DKMTCloseAdapter(ref handle) != 0) System.Diagnostics.Trace.TraceWarning("GPU close failed");
				}
			}
		}
		finally { Marshal.FreeHGlobal(buffer); }
	}

	[StructLayout(LayoutKind.Sequential)]
	private struct AdapterList { public int Count; public IntPtr Items; }
	[StructLayout(LayoutKind.Sequential)]
	private struct AdapterQuery { public int Handle, Type; public IntPtr Data; public int Size; }
	[DllImport("gdi32.dll")] private static extern int D3DKMTEnumAdapters2(ref AdapterList list);
	[DllImport("gdi32.dll")] private static extern int D3DKMTQueryAdapterInfo(ref AdapterQuery query);
	[DllImport("gdi32.dll")] private static extern int D3DKMTCloseAdapter(ref int handle);
	[DllImport("pdh.dll", CharSet = CharSet.Unicode)] private static extern uint PdhOpenQueryW(string? source, nuint user, out IntPtr query);
	[DllImport("pdh.dll", CharSet = CharSet.Unicode)] private static extern uint PdhAddEnglishCounterW(IntPtr query, string path, nuint user, out IntPtr counter);
	[DllImport("pdh.dll")] private static extern uint PdhCollectQueryData(IntPtr query);
	[DllImport("pdh.dll")] private static extern uint PdhCloseQuery(IntPtr query);
	[DllImport("pdh.dll")] private static extern uint PdhGetFormattedCounterArrayW(IntPtr counter, uint format, ref uint size, out uint count, IntPtr buffer);
}
