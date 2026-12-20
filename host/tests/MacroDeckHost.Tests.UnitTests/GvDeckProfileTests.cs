using System.Text.Json;
using MacroDeckHost.Application.Actions;
using MacroDeckHost.Application.MusicPlayer;
using MacroDeckHost.Application.Variables;
using MacroDeckHost.Infrastructure.Notifications;
using MacroDeckHost.Integrations.Keyboard.Actions;
using MacroDeckHost.Integrations.Keyboard.Native;
using MacroDeckHost.Integrations.System.Actions;
using MacroDeckHost.Platform.Applications;
using MacroDeckHost.Tests.UnitTests.Keyboard;
using MacroDeckHost.Tests.UnitTests.System;
using MacroDeckHost.Tests.UnitTests.TestSupport;
using MacroDeck.Sdk.Actions;
using MacroDeck.Sdk.MusicPlayer;
using Serilog;

namespace MacroDeckHost.Tests.UnitTests;

public class GvWindowCycleTests
{
	[Test]
	public void SelectsNewWindowBeforeReusingExistingOne()
	{
		if (!OperatingSystem.IsWindows()) { Assert.Ignore("Windows only"); return; }
		Assert.That(WindowsApplicationService.Pick([1, 2, 3], [1, 2], true), Is.EqualTo((nint)3));
		Assert.That(WindowsApplicationService.Pick([1], [1], false), Is.EqualTo((nint)0));
		Assert.That(WindowsApplicationService.Pick([2, 1], [1, 2], true), Is.EqualTo((nint)2));
		Assert.That(WindowsApplicationService.Pick([], [1], true), Is.EqualTo((nint)0));
	}

	[Test]
	public void PackagedLaunchTargetsAppInsteadOfExplorer()
	{
		if (!OperatingSystem.IsWindows()) { Assert.Ignore("Windows only"); return; }
		const string argument = @"shell:AppsFolder\Publisher_App!Test";
		Assert.That(WindowsApplicationService.PackagedId(@"C:\Windows\explorer.exe", argument), Is.EqualTo("Publisher_App!Test"));
		Assert.That(WindowsApplicationService.PackagedId("explorer.exe", null), Is.Null);
		Assert.That(WindowsApplicationService.PackagedId("other.exe", argument), Is.Null);
	}

	[Test]
	public void RetainsOrderAcrossFocusChangesAndRemovesClosedWindows()
	{
		List<nint> order = [];
		Assert.That(GvWindowCycle.Choose(order, [1, 2, 3], 1, false), Is.EqualTo((nint)2));
		Assert.That(GvWindowCycle.Choose(order, [2, 1, 3], 2, false), Is.EqualTo((nint)3));
		Assert.That(GvWindowCycle.Choose(order, [3, 2, 1], 3, false), Is.EqualTo((nint)1));
		Assert.That(GvWindowCycle.Choose(order, [1, 3, 2], 1, true), Is.EqualTo((nint)3));
		Assert.That(GvWindowCycle.Choose(order, [3, 1, 4], 3, true), Is.EqualTo((nint)1));
		Assert.That(GvWindowCycle.Choose(order, [], 3, true), Is.EqualTo((nint)0));
	}
}

public class GvDeckProfileTests
{
	private JsonElement[] _widgets = [];

	[OneTimeSetUp]
	public void LoadLocalProfile()
	{
		if (Environment.GetEnvironmentVariable("GVDECK_VALIDATE_LOCAL") != "1")
		{
			Assert.Ignore("Local profile validation is opt-in.");
		}

		var root = Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData);
		var file = Directory.EnumerateFiles(Path.Combine(root, "GVDeck", "data", "profiles"), "*.json").Single();
		using var profile = JsonDocument.Parse(File.ReadAllBytes(file));
		var folders = profile.RootElement.GetProperty("folders").EnumerateArray().ToArray();
		Assert.That(folders, Has.Length.EqualTo(2));
		_widgets = folders.SelectMany(folder => folder.GetProperty("widgets").EnumerateArray())
			.Select(widget => widget.Clone()).ToArray();
		Assert.That(_widgets, Has.Length.EqualTo(25));
		Assert.That(_widgets.Select(w => w.GetProperty("id").GetString()), Is.Unique);
	}

	[Test]
	public async Task ShortPressReachesExpectedDeviceBoundary([Range(0, 24)] int index)
	{
		var widget = _widgets[index];
		Assert.That(widget.GetProperty("type").GetString(), Is.EqualTo("ActionButton"));
		var data = widget.GetProperty("data").GetString()!;
		using var button = JsonDocument.Parse(data);
		using var flows = JsonDocument.Parse(button.RootElement.GetProperty("flows").GetString()!);
		var flow = flows.RootElement.EnumerateArray().Single();
		Assert.That(flow.GetProperty("triggerType").GetString(), Is.EqualTo("onShortPress"));
		var block = flow.GetProperty("children").EnumerateArray().Single();
		Assert.That(block.GetProperty("type").GetString(), Is.EqualTo("action"));
		var action = block.GetProperty("actionId").GetString();
		var parameters = block.GetProperty("parameters").EnumerateArray()
			.ToDictionary(p => p.GetProperty("name").GetString()!, p => p.GetProperty("value"), StringComparer.Ordinal);

		string? windowCommand = null;
		var keyboard = new FakeKeyboardInputService();
		var layout = new KeyboardLayoutService();
		var apps = new FakeApplicationService();
		var volume = new FakeVolumeService { Volume = .5f, Muted = false };
		var registry = new FakeIntegrationRegistry();
		registry.Add(new FakeIntegration
		{
			Id = "app.macro-deck.keyboard",
			Actions = [new PressKeyActionDefinition(keyboard, layout)]
		});
		registry.Add(new FakeIntegration
		{
			Id = "app.macro-deck.system",
			Actions =
			[
				new OpenWebsiteActionDefinition(apps), new LaunchApplicationActionDefinition(apps),
				new IncreaseVolumeActionDefinition(volume), new DecreaseVolumeActionDefinition(volume),
				new MuteVolumeActionDefinition(volume),
				new GvWindowAction("next", "", "", "", () => (windowCommand = "next") != null),
				new GvWindowAction("previous", "", "", "", () => (windowCommand = "previous") != null),
				new GvWindowAction("minimize", "", "", "", () => (windowCommand = "minimize") != null),
				new GvWindowAction("maximize", "", "", "", () => (windowCommand = "maximize") != null),
				new GvWindowAction("close", "", "", "", () => (windowCommand = "close") != null)
			]
		});
		var renderer = new VariableTemplateRenderer(new VariableRegistry());
		var executor = new FlowExecutor(registry, renderer, new ActionConditionEvaluator(renderer),
			new FakeSecretService(), new NullActionInteractions(), new NullUiInteractions(), new UserNotificationStore(),
			new MusicPlayerPollNudge(registry), new FakeHostLockState(), TestLocalization.Preferences,
			TestLocalization.Resolver, Log.Logger);
		var result = await executor.ExecuteAsync(new FlowExecutionRequest
		{
			FlowsSource = data,
			Trigger = TriggerSelector.ByType("onShortPress")
		}, CancellationToken.None);
		Assert.That(result.Status, Is.EqualTo(FlowExecutionStatus.Succeeded));
		var outcome = result.Actions.Single();
		Assert.That(outcome.Status, Is.EqualTo(ActionOutcomeStatus.Succeeded));
		Assert.That(outcome.ActionId == action, Is.True);

		// Compare private arguments as booleans so failure output never prints launch paths or URLs.
		switch (action)
		{
			case "gv-window-next":
			case "gv-window-previous":
			case "gv-window-minimize":
			case "gv-window-maximize":
			case "gv-window-close":
				Assert.That("gv-window-" + windowCommand, Is.EqualTo(action));
				break;
			case "press-key":
				var combo = parameters["combo"];
				Assert.That(layout.TryResolveKey(combo.GetProperty("key").GetString()!, out var key), Is.True);
				var modifiers = layout.ResolveModifiers(combo.GetProperty("modifiers").EnumerateArray()
					.Select(item => item.GetString()!));
				Assert.That(keyboard.Calls.Single() == $"combo:{modifiers}+{key}x{parameters["repeat"]}", Is.True);
				break;
			case "launch-application":
				var launch = apps.Launches.Single();
				Assert.That(!string.IsNullOrWhiteSpace(launch.Path) && launch.Path == parameters["path"].GetString(), Is.True);
				Assert.That((launch.Arguments ?? "") == parameters["arguments"].ToString(), Is.True);
				Assert.That((launch.WorkingDirectory ?? "") == parameters["workingDirectory"].ToString(), Is.True);
				Assert.That(launch.RunAsAdmin, Is.False);
				Assert.That(File.Exists(launch.Path), Is.True, "Application target is missing");
				Assert.That(string.IsNullOrWhiteSpace(launch.WorkingDirectory) || Directory.Exists(launch.WorkingDirectory),
					Is.True, "Working directory is missing");
				Assert.That(launch.Mode, Is.EqualTo(parameters["mode"].GetString() == "start-focus"
					? LaunchMode.StartFocus : LaunchMode.Start));
				break;
			case "open-website":
				var url = apps.OpenedWebsites.Single();
				Assert.That(Uri.TryCreate(url, UriKind.Absolute, out var site)
					&& site.Scheme is "http" or "https" && !string.IsNullOrWhiteSpace(site.Host), Is.True);
				Assert.That(!string.IsNullOrWhiteSpace(url) && url == parameters["url"].GetString(), Is.True);
				break;
			case "increase-volume":
			case "decrease-volume":
				var direction = action == "increase-volume" ? 1 : -1;
				Assert.That(volume.Volume, Is.EqualTo(.5f + direction * .05f).Within(.0001f));
				break;
			case "mute-volume":
				Assert.That(volume.Muted, Is.True);
				break;
			default:
				Assert.Fail("Unexpected local action type.");
				break;
		}
	}

	private sealed class NullActionInteractions : IActionInteractions
	{
		public void RequestItemPicker(
			string? originClientId,
			string instanceId,
			MusicPlayerCatalogItemKind kind,
			string? prompt = null)
		{
		}

		public void RequestDevicePicker(
			string? originClientId,
			string instanceId,
			bool startPlayback,
			string? prompt = null)
		{
		}
	}
}
