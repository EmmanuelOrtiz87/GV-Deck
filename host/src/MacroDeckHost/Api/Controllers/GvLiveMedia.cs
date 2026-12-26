using System.Security.Cryptography;
using System.Text;
using MacroDeck.Sdk.MusicPlayer;
using MacroDeckHost.Application.MusicPlayer;
using Microsoft.AspNetCore.Mvc;
using MacroDeckHost.Integrations.System.Volume;

namespace MacroDeckHost.Api.Controllers;

public sealed partial class GvLiveController
{
	private static readonly SemaphoreSlim MediaGate = new(1, 1);

	internal static string MediaKey(string value) =>
		Convert.ToHexString(SHA256.HashData(Encoding.UTF8.GetBytes(value)));

	private static string Label(string? text) =>
		text is { Length: > 0 and <= 100 } && !text.Any(char.IsControl) ? text : "";

	internal static int? VolumeLevel(string[] args) =>
		args is ["volume", { Length: > 0 and <= 3 } raw]
		&& int.TryParse(raw, global::System.Globalization.NumberStyles.None,
			global::System.Globalization.CultureInfo.InvariantCulture, out var level)
		&& level is >= 0 and <= 100 ? level : null;

	[HttpPost("/api/gv-media")]
	public async Task<IActionResult> Media(Command request, [FromServices] IMusicPlayerRegistry registry,
		[FromServices] IMusicPlayerArtworkService artwork, CancellationToken ct)
	{
		if (Denied() is { } failure) return failure;
		if (request.Id != "media" || request.Action is not { Length: > 0 and <= 160 }) return BadRequest();
		var args = request.Action.Split(':');
		var youtube = args[0] == "ytm";
		if (youtube)
		{
			args = args[1..];
			if (args is not (["info"] or ["play" or "pause" or "previous" or "next", { Length: 64 }])) return BadRequest();
		}
		if (args is ["spectrum"])
		{
			var bands = await GvPanels.Spectrum(ct);
			return Denied() ?? Ok(new { bands });
		}
		if (args is ["weather", var city] && GvPanels.ValidCity(city))
		{
			var forecast = await GvPanels.Conditions(city, ct);
			return Denied() ?? Ok(new { forecast });
		}
		var level = VolumeLevel(args);
		var mix = args is ["mix", { Length: 64 }, var raw] ? VolumeLevel(["volume", raw]) : null;
		if (level is null && mix is null && args is not ["mixer"] && args is not (["info"] or ["play" or "pause" or "next" or "previous", _] or ["device", _, _]))
			return BadRequest();
		if (!await MediaGate.WaitAsync(0, ct)) return StatusCode(429);
		try
		{
			if (mix.HasValue || args is ["mixer"])
			{
				if (!OperatingSystem.IsWindows()) return StatusCode(501);
				if (Denied() is { } refusal) return refusal;
				var sessions = GvMixer.Visit(mix.HasValue ? args[1] : null, mix);
				if (mix.HasValue && sessions.Count == 0) return Conflict();
				return Denied() ?? Ok(new { success = true, sessions });
			}
			if (level is int percent)
			{
				if (!volume.IsSupported) return Conflict();
				if (Denied() is { } blocked) return blocked;
				return Ok(new { success = await volume.SetVolumeAsync(AudioTarget.DefaultOutput, percent / 100f, ct) });
			}
			var providers = youtube ? registry.GetInstances().Where(i =>
				i.IntegrationId == MacroDeckHost.Integrations.YtmDesktop.YtmDesktopIntegration.IntegrationId)
				.Select(i => i.InstanceId).ToHashSet(StringComparer.Ordinal) : null;
			var state = music.GetAll().Where(p => p.IsConnected && !p.IsUnavailable &&
				(providers is null || p.InstanceId is { } instanceId && providers.Contains(instanceId)))
				.OrderByDescending(p => p.IsPlaying).FirstOrDefault();
			if (state?.InstanceId is not { Length: > 0 } id || registry.GetPlayer(id) is not { } player)
				return Ok(new { available = false });
			var key = MediaKey(id);
			if (args.Length > 1 && args[1] != key) return Conflict();
			if (args[0] == "info")
			{
				byte[]? cover = null;
				if (state.ArtworkId is { Length: > 0 } art)
				{
					try { cover = (await artwork.GetImage(id, art, 128, ct))?.Content; }
					catch (Exception) when (!ct.IsCancellationRequested) { /* Optional provider capability. */ }
				}
				IReadOnlyList<MusicPlayerDevice> devices = [];
				if (player is IMusicPlayerDeviceProvider source)
				{
					try { devices = await source.GetDevicesAsync(ct); }
					catch (Exception) when (!ct.IsCancellationRequested) { /* Transport controls remain usable. */ }
				}
				return Denied() ?? Ok(new {
					available = true, key, playing = state.IsPlaying,
					title = Label(state.TrackName), artist = Label(state.ArtistName),
					cover = cover is { Length: <= 30000 } ? cover : null,
					devices = devices.Where(d => Label(d.Name) != "" && !string.IsNullOrEmpty(d.Id)).Take(12)
						.Select(d => new { d.Name, d.IsActive, key = MediaKey(d.Id) })
				});
			}
			if (Denied() is { } denied) return denied;
			switch (args[0])
			{
				case "play": await player.PlayAsync(ct); break;
				case "pause": await player.PauseAsync(ct); break;
				case "next": await player.NextAsync(ct); break;
				case "previous": await player.PreviousAsync(ct); break;
				case "device":
					if (player is not IMusicPlayerDeviceProvider provider) return Conflict();
					var listed = await provider.GetDevicesAsync(ct);
					var device = listed.FirstOrDefault(d => !string.IsNullOrEmpty(d.Id) && MediaKey(d.Id) == args[2]);
					if (device is null || device.IsActive) return Conflict();
					if (Denied() is { } blocked) return blocked;
					await provider.TransferPlaybackAsync(device.Id, state.IsPlaying, ct);
					break;
				default: return BadRequest();
			}
			return Ok(new { success = true });
		}
		catch (Exception) when (!ct.IsCancellationRequested) { return StatusCode(503); }
		finally { MediaGate.Release(); }
	}
}
