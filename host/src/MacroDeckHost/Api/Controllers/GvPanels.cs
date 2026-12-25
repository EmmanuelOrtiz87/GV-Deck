using System.Text.Json;
using NAudio.Dsp;
using NAudio.Wave;

namespace MacroDeckHost.Api.Controllers;

internal static class GvPanels
{
	private static readonly HttpClient Weather = new(new HttpClientHandler { AllowAutoRedirect = false, UseCookies = false })
		{ MaxResponseContentBufferSize = 65536, Timeout = TimeSpan.FromSeconds(3) };
	private static readonly SemaphoreSlim WeatherGate = new(1, 1);
	private static readonly SemaphoreSlim AudioGate = new(1, 1);
	private static (string? City, long Time, Forecast? Result) _cache;
	internal sealed record Forecast(string Place, double Degrees, int Code, double Wind);

	internal static bool ValidCity(string city) => city.Length is >= 2 and <= 48 &&
		city.Any(char.IsLetter) && city.All(c => char.IsLetter(c) || c is ' ' or '-' or '.' or '\'');

	internal static async Task<Forecast?> Conditions(string city, CancellationToken ct)
	{
		if (!ValidCity(city) || !await WeatherGate.WaitAsync(0, ct)) return null;
		try
		{
			if (Environment.TickCount64 - _cache.Time < 600000 && _cache.City == city) return _cache.Result;
			var query = "https://geocoding-api.open-meteo.com/v1/search?count=1&language=es&name=" + Uri.EscapeDataString(city);
			using var places = JsonDocument.Parse(await Weather.GetStringAsync(new Uri(query), ct));
			if (!places.RootElement.TryGetProperty("results", out var results) || results.GetArrayLength() == 0) return null;
			var location = results[0];
			var lat = location.GetProperty("latitude").GetDouble();
			var lon = location.GetProperty("longitude").GetDouble();
			if (lat is < -90 or > 90 || lon is < -180 or > 180) return null;
			var place = location.GetProperty("name").GetString() + ", " + location.GetProperty("country").GetString();
			var url = FormattableString.Invariant($"https://api.open-meteo.com/v1/forecast?latitude={lat}&longitude={lon}&current=temperature_2m,weather_code,wind_speed_10m");
			using var data = JsonDocument.Parse(await Weather.GetStringAsync(new Uri(url), ct));
			var result = Parse(place, data.RootElement.GetProperty("current"));
			_cache = (city, Environment.TickCount64, result);
			return result;
		}
		catch (Exception e) when (!ct.IsCancellationRequested && e is HttpRequestException or TaskCanceledException
			or JsonException or KeyNotFoundException or InvalidOperationException or FormatException)
		{
			return null; // Never log the requested city or reuse another city's reading.
		}
		finally { WeatherGate.Release(); }
	}

	internal static Forecast Parse(string place, JsonElement current) => new(place,
		current.GetProperty("temperature_2m").GetDouble(), current.GetProperty("weather_code").GetInt32(),
		current.GetProperty("wind_speed_10m").GetDouble());

	internal const int Size = 2048;
	internal static int[] Bands(float[] samples, int rate)
	{
		var fft = new Complex[Size];
		for (int i = 0; i < Size; i++)
			fft[i].X = samples[i] * (float)FastFourierTransform.HannWindow(i, Size);
		FastFourierTransform.FFT(true, 11, fft);
		var values = new int[16];
		for (int i = 1; i < Size / 2; i++)
		{
			var hz = (double)i * rate / Size;
			if (hz < 31.25 || hz >= 16000) continue;
			var band = Math.Clamp((int)(Math.Log2(hz / 31.25) * 16 / 9), 0, 15);
			double power = fft[i].X * fft[i].X + fft[i].Y * fft[i].Y;
			var level = Math.Clamp(100 + 12.5 * Math.Log10(Math.Max(1e-12, power * 16)), 0, 100);
			values[band] = Math.Max(values[band], (int)Math.Round(level));
		}
		return values;
	}

	internal static async Task<int[]?> Spectrum(CancellationToken ct)
	{
		if (!OperatingSystem.IsWindows() || !await AudioGate.WaitAsync(0, ct)) return null;
		try
		{
			using var capture = new WasapiLoopbackCapture();
			var format = capture.WaveFormat;
			if (format.Encoding != WaveFormatEncoding.IeeeFloat || format.BitsPerSample != 32) return null;
			var samples = new float[Size];
			int offset = 0;
			var ready = new TaskCompletionSource<int[]>(TaskCreationOptions.RunContinuationsAsynchronously);
			capture.DataAvailable += (_, e) =>
			{
				for (int i = 0; i + format.BlockAlign <= e.BytesRecorded && offset < Size; i += format.BlockAlign)
				{
					float sum = 0;
					for (int c = 0; c < format.Channels; c++) sum += BitConverter.ToSingle(e.Buffer, i + c * 4);
					samples[offset++] = sum / format.Channels;
				}
				if (offset == Size && !ready.Task.IsCompleted) ready.TrySetResult(Bands(samples, format.SampleRate));
			};
			capture.StartRecording();
			try { return await ready.Task.WaitAsync(TimeSpan.FromMilliseconds(350), ct); }
			catch (TimeoutException) { return new int[16]; }
			finally { capture.StopRecording(); }
		}
		catch (Exception e) when (e is System.Runtime.InteropServices.COMException or InvalidOperationException
			or NotSupportedException or NAudio.MmException) { return null; }
		finally { AudioGate.Release(); }
	}
}
