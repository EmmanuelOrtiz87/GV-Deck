using System.Diagnostics;
using System.Runtime.Versioning;
using MacroDeckHost.Application.Deck;
using MacroDeckHost.Application.Devices;
using MacroDeckHost.Domain.Entities;
using MacroDeckHost.Domain.Enums;
using MacroDeckHost.Infrastructure.Caching;
using MacroDeckHost.Infrastructure.Deck;
using MacroDeckHost.Platform.Focus;
using MacroDeckHost.Tests.UnitTests.TestSupport;
using MacroDeckHost.Tests.UnitTests.Triggers;
using Serilog;

namespace MacroDeckHost.Tests.UnitTests.Deck;

// Read the actual foreground via the production watcher. Replay both identities into a
// memory-only coordinator. No window activation, titles, persisted rules, or device traffic.
[TestFixture]
public sealed class GvDeckLiveFocusTests
{
	[Test]
	public async Task Windows_foreground_enters_another_profile_and_returns_on_replayed_focus_loss()
	{
		if (!OperatingSystem.IsWindows() || Environment.GetEnvironmentVariable("GVDECK_VALIDATE_FOCUS") != "1")
		{
			Assert.Ignore("Requires opt-in from an interactive Windows desktop.");
			return;
		}

		var active = await ReadForeground();
		var other = ReadOtherWindow(active);
		var device = Guid.NewGuid();
		using var logger = new LoggerConfiguration().CreateLogger();
		using var profiles = new ProfileCache(new InMemoryProfileStore(), logger);
		await profiles.InitializeCache();
		var folders = new FolderCache(profiles);
		var home = new FolderEntity
		{
			Id = Guid.NewGuid(), ProfileId = Guid.NewGuid(), Name = "Home", Order = 0, Rows = 3, Columns = 5
		};
		var target = new FolderEntity
		{
			Id = Guid.NewGuid(), ProfileId = Guid.NewGuid(), Name = "Focus", Order = 0, Rows = 3, Columns = 5,
			FocusRules =
			[
				new FolderFocusRule
				{
					Id = Guid.NewGuid(), Enabled = true, ApplicationIdentity = active.ExecutablePath!,
					IdentityKind = ApplicationIdentityKind.ExecutablePath, DeviceId = device, ReturnOnFocusLoss = true
				}
			]
		};
		foreach (var folder in new[] { home, target })
		{
			await profiles.AddOrUpdate(new ProfileEntity { Id = folder.ProfileId, Name = folder.Name });
			await folders.AddOrUpdate(folder);
		}

		var tracker = new DeviceConnectionTracker(new RecordingEventBus(), TimeProvider.System, new DeckClientTracker(logger));
		tracker.Attach("test", device, () => { });
		tracker.Register("test", "test");
		var navigator = new Navigator();
		var coordinator = new ApplicationFocusCoordinator(folders, tracker, navigator, logger, new ProviderDevicePresenceTracker());
		await coordinator.OnFolderReported(device, home.Id, null, false, CancellationToken.None);
		await coordinator.OnFocusChanged(other, CancellationToken.None);
		Assert.That(navigator.Calls, Is.Empty);
		await coordinator.OnFocusChanged(active, CancellationToken.None);
		var call = navigator.Calls.Single();
		Assert.That(call.Device, Is.EqualTo(device));
		Assert.That(call.Folder, Is.EqualTo(target.Id));
		Assert.That(call.Token, Is.Not.EqualTo(Guid.Empty));
		await coordinator.OnFolderReported(device, target.Id, call.Token.ToString("D"), false, CancellationToken.None);
		await coordinator.OnFocusChanged(active, CancellationToken.None);
		Assert.That(navigator.Calls, Has.Count.EqualTo(1));
		await coordinator.OnFocusChanged(other, CancellationToken.None);
		Assert.That(navigator.Calls.Last().Device, Is.EqualTo(device));
		Assert.That(navigator.Calls.Select(c => c.Folder), Is.EqualTo(new[] { target.Id, home.Id }));
	}

	private static async Task<FocusedApplication> ReadForeground()
	{
		using var watcher = new FocusedApplicationWatcher();
		Assert.That(watcher.IsSupported, Is.True);
		using var timeout = new CancellationTokenSource(TimeSpan.FromSeconds(5));
		await using var observations = watcher.WatchAsync(timeout.Token).GetAsyncEnumerator();
		Assert.That(await observations.MoveNextAsync(), Is.True);
		var active = observations.Current;
		Assert.That(active.ProcessId, Is.Positive);
		Assert.That(Path.IsPathFullyQualified(active.ExecutablePath ?? ""), Is.True);
		TestContext.Progress.WriteLine(watcher.IsDegraded ? "Windows polling" : "Windows native foreground watcher");
		return active;
	}

	[SupportedOSPlatform("windows")]
	private static FocusedApplication ReadOtherWindow(FocusedApplication active)
	{
		foreach (var name in new[] { "GVDeck", "Codex", "explorer" })
		{
			var matches = Process.GetProcessesByName(name);
			try
			{
				foreach (var process in matches)
				{
					if (process.Id == active.ProcessId || process.HasExited) continue;
					var candidate = WindowsFocusedWindowResolver.Resolve(process.MainWindowHandle);
					if (candidate?.ExecutablePath is not { Length: > 0 } path ||
						string.Equals(path, active.ExecutablePath, StringComparison.OrdinalIgnoreCase)) continue;
					return new FocusedApplication(candidate.ProcessId, path, candidate.ProcessName, candidate.BundleId);
				}
			}
			finally
			{
				foreach (var process in matches) process.Dispose();
			}
		}

		throw new InvalidOperationException("A second Windows application is required for the replay.");
	}

	private sealed class Navigator : IDeviceDeckNavigator
	{
		public List<(Guid Device, Guid Folder, Guid Token)> Calls { get; } = [];

		public Task<bool> ChangeFolderOnDeviceAsync(Guid deviceId, Guid folderId, Guid navigationToken, CancellationToken cancellationToken)
		{
			Calls.Add((deviceId, folderId, navigationToken));
			return Task.FromResult(true);
		}

		public Task<bool> ChangeProfileOnDeviceAsync(Guid deviceId, string profileId, CancellationToken cancellationToken)
			=> throw new NotSupportedException();
	}
}
