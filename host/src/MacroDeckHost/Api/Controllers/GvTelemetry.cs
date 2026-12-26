using System.Net.NetworkInformation;

namespace MacroDeckHost.Api.Controllers;

// Read on demand only. Interface identifiers never leave this process.
internal static class GvTelemetry
{
	internal readonly record struct Snapshot(int? Disk, double? RxMbps, double? TxMbps);
	internal readonly record struct Counter(long Rx, long Tx);
	private static readonly object Gate = new();
	private static Dictionary<string, Counter>? _previous;
	private static long? _last;
	private static Snapshot _sample;

	internal static Snapshot Read()
	{
		if (!OperatingSystem.IsWindows()) return default;
		lock (Gate)
		{
			var now = Environment.TickCount64;
			var elapsed = now - (_last ?? now);
			if (_last.HasValue && elapsed < 1000) return _sample;
			var counters = ReadCounters();
			_sample = Calculate(DiskUsage(), _previous, counters, elapsed);
			_last = now;
			_previous = counters;
			return _sample;
		}
	}

	internal static Snapshot Calculate(int? disk, Dictionary<string, Counter>? previous,
		Dictionary<string, Counter>? current, long elapsed)
	{
		var unavailable = new Snapshot(disk, null, null);
		if (elapsed is < 1000 or > 12000 || previous is null || current is null ||
			current.Count == 0 || current.Count != previous.Count) return unavailable;
		double rx = 0, tx = 0;
		foreach (var (id, value) in current)
		{
			if (!previous.TryGetValue(id, out var old) || value.Rx < old.Rx || value.Tx < old.Tx)
				return unavailable;
			rx += value.Rx - old.Rx;
			tx += value.Tx - old.Tx;
		}
		return new Snapshot(disk, Math.Round(rx * .008 / elapsed, 2), Math.Round(tx * .008 / elapsed, 2));
	}

	private static Dictionary<string, Counter>? ReadCounters()
	{
		try
		{
			var result = new Dictionary<string, Counter>(StringComparer.Ordinal);
			foreach (var adapter in NetworkInterface.GetAllNetworkInterfaces())
			{
				if (adapter.OperationalStatus != OperationalStatus.Up ||
					adapter.NetworkInterfaceType is not (NetworkInterfaceType.Ethernet or NetworkInterfaceType.Wireless80211))
					continue;
				var stats = adapter.GetIPStatistics();
				result[adapter.Id] = new Counter(stats.BytesReceived, stats.BytesSent);
			}
			return result;
		}
		catch (Exception ex) when (ex is NetworkInformationException or InvalidOperationException or NotSupportedException)
		{
			return null; // Adapter disappeared or has no counters. Discard the baseline.
		}
	}

	internal static int? DiskUsage(DriveInfo? drive = null)
	{
		try
		{
			var root = Path.GetPathRoot(Environment.SystemDirectory);
			if (string.IsNullOrEmpty(root)) return null;
			drive ??= new DriveInfo(root);
			var total = drive.TotalSize;
			return total > 0 ? Math.Clamp((int)Math.Round(100d * (total - drive.TotalFreeSpace) / total), 0, 100) : null;
		}
		catch (Exception ex) when (ex is IOException or UnauthorizedAccessException)
		{
			return null; // System volume unavailable.
		}
	}
}
