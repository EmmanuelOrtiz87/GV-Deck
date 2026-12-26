using System.Runtime.InteropServices;
using MacroDeckHost.Api.Controllers;
using System.Net;
using System.Security.Cryptography;
using System.Security.Cryptography.X509Certificates;


static Replica ReadVisuals() => Replica.Load(
    Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), "GVDeck", "data"),
    Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "GVDeck", "Studio"));
if (args is ["--check-replica"])
{
    var snapshot = ReadVisuals();
    snapshot.Verify();
    Console.WriteLine("Réplicas · 25 posiciones, 22 iconos y 3 controles verificados sin abrir puertos.");
    return;
}
if (args.Length < 2) throw new ArgumentException("Faltan las IP de la PC y del teléfono");
var ip = IPAddress.Parse(args[0]); var phone = IPAddress.Parse(args[1]);
bool Private(IPAddress host)
{
    var bytes = host.GetAddressBytes();
    return bytes.Length == 4 && (bytes[0] == 10 || bytes[0] == 192 && bytes[1] == 168 || bytes[0] == 172 && bytes[1] >= 16 && bytes[1] <= 31);
}
if (!Private(ip) || !Private(phone) || ip.Equals(phone) || File.Exists("session.txt") || !File.Exists("lab-only.flag"))
    throw new InvalidOperationException("Se requiere una carpeta de laboratorio nueva y dos direcciones privadas distintas.");
using var key = RSA.Create(2048);
var csr = new CertificateRequest("CN=GV Lab Vivo", key, HashAlgorithmName.SHA256, RSASignaturePadding.Pkcs1);
var san = new SubjectAlternativeNameBuilder(); san.AddIpAddress(ip); san.AddIpAddress(IPAddress.Loopback); csr.CertificateExtensions.Add(san.Build());
using var tmp = csr.CreateSelfSigned(DateTimeOffset.UtcNow.AddHours(-1), DateTimeOffset.UtcNow.AddHours(2));
using var crt = X509CertificateLoader.LoadPkcs12(tmp.Export(X509ContentType.Pfx), (string?)null, X509KeyStorageFlags.UserKeySet); var token = Convert.ToHexString(RandomNumberGenerator.GetBytes(24));
var b = WebApplication.CreateBuilder(); b.Logging.ClearProviders(); b.Logging.AddSimpleConsole(); b.Logging.SetMinimumLevel(LogLevel.Warning);
b.WebHost.ConfigureKestrel(k => { k.AddServerHeader = false; k.Listen(ip, 0, o => o.UseHttps(crt)); });
var app = b.Build();
if (args.Length > 2 && (args.Length != 3 || args[2] is not ("--replica" or "--rc" or "--rc2"))) throw new ArgumentException("Modo desconocido");
bool rc2 = args is [_, _, "--rc2"];
#if WINDOWS
var windows = new WindowsPlayer();
#else
if (rc2) throw new InvalidOperationException("Preparar con --rc2");
#endif
using var player = args is [_, _, "--rc"] ? new CandidatePlayer() : null;
var replica = args.Length == 3 ? ReadVisuals() : null;
replica?.Verify();
var initial = replica?.Start ?? Guid.NewGuid().ToString();
var client = Guid.NewGuid().ToString();
string[] names = ["Probar", "Disco", "Entrada", "Salida", "GPU", "RAM"];
var entries = replica?.Entries ?? names.Select((name, i) =>
    new Tile($"b/{initial}/{Guid.NewGuid()}", "Lab 2.7 · " + name, i % 3, i / 3, 3, 2,
        new { Title = name, ActionTitle = name })).ToArray();
int presses = 0, seq = 0, subscriptions = 0, samples = 0, peak = 0;
int Match(string? folder, string? widget, string? digest) =>
    Array.FindIndex(entries, e => e.key == "b/" + folder + "/" + widget && e.digest == digest);
long cut = 0;
object gate = new();
void Log(string text) { lock (gate) File.AppendAllText("trace.txt", DateTime.UtcNow.ToString("T") + " " + text + "\n"); }
bool Interrupted()
{
    lock (gate)
    {
        if (cut == 0 && File.Exists("interrupt")) { cut = Environment.TickCount64 + 7500; Log("cut"); }
        if (cut > 0 && cut <= Environment.TickCount64) { cut = -1; Log("restored"); }
        return cut > 0;
    }
}
app.Run(async ctx =>
{
    var path = ctx.Request.Path.Value;
    var ct = ctx.RequestAborted;
    if (!phone.Equals(ctx.Connection.RemoteIpAddress) || ctx.Request.Method != "POST" || ctx.Request.Headers.Authorization.ToString() != "Bearer " + token || ctx.Request.ContentLength is null or > 8192 ||
    path is not ("/api/gv-board" or "/api/gv-live" or "/api/gv-media" or "/api/actions/widget" or "/api/gv-studio" or "/lab/check"))
    {
        ctx.Response.StatusCode = 404; return;
    }
    if (Interrupted()) { ctx.Abort(); return; }
    ctx.Response.Headers.CacheControl = "no-store";
    try
    {
        using var doc = await System.Text.Json.JsonDocument.ParseAsync(ctx.Request.Body, cancellationToken: ct);
        var j = doc.RootElement; if (j.ValueKind != System.Text.Json.JsonValueKind.Object) { ctx.Response.StatusCode = 400; return; }
        string? Field(string key) => j.TryGetProperty(key, out var v) && v.ValueKind == System.Text.Json.JsonValueKind.String ? v.GetString() : null;
        if (path == "/api/gv-studio")
        {
            if (replica == null || Field("since") is not string since || j.EnumerateObject().Count() != 1)
            {
                ctx.Response.StatusCode = 403;
                return;
            }
            if (since == "")
            {
                await ctx.Response.WriteAsJsonAsync(new { revision = client, styles = replica.Styles }, ct);
                Log("style delivered");
            }
            else await ctx.Response.WriteAsJsonAsync(new { revision = client }, ct);
            return;
        }
        if (path == "/api/gv-board")
        {
            if (j.TryGetProperty("previewClose", out var preview) && preview.ValueKind == System.Text.Json.JsonValueKind.True)
            {
                await ctx.Response.WriteAsJsonAsync(new { token = client, title = "Simulación · No se cerrará ninguna ventana" }, ct);
                return;
            }
            var folder = Field("folder") ?? initial;
            var count = entries.Count(e => e.key.Split('/')[1] == folder);
            if (count == 0) { ctx.Response.StatusCode = 404; return; }
            var frame = System.Text.Json.JsonSerializer.Serialize(new { folder, client, entries, art = replica?.Art });
            var id = Interlocked.Increment(ref subscriptions); Log($"board {id} count={presses}");
            ctx.Response.ContentType = "application/x-ndjson";
            await ctx.Response.WriteAsync(frame + "\n", ct);
            Log($"tiles={count} icons={replica?.Art.Count ?? 0}");
            while (!ct.IsCancellationRequested && !app.Lifetime.ApplicationStopping.IsCancellationRequested)
            {
                if (Interrupted()) { ctx.Abort(); return; }
                await ctx.Response.WriteAsync("\n", ct);
                await ctx.Response.Body.FlushAsync(ct);
                await Task.Delay(1500, ct);
            }
            return;
        }
        if (path == "/lab/check")
        {
            if (!rc2 || Field("clientId") != client || !j.TryGetProperty("buttons", out var rows)
                || rows.ValueKind != System.Text.Json.JsonValueKind.Array || rows.GetArrayLength()!=25)
            { ctx.Response.StatusCode=400; return; }
            var seen = new HashSet<int>();
            foreach (var row in rows.EnumerateArray())
            {
                if (row.ValueKind != System.Text.Json.JsonValueKind.String) continue;
                if (row.GetString()!.Split('/') is ["b", var group, var id, var digest])
                {
                    var index = Match(group, id, digest);
                    if (index >= 0) seen.Add(index);
                }
            }
            Log($"validated={seen.Count}/25");
            await ctx.Response.WriteAsJsonAsync(new { verified = seen.Count }, ct); return;
        }
        if (path == "/api/actions/widget")
        {
            var folder = Field("folderId");
            int index = Match(folder, Field("widgetId"), Field("widgetDigest"));
            bool success = index >= 0 && Field("clientId") == client && Field("triggerType") == "onShortPress";
            if (success) Log($"tap {index} count={Interlocked.Increment(ref presses)}");
            await ctx.Response.WriteAsJsonAsync(new { success }, ct); return;
        }
        if (path == "/api/gv-live")
        {
            var t = GvTelemetry.Read(); var hw = GvHardware.Read(); var usage = Usage.Read();
            int n = Interlocked.Increment(ref seq);
            if (n <= 2 || n % 10 == 0) Log($"live {n} disk={t.Disk} rx={t.RxMbps} tx={t.TxMbps} gpu={hw.Gpu} ram={usage.ram} cpu={usage.cpu}");
            await ctx.Response.WriteAsJsonAsync(new { t.Disk, t.RxMbps, t.TxMbps, hw.Gpu, hw.GpuC, hw.OtherDisk, usage.cpu, usage.ram, app = "Lab · Toques " + presses }, ct); return;
        }
        if (Field("id") != "media") { ctx.Response.StatusCode = 400; return; }
        if (Field("action") == "mixer") { Log("mixer"); await ctx.Response.WriteAsJsonAsync(new { sessions = Array.Empty<string>() }, ct); return; }
        if (Field("action") == "spectrum")
        {
            var bands = await GvPanels.Spectrum(ct); int n = Interlocked.Increment(ref samples);
            if (n == 1 || n % 15 == 0) Log($"spectrum {n} size={bands?.Length}");
            if (bands != null && bands.Max() > peak) { peak = bands.Max(); Log($"peak={peak} band={Array.IndexOf(bands, peak)}"); }
            await ctx.Response.WriteAsJsonAsync(new { bands }, ct); return;
        }
        if ((player != null || rc2) && Field("action") is { Length: > 0 and <= 160 } action)
        {
            if (action.Split(':') is ["weather", var city] && GvPanels.ValidCity(city))
            {
                var forecast = await GvPanels.Conditions(city, ct);
                if (forecast == null && rc2 && !ct.IsCancellationRequested)
                {
                    await Task.Delay(250, ct);
                    forecast = await GvPanels.Conditions(city, ct);
                }
                Log($"weather available={forecast != null}");
                await ctx.Response.WriteAsJsonAsync(new { forecast }, ct); return;
            }
#if WINDOWS
            if (rc2) { await ctx.Response.WriteAsJsonAsync(await windows.Request(action, Log, ct), ct); return; }
#endif
            await ctx.Response.WriteAsJsonAsync(player!.Request(action, Log), ct); return;
        }
        await ctx.Response.WriteAsJsonAsync(new { success = false }, ct);
    }
    catch (OperationCanceledException) when (ct.IsCancellationRequested) { /* The phone closed the request. */ }
    catch (System.Text.Json.JsonException) { ctx.Response.StatusCode = 400; }
});
await app.StartAsync();
File.WriteAllLines("session.txt", new[] { app.Urls.Single(), token, Convert.ToBase64String(SHA256.HashData(crt.RawData)) });
File.WriteAllLines("buttons.txt", entries.Select(e => e.key));
if (rc2) File.WriteAllText("rc2.flag","rc2");
File.WriteAllBytes("live.cer", crt.RawData); Log("ready");
for (int i = 0; i < 1800 && !File.Exists("finish"); i++) await Task.Delay(1000);
await app.StopAsync(TimeSpan.FromSeconds(5)); Log($"closed taps={presses} live={seq} spectrum={samples}");
static class Usage
{
    [System.Runtime.InteropServices.DllImport("kernel32.dll")] static extern bool GetSystemTimes(out long idle, out long kernel, out long user);
    [System.Runtime.InteropServices.DllImport("kernel32.dll")] static extern bool GlobalMemoryStatusEx([In, Out] byte[] status);
    static long total, idle;
    static readonly object sync = new();
    public static (int? cpu, int? ram) Read()
    {
        lock (sync)
        {
            int? cpu = null; var buf = new byte[64]; buf[0] = 64;
            int? ram = GlobalMemoryStatusEx(buf) ? BitConverter.ToInt32(buf, 4) : null;
            if (GetSystemTimes(out long i, out long k, out long u))
            {
                long delta = k + u - total;
                if (total != 0 && delta > 0) cpu = (int)Math.Clamp(100 - 100 * (i - idle) / delta, 0, 100);
                total = k + u; idle = i;
            }
            return (cpu, ram);
        }
    }
}
