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
		Assert.That(await api.Control(unknown, default), Is.TypeOf<ForbidResult>());
		context.Request.Scheme = "https";
		context.Request.Headers.Authorization = "Bearer synthetic";
		Assert.That(await api.Read(default), Is.TypeOf<ForbidResult>());
		context.User = new ClaimsPrincipal(new ClaimsIdentity([new Claim(AuthDefaults.DeviceClaim, Guid.NewGuid().ToString())], "test"));
		Assert.That(await api.Control(unknown, default), Is.TypeOf<BadRequestResult>());
		Assert.That(await api.Control(new("agenda","exec"), default), Is.TypeOf<BadRequestResult>());
		var locked = new GvLiveController(new Lock(true), null!, null!) { ControllerContext = api.ControllerContext };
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
