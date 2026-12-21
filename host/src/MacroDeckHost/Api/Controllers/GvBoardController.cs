using MacroDeckHost.Integrations.System.Actions;
using MacroDeckHost.Application.Icons;
using System.Security.Cryptography;
using System.Text;
using System.Text.Json;
using System.Threading.Channels;
using MacroDeckHost.Application.Auth;
using MacroDeckHost.Application.Caching;
using MacroDeckHost.Application.Deck;
using MacroDeckHost.Application.Devices;
using MacroDeckHost.Application.HostLocking;
using MacroDeckHost.Application.Ui.Transport;
using MacroDeckHost.Application.Ui.Transport.Messages.Folders;
using MacroDeckHost.Auth;
using MacroDeckHost.Domain.Widgets;
using MacroDeckHost.Ui;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace MacroDeckHost.Api.Controllers;

[ApiController]
[Route("api/gv-board")]
[Authorize(Policy = AuthPolicies.ClientAccess)]
[ResponseCache(NoStore = true, Location = ResponseCacheLocation.None)]
public sealed class GvBoardController(IFolderCache folders, IProfileCache profiles, IDeviceService devices, IHostLockState host,
	DeviceConnectionTracker connections, WebSocketUiTransport transport, IApplicationFocusCoordinator focus,
	DeckClientTracker clients, IIconService icons) : ControllerBase
{
	private sealed record Artwork(string Title, Guid? Icon, string ActionTitle);
	internal static string ActionTitle(JsonElement root)
	{
		try
		{
			if (!root.TryGetProperty("flows", out var raw)) return "";
			using var flows = JsonDocument.Parse(raw.GetString() ?? "[]");
			if (flows.RootElement.GetArrayLength() != 1) return "";
			var steps = flows.RootElement[0].GetProperty("children");
			if (steps.GetArrayLength() != 1) return "";
			var action = steps[0];
			JsonElement Parameter(string name)
			{
				foreach (var p in action.GetProperty("parameters").EnumerateArray())
					if (p.GetProperty("name").GetString() == name) return p.GetProperty("value");
				return default;
			}
			string Text(string name) => Parameter(name) is { ValueKind: JsonValueKind.String } v ? v.GetString() ?? "" : "";
			string Safe(string value) => value.Length is > 0 and <= 64 &&
				value.All(c => char.IsAsciiLetterOrDigit(c) || " .+-_".Contains(c)) ? value : "";
			switch (action.GetProperty("actionId").GetString())
			{
				case "launch-application":
					var file = Path.GetFileNameWithoutExtension(Text("path").Replace('\\','/'));
					if (file.Equals("explorer", StringComparison.OrdinalIgnoreCase))
					{
						var args = Text("arguments");
						if (args.Length == 0) return "Explorador";
						if (!args.StartsWith(@"shell:AppsFolder\", StringComparison.OrdinalIgnoreCase)) return "";
						var package = args.Split('\\').Last().Split('_')[0];
						return Safe(package.Split('.').Last());
					}
					return Safe(file);
				case "open-website":
					return Uri.TryCreate(Text("url"), UriKind.Absolute, out var url) && url.Scheme is "https" or "http" ? Safe(url.IdnHost) : "";
				case "press-key":
					var combo = Parameter("combo");
					var key = combo.GetProperty("key").GetString();
					var parts = combo.GetProperty("modifiers").EnumerateArray().Select(m => m.GetString()).Append(key);
					return Safe(string.Join(" + ", parts)) switch
					{
						"MediaTrackPrevious" => "Pista anterior",
						"MediaTrackNext" => "Pista siguiente",
						"MediaPlayPause" => "Reproducir o pausar",
						var other => other
					};
				case "increase-volume": return "Subir volumen";
				case "decrease-volume": return "Bajar volumen";
				case "mute-volume": return "Alternar silencio";
				case "gv-window-next": return "Ventana siguiente";
				case "gv-window-previous": return "Ventana anterior";
				case "gv-window-minimize": return "Minimizar";
				case "gv-window-maximize": return "Maximizar";
				case "gv-window-close": return "Cerrar ventana";
				default: return "";
			}
		}
		catch (Exception e) when (e is JsonException or InvalidOperationException or KeyNotFoundException or UriFormatException) { return ""; }
	}

	private static Artwork? Details(string data)
	{
		try
		{
			using var doc = JsonDocument.Parse(data);
			var root = doc.RootElement;
			if (root.ValueKind != JsonValueKind.Object) return null;
			string title = root.TryGetProperty("label", out var text) && text.ValueKind == JsonValueKind.String
				? text.GetString()!.Trim() : "";
			Guid? id = root.TryGetProperty("icon", out var icon) && icon.ValueKind == JsonValueKind.Object &&
				icon.TryGetProperty("reference", out var reference) && reference.ValueKind == JsonValueKind.String &&
				reference.TryGetGuid(out var guid) ? guid : null;
			return new Artwork(title[..Math.Min(80,title.Length)], id, ActionTitle(root));
		}
		catch (JsonException) { return null; }
	}

	private static string? WindowControl(string data)
	{
		if (!data.Contains("gv-window-", StringComparison.Ordinal)) return null;
		try
		{
			using var config = JsonDocument.Parse(data);
			using var flows = JsonDocument.Parse(config.RootElement.GetProperty("flows").GetString() ?? "[]");
			if (flows.RootElement.GetArrayLength() != 1) return null;
			var steps = flows.RootElement[0].GetProperty("children");
			if (steps.GetArrayLength() != 1 || steps[0].GetProperty("integrationId").GetString() != "app.macro-deck.system") return null;
			return steps[0].GetProperty("actionId").GetString() switch
			{
				"gv-window-minimize" => "minimize",
				"gv-window-maximize" => "maximize",
				"gv-window-close" => "close",
				_ => null
			};
		}
		catch (Exception e) when (e is JsonException or InvalidOperationException or KeyNotFoundException) { return null; }
	}

	public sealed record Subscription(Guid? Folder, bool Manual, bool PreviewClose = false, bool Artwork = false);

	// A read-only subscription. Only send the paired device its own navigation and key metadata.
	[HttpPost]
	public async Task<IActionResult> Subscribe(Subscription request, CancellationToken cancelled)
	{
		if (!Request.IsHttps || !Guid.TryParse(User.FindFirst(AuthDefaults.DeviceClaim)?.Value, out var device))
			return Forbid();
		if (host.IsLocked) return StatusCode(423);
		if (request.PreviewClose) return GvWindowTarget.Preview(device) is { } preview ? Ok(preview) : Conflict();
		var startup = await devices.ResolveStartupProfileId(device);
		var available = folders.GetAllFolders();
		var initial = available.Find(f => f.Id == request.Folder)
			?? available.OrderByDescending(f => f.ProfileId.ToString() == startup)
				.ThenByDescending(f => f.IsDefault).ThenBy(f => f.Order).FirstOrDefault();
		if (initial is null) return NoContent();
		var current = initial.Id;
		var id = "gv-" + Guid.NewGuid().ToString("N");
		var client = "android-" + device.ToString("N");
		using var lifetime = CancellationTokenSource.CreateLinkedTokenSource(cancelled, connections.ShutdownToken);
		lifetime.CancelAfter(TimeSpan.FromMinutes(10));
		var ct = lifetime.Token;
		var queue = Channel.CreateBounded<FolderNavigationEvent>(new BoundedChannelOptions(4)
			{ FullMode = BoundedChannelFullMode.DropOldest, SingleReader = true });
		if (!transport.Add(id, (message, _) =>
		{
			if (message.Payload is FolderNavigationEvent nav) queue.Writer.TryWrite(nav);
			return ValueTask.FromResult(true);
		})) return Conflict();

		try
		{
			connections.Attach(id, device, HttpContext.Abort, User);
			await transport.AddToGroup(id, UiDeviceGroups.For(device), ct);
			connections.Register(id, client);
			await focus.OnFolderReported(device, current, null, !request.Manual, ct);
			Response.ContentType = "application/x-ndjson";
			Response.Headers.CacheControl = "no-store, no-transform";
			var art = new Dictionary<Guid,string>();
			string? previous = null;
			while (!ct.IsCancellationRequested && !host.IsLocked)
			{
				while (queue.Reader.TryRead(out var nav))
				{
					if (nav.Command != "changeTo" || !Guid.TryParse(nav.FolderId, out var target)
						|| folders.GetFolderById(target) is null) continue;
					current = target;
					await focus.OnFolderReported(device, current, nav.NavigationToken, false, ct);
				}
				var folder = folders.GetFolderById(current);
				if (folder is null) break;
				clients.Publish(clients.Report(client, device, folder.ProfileId.ToString(), current.ToString()));
				var profile = profiles.GetById(folder.ProfileId);
				var entries = folders.GetFoldersByProfileId(folder.ProfileId).OrderBy(f => f.Order)
					.SelectMany(f => f.Widgets.Where(w => w.Type == WidgetTypeIds.ActionButton && w.Data is not null)
						.Select(w => new {
							key = $"b/{f.Id}/{w.Id}",
							rows = f.Rows ?? profile?.DefaultRows,
							columns = f.Columns ?? profile?.DefaultColumns,
							x = w.PositionX, y = w.PositionY, width = w.Width, height = w.Height,
							label = $"{f.Name[..Math.Min(f.Name.Length,40)]} · {w.PositionY + 1} × {w.PositionX + 1}",
							artwork = request.Artwork && f.Id == current ? Details(w.Data!) : null,
							window = WindowControl(w.Data!),
							digest = Convert.ToHexStringLower(SHA256.HashData(Encoding.UTF8.GetBytes(w.Data!)))
						})).Take(256).ToArray();
				var signature = JsonSerializer.Serialize(new {current,entries});
				bool changed = previous != signature;
				if (changed)
				{
					previous = signature;
					art.Clear();
					int budget = 512 * 1024;
					foreach (var idToLoad in entries.Select(e => e.artwork?.Icon).OfType<Guid>().Distinct().Take(48))
					{
						var result = await icons.GetImage(idToLoad, 128, true, true, ct);
						if (!result.Success) continue;
						await using var input = result.Data!.Content;
						var buffer = new byte[Math.Min(budget, 32768) + 1];
						int size = await input.ReadAtLeastAsync(buffer, buffer.Length, false, ct);
						if (size == 0 || size == buffer.Length) continue;
						art[idToLoad] = Convert.ToBase64String(buffer, 0, size);
						budget -= size;
						if (budget == 0) break;
					}
				}
				var json = changed ? JsonSerializer.Serialize(new {folder = current, client, entries, art}) : "";
				await Response.WriteAsync(json + "\n", ct);
				await Response.Body.FlushAsync(ct);
				using var tick = CancellationTokenSource.CreateLinkedTokenSource(ct);
				tick.CancelAfter(TimeSpan.FromSeconds(3));
				try { await queue.Reader.WaitToReadAsync(tick.Token); }
				catch (OperationCanceledException) when (!ct.IsCancellationRequested) { /* heartbeat */ }
			}
		}
		catch (OperationCanceledException) when (ct.IsCancellationRequested) { /* normal disconnect */ }
		finally
		{
			transport.Remove(id);
			connections.Remove(id);
		}
		return new EmptyResult();
	}
}
