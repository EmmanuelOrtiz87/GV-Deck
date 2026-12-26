using System.Security.Claims;
using MacroDeckHost.Api.Controllers;
using MacroDeckHost.Application.Auth;
using MacroDeckHost.Application.HostLocking;
using MacroDeckHost.Integrations.System.Volume;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Mvc;

namespace MacroDeckHost.Tests.UnitTests.Api;

public class GvLiveTests
{
	[TestCase("launch-application","path","C:/private/Editor.exe","Editor")]
 [TestCase("open-website","url","https://example.org/private?token=abc","example.org")]
 [TestCase("open-website","url","file:///private","")]
 [TestCase("unknown","url","https://example.org","")]
 public void BoardTitleDoesNotExportArguments(string actionId,string name,string value,string expected)
 {
 var action=new {actionId,parameters=new[]{new {name,value}}};
 var flows=global::System.Text.Json.JsonSerializer.Serialize(new[]{new {children=new[]{action}}});
 var root=global::System.Text.Json.JsonSerializer.SerializeToElement(new {flows});
 Assert.That(GvBoardController.ActionTitle(root),Is.EqualTo(expected));
 }

 private sealed class Lock(bool locked) : IHostLockState
	{
		public bool IsLocked => locked;
		public bool IsSupported => true;
	}

	[TestCase("volume:0", 0)]
	[TestCase("volume:100", 100)]
	[TestCase("volume:47", 47)]
	[TestCase("volume:-1", null)]
	[TestCase("volume:101", null)]
	[TestCase("volume:50:extra", null)]
	[TestCase("volume:5.1", null)]
	[TestCase("volume:+1", null)]
	public void AbsoluteVolumeIsBounded(string action, int? expected) =>
		Assert.That(GvLiveController.VolumeLevel(action.Split(':')), Is.EqualTo(expected));

	[Test]
	public async Task OnlyPairedHttpsBearerMayReachTheAllowlist()
	{
		var context = new DefaultHttpContext();
		var api = new GvLiveController(new Lock(false), null!, null!) { ControllerContext = new() { HttpContext = context } };
		Assert.That(await api.Media(new("media", "info"), null!, null!, default), Is.TypeOf<ForbidResult>());
		foreach (var action in new[] { "spectrum", "weather:Madrid" })
			Assert.That(await api.Media(new("media", action), null!, null!, default), Is.TypeOf<ForbidResult>());
		context.Request.Scheme = "https";
		context.Request.Headers.Authorization = "Bearer synthetic";
		Assert.That(await api.Read(default), Is.TypeOf<ForbidResult>());
		context.User = new ClaimsPrincipal(new ClaimsIdentity([new Claim(AuthDefaults.DeviceClaim, Guid.NewGuid().ToString())], "test"));
		foreach (var invalid in new[] { "mix", "mixer:1", "mix:bad:5", "mix:" + new string('A',64) + ":101", "start", "exec:bad", "device", "next:key:extra", "device:key", "volume:101", "volume:-1" })
			Assert.That(await api.Media(new("media", invalid), null!, null!, default), Is.TypeOf<BadRequestResult>());
		var locked = new GvLiveController(new Lock(true), null!, null!) { ControllerContext = api.ControllerContext };
		foreach (var action in new[] { "spectrum", "weather:Madrid" })
			Assert.That((await locked.Media(new("media", action), null!, null!, default) as StatusCodeResult)?.StatusCode, Is.EqualTo(423));
		foreach (var action in new[] { "weather:", "weather:../", "weather:a&b", "spectrum:on" })
			Assert.That(await api.Media(new("media", action), null!, null!, default), Is.TypeOf<BadRequestResult>());
		Assert.That((await locked.Media(new("media", "play:key"), null!, null!, default) as StatusCodeResult)?.StatusCode, Is.EqualTo(423));
		Assert.That((await locked.Media(new("media", "mixer"), null!, null!, default) as StatusCodeResult)?.StatusCode, Is.EqualTo(423));
		Assert.That((await locked.Read(default) as StatusCodeResult)?.StatusCode, Is.EqualTo(423));
		context.Request.Headers.Clear();
		Assert.That(await api.Read(default), Is.TypeOf<ForbidResult>());
	}

	[Test]
	public void OnlyLocalTelemetryAndMediaAreExposed()
	{
		var routes = typeof(GvLiveController).GetMethods()
			.SelectMany(m => m.GetCustomAttributes(typeof(HttpPostAttribute), false))
			.Cast<HttpPostAttribute>().Select(a => a.Template ?? "");
		Assert.That(routes, Is.EquivalentTo(new[] { "", "/api/gv-media" }));
	}

	[Test]
	public async Task VolumeReadsCanShareAnAudioEndpointWithNAudio()
	{
		if (!OperatingSystem.IsWindows()) Assert.Ignore("Windows only");
		// Keep the NAudio wrapper alive without recording or modifying any audio.
		using var devices = new NAudio.CoreAudioApi.MMDeviceEnumerator();
		var service = VolumeServiceFactory.Create();
		var target = AudioTarget.DefaultOutput;
		var before = await service.GetVolumeAsync(target);
		await service.GetMuteAsync(target);
		var after = await service.GetVolumeAsync(target);
		Assert.That(after.HasValue, Is.EqualTo(before.HasValue));
		GC.KeepAlive(devices);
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
