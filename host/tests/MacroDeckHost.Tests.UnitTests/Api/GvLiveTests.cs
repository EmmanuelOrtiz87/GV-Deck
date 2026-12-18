using System.Security.Claims;
using MacroDeckHost.Api.Controllers;
using MacroDeckHost.Application.Auth;
using MacroDeckHost.Application.HostLocking;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Mvc;

namespace MacroDeckHost.Tests.UnitTests.Api;

public class GvLiveTests
{
	private sealed class Lock(bool locked) : IHostLockState
	{
		public bool IsLocked => locked;
		public bool IsSupported => true;
	}

	[Test]
	public async Task OnlyPairedHttpsBearerMayReachTheAllowlist()
	{
		var context = new DefaultHttpContext();
		var api = new GvLiveController(new Lock(false), null!, null!) { ControllerContext = new() { HttpContext = context } };
		var unknown = new GvLiveController.Command("../../tool", "start");
		Assert.That(await api.Media(new("media", "info"), null!, null!, default), Is.TypeOf<ForbidResult>());
		Assert.That(await api.Control(unknown, default), Is.TypeOf<ForbidResult>());
		context.Request.Scheme = "https";
		context.Request.Headers.Authorization = "Bearer synthetic";
		Assert.That(await api.Read(default), Is.TypeOf<ForbidResult>());
		context.User = new ClaimsPrincipal(new ClaimsIdentity([new Claim(AuthDefaults.DeviceClaim, Guid.NewGuid().ToString())], "test"));
		Assert.That(await api.Control(unknown, default), Is.TypeOf<BadRequestResult>());
		Assert.That(await api.Control(new("agenda","exec"), default), Is.TypeOf<BadRequestResult>());
		foreach (var invalid in new[] { "start", "exec:bad", "device", "next:key:extra", "device:key" })
			Assert.That(await api.Media(new("media", invalid), null!, null!, default), Is.TypeOf<BadRequestResult>());
		var locked = new GvLiveController(new Lock(true), null!, null!) { ControllerContext = api.ControllerContext };
		Assert.That((await locked.Media(new("media", "play:key"), null!, null!, default) as StatusCodeResult)?.StatusCode, Is.EqualTo(423));
		Assert.That((await locked.Read(default) as StatusCodeResult)?.StatusCode, Is.EqualTo(423));
		Assert.That((await locked.Control(new("music", "start"), default) as StatusCodeResult)?.StatusCode, Is.EqualTo(423));
		context.Request.Headers.Clear();
		Assert.That(await api.Read(default), Is.TypeOf<ForbidResult>());
	}

	[Test]
	public async Task ToolCommandsAreFixedAndDoNotInheritSecrets()
	{
		foreach (var tool in GvTool.List)
		{
			var state = await tool.Inspect([], default);
			var open = tool.Launch(state with { Online = true, Action = "open" });
			Assert.That(open.FileName, Does.StartWith("http://127.0.0.1:"));
			if (tool.Id == "command")
				Assert.Throws<InvalidOperationException>(() => tool.Launch(state with { Action = "start" }));
			else
			{
				var launch = tool.Launch(state with { Action = "start" });
				Assert.That(launch.UseShellExecute, Is.False);
				Assert.That(launch.CreateNoWindow, Is.True);
				Assert.That(launch.Environment.ContainsKey("MACRODECK_LOOPBACK_SECRET"), Is.False);
				Assert.That(launch.Environment.ContainsKey("NODE_OPTIONS"), Is.False);
			}
		}
	}

	[Test]
	public async Task LocalStats()
	{
		if (!OperatingSystem.IsWindows()) Assert.Ignore("Windows only");
		var first = GvStats.Sample();
		await Task.Delay(100);
		var next = GvStats.Sample();
		Assert.That(first.Ram, Is.InRange(0, 100));
		Assert.That(next.Cpu, Is.InRange(0, 100));
		if (next.Battery.HasValue) Assert.That(next.Battery, Is.InRange(0, 100));
	}
}

public class GvActivityTests
{
	[Test]
	public void StartupOnlyExposesObservedCountersAndExpiresRunningState()
	{
		var now = DateTimeOffset.UtcNow;
		var path = Path.GetTempFileName();
		try
		{
			GvActivity.Startup? Read(string status, int age, int step = 3)
			{
				File.WriteAllText(path, global::System.Text.Json.JsonSerializer.Serialize(new {
					status, updatedAt = now.AddSeconds(-age), stepNum = step, totalSteps = 4,
					lazyLaunched = 1, lazyTotal = 8, failed = new[] { "private" }, currentStep = "private"
				}));
				return GvActivity.ReadStartup(path, now);
			}
			Assert.That(Read("running", 20), Is.EqualTo(new GvActivity.Startup("running", 3, 4, 1, 8, 1, 20)));
			Assert.That(Read("running", 120)?.Status, Is.EqualTo("stale"));
			Assert.That(Read("done", 500, 4)?.Status, Is.EqualTo("done"));
			Assert.That(Read("failed", 1)?.Status, Is.EqualTo("failed"));
			Assert.That(Read("private", 1), Is.Null);
			Assert.That(Read("running", -1), Is.Null);
			Assert.That(Read("running", 1, 5), Is.Null);
			File.WriteAllText(path, "{");
			Assert.That(GvActivity.ReadStartup(path, now), Is.Null);
		}
		finally { File.Delete(path); }
	}

	[Test]
	public void ReportsOnlyObservedTurnsAndLatestKnownOutcomes()
	{
		var now = DateTimeOffset.UtcNow;
		var folder = Directory.CreateTempSubdirectory();
		try
		{
			var missing = GvActivity.Read(folder.FullName, ["doc-agent"], now);
			Assert.That(missing.RecentSessions, Is.Null);
			Assert.That(missing.Results, Is.Empty);
			var metrics = folder.CreateSubdirectory("live-metrics");
			foreach (var age in new[] { -1, 0, 6 })
				File.WriteAllText(Path.Combine(metrics.FullName, $"{age}.json"),
					global::System.Text.Json.JsonSerializer.Serialize(new { turns = new[] { new { timestamp = now.AddMinutes(-age), toolCalls = 4 } } }));
			string Entry(string target, string result, int age) =>
				global::System.Text.Json.JsonSerializer.Serialize(new { target, result, timestamp = now.AddMinutes(-age), task = "private" });
			File.WriteAllLines(Path.Combine(folder.FullName, "inter-agent-calls.jsonl"),
				[Entry("doc-agent", "ok", 2), Entry("doc-agent", "fail", 3), Entry("doc-agent", "fail", -1),
				Entry("other", "ok", 1), Entry("doc-agent", "private", 0), "{"]);
			var activity = GvActivity.Read(folder.FullName, ["doc-agent"], now);
			Assert.That(activity.RecentSessions, Is.EqualTo(1));
			Assert.That(activity.RecentTurns, Is.EqualTo(1));
			Assert.That(activity.RecentTools, Is.EqualTo(4));
			Assert.That(activity.Results, Is.EqualTo(new[] { new GvActivity.Outcome("doc-agent", "ok", 120) }));
		}
		finally { folder.Delete(true); }
	}
}
