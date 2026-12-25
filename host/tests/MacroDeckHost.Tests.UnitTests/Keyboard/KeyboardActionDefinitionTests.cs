using System.Text.Json;
using MacroDeckHost.Application.Ui.Handlers;
using MacroDeckHost.Tests.UnitTests.TestSupport;
using MacroDeckHost.Integrations.Keyboard;
using MacroDeck.Sdk.Actions;

namespace MacroDeckHost.Tests.UnitTests.Keyboard;

public class KeyboardActionDefinitionTests
{
	[TestCase("edit", "Ctrl+C,Ctrl+V,Ctrl+Z")]
	[TestCase("browser", "Ctrl+L,Ctrl+T,Ctrl+Shift+T")]
	[TestCase("code", "Ctrl+P,Ctrl+Shift+P,Ctrl+Shift+F")]
	[TestCase("media", "MediaTrackPrevious,MediaPlayPause,MediaTrackNext")]
	public void Starter_RoundTripsKeyboardParameters(string template, string expected)
	{
		var action = new KeyboardInputIntegration().Actions.Single(a => a.Id == "press-key");
		var keys = CreateFolderRequestMessageHandler.StarterKeys(template);
		Assert.That(string.Join(",", keys), Is.EqualTo(expected));
		Assert.That(CreateFolderRequestMessageHandler.StarterKeys("unknown"), Is.Empty);
		foreach (var shortcut in keys)
		{
			var data = CreateFolderRequestMessageHandler.BuildButton(shortcut, action, TestLocalization.Resolver, "es");
			using var button = JsonDocument.Parse(data);
			using var flows = JsonDocument.Parse(button.RootElement.GetProperty("flows").GetString()!);
			var block = flows.RootElement[0].GetProperty("children")[0];
			Assert.That(block.GetProperty("blockType").GetString(), Is.EqualTo("app.macro-deck.keyboard.press-key"));
			var combo = block.GetProperty("parameters").EnumerateArray()
				.Single(p => p.GetProperty("name").GetString() == "combo").GetProperty("value");
			Assert.That(combo.ValueKind, Is.EqualTo(JsonValueKind.Object));
			Assert.That(combo.GetProperty("modifiers").ValueKind, Is.EqualTo(JsonValueKind.Array));
			Assert.That(combo.GetProperty("key").GetString(), Is.Not.Empty);
			var (modifiers, key) = MacroDeckHost.Integrations.Keyboard.Actions.KeyboardActionValues.ReadHotkey(
				new Dictionary<string, object> { ["combo"] = combo.GetRawText() }, "combo");
			Assert.That(string.Join("+", modifiers.Append(key)), Is.EqualTo(shortcut));
		}
	}

	[TestCase("press-key")]
	[TestCase("type-text")]
	[TestCase("run-sequence")]
	public void Targetable_actions_expose_process_scoping_parameters(string actionId)
	{
		var action = new KeyboardInputIntegration().Actions.Single(a => a.Id == actionId);
		var names = action.Parameters.Select(p => p.Name).ToList();

		Assert.Multiple(() =>
		{
			Assert.That(names, Does.Contain("targetProcess"));
			Assert.That(names, Does.Contain("targetMode"));
		});
	}

	[Test]
	public void Target_process_is_backed_by_the_processes_options_source()
	{
		var pressKey = new KeyboardInputIntegration().Actions.Single(a => a.Id == "press-key");
		var targetProcess = pressKey.Parameters.Single(p => p.Name == "targetProcess");

		Assert.Multiple(() =>
		{
			Assert.That(targetProcess.Type, Is.EqualTo(ActionParameterType.Autocomplete));
			Assert.That(targetProcess.OptionsSourceId, Is.EqualTo("system.processes"));
		});
	}

	[Test]
	public void Hold_key_offers_a_target_without_focus_then_send()
	{
		var action = new KeyboardInputIntegration().Actions.Single(a => a.Id == "key-down");
		var targetMode = action.Parameters.Single(p => p.Name == "targetMode");

		Assert.Multiple(() =>
		{
			Assert.That(action.Parameters.Select(p => p.Name), Does.Contain("targetProcess"));
			Assert.That(targetMode.Options!.Select(o => o.Value), Is.EquivalentTo(new[] { "focused", "background" }));
		});
	}

	[Test]
	public void Release_key_needs_no_target_because_it_releases_wherever_the_key_is_held()
	{
		var action = new KeyboardInputIntegration().Actions.Single(a => a.Id == "key-up");
		Assert.That(action.Parameters.Select(p => p.Name), Does.Not.Contain("targetProcess"));
	}
}
