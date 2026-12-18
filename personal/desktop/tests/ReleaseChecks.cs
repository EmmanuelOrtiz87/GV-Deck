using System.Security.Cryptography;
using System.Text.Json;

static class ReleaseChecks
{
    internal static async Task Run(bool online)
    {
        byte[] bytes = [1,2,3];
        var digest = "sha256:" + Convert.ToHexStringLower(SHA256.HashData(bytes));
        var windowsDigest = "sha256:" + new string('0',64);
        var metadata = JsonSerializer.Serialize(new {
            tag_name="v1.1.0", draft=false, prerelease=false, assets=new[]{
                new {name="GV-Deck-1.1.0-Android.apk", state="uploaded", digest, id=1, size=3},
                new {name="GV-Deck-1.1.0-Windows-x64.exe", state="uploaded", digest=windowsDigest, id=2, size=3}
            }
        });
        DeckRelease Parse(string input) => DeckRelease.Parse(JsonSerializer.Deserialize<JsonElement>(input));
        var original = metadata.Replace(windowsDigest,digest);
        var release = Parse(metadata);
        if (release.Version!=new Version(1,1,0) || release.WindowsSetup.Id != 2) throw new InvalidProgramException("Selection");
        foreach (var invalid in new[]{original, metadata.Replace("uploaded","starter"),metadata.Replace("\"id\":2","\"id\":1"),metadata.Replace("false","true"), metadata.Replace("v1.1.0","v1.2.0"),
            metadata.Replace(digest,"sha256:001"),metadata.Replace("v1.1.0","../v1.1.0")}) {
            try { Parse(invalid); throw new InvalidProgramException("Invalid release accepted"); }
            catch (Exception e) when (e is InvalidOperationException or InvalidDataException) {}
        }
        using var timeout = new CancellationTokenSource(TimeSpan.FromSeconds(60));
        await release.Android.Verify(new MemoryStream(bytes),timeout.Token);
        bytes[1] = 99;
        try { await release.Android.Verify(new MemoryStream(bytes),timeout.Token); throw new InvalidProgramException("Wrong digest accepted"); }
        catch (InvalidDataException) {}
        Console.WriteLine("OK release checks");
        if (!online) return;
        var latest = await DeckRelease.Latest(timeout.Token);
        var path = Path.Combine(Path.GetTempPath(),Guid.NewGuid().ToString("N")+".apk");
        using (await DeckRelease.Download(latest.Android,path,timeout.Token))
            Console.WriteLine($"OK {latest.Version} Android SHA-256");
        File.Delete(path);
    }
}
