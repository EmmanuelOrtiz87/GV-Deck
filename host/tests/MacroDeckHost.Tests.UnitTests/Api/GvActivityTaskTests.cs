using MacroDeckHost.Api.Controllers;

namespace MacroDeckHost.Tests.UnitTests.Api;

public class GvActivityTaskTests
{
	[Test]
	public void OnlyReturnsRecentAllowlistedReceiptsWithValidTimeline()
	{
		var folder = Directory.CreateTempSubdirectory();
		try
		{
			var now = DateTimeOffset.UtcNow;
			void Write(string id, string status, int seconds, int? age = null)
			{
				File.WriteAllText(Path.Combine(folder.FullName, id + ".json"), global::System.Text.Json.JsonSerializer.Serialize(new
				{
					id, status, startedAt = now.AddSeconds(-seconds),
					finishedAt = age.HasValue ? now.AddSeconds(-age.Value) : (DateTimeOffset?)null,
					timeoutMs = 5000, script = "private"
				}));
			}
			Write("mcp-operability", "running", 5);
			Write("model-health-probe", "ok", 5, 2);
			Write("agent-operability", "running", 1);
			Write("db-health-check", "ok", 6, 7);
			Write("maintenance-watchtower", "failed", 86401, 86400);
			Write("unknown", "ok", 3, 2);
			Write("graphify-refresh", "ok", 4, -1);
			File.WriteAllText(Path.Combine(folder.FullName, "engram-judge-semantic.json"), "{");
			Assert.That(GvActivity.Steps(folder.FullName, now), Is.EqualTo(new[]
			{
				new GvActivity.Step("agent-operability", "running", 1, null),
				new GvActivity.Step("model-health-probe", "ok", 2, 3000),
				new GvActivity.Step("mcp-operability", "stale", 5, null)
			}));
		}
		finally { folder.Delete(true); }
	}
}
