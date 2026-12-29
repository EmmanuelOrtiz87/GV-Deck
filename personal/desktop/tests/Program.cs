using MacroDeckHost.Api.Controllers;

// Run with dotnet run --project personal/desktop/tests. All ADB calls are simulated.
// For an offline round trip, use --test-qr <fresh PNG path>. Compile QrDataTest, Endpoint and
// QrData with ZXing on the JVM classpath. Pass the PNG path to app.gentlevanguard.deck.QrDataTest.
if (args is ["--test-qr", var output]) {
    using var file = new FileStream(output, FileMode.CreateNew);
    file.Write(PairQr.Render("192.168.0.2", "001234", DateTimeOffset.FromUnixTimeSeconds(1900000000)));
    return;
}
if (args is ["--inspect-firewall", var hostPath] && OperatingSystem.IsWindows()) {
    try {
        var policy = WifiFirewall.Current(hostPath);
        Console.WriteLine($"Windows profile {policy.Profile}, matching rule {policy.Exists()}");
    } catch (InvalidOperationException error) {
        Console.Error.WriteLine(error.Message);
        Environment.ExitCode = 1;
    }
    return;
}
FirewallChecks.Run();
await ReleaseChecks.Run(args.Contains("--check-release"));
var tone = Enumerable.Range(0, GvPanels.Size).Select(i => (float)Math.Sin(2*Math.PI*1000*i/48000)).ToArray();
var bands = GvPanels.Bands(tone, 48000);
if (Array.IndexOf(bands, bands.Max()) != 8 || bands.Max() < 90 ||
    GvPanels.Bands(new float[GvPanels.Size], 44100).Any(n => n != 0) ||
    !GvPanels.ValidCity("Córdoba") || GvPanels.ValidCity("a&b") || GvPanels.ValidCity("https://test"))
    throw new InvalidOperationException("Spectrum or city validation");
using var weatherFixture = System.Text.Json.JsonDocument.Parse("""{"temperature_2m":0,"wind_speed_10m":4,"weather_code":3}""");
if (GvPanels.Parse("Test",weatherFixture.RootElement).Degrees != 0) throw new InvalidOperationException("Weather parse");
if (args.Contains("--weather")) Console.WriteLine(await GvPanels.Conditions("Madrid", CancellationToken.None));
Console.WriteLine("OK 16 bands and weather");
if (args.Contains("--tone") && OperatingSystem.IsWindows()) {
    var source=new NAudio.Wave.SampleProviders.SignalGenerator(48000,2) {
        Frequency=1000, Gain=.002, Type=NAudio.Wave.SampleProviders.SignalGeneratorType.Sin
    };
    using var outputDevice=new NAudio.Wave.WasapiOut();
    outputDevice.Init(new NAudio.Wave.SampleProviders.SampleToWaveProvider(source));
    outputDevice.Play();
    try {
        await Task.Delay(180);
        var measured=await GvPanels.Spectrum(CancellationToken.None);
        Console.WriteLine($"WASAPI 1 kHz band: {measured?[8]} / 100");
        if(measured is null || measured[8]<2 || measured[8]<measured.Max()-2)
            throw new InvalidOperationException("Test signal not detected");
    } finally {outputDevice.Stop();}
}
if (args.Contains("--spectrum") && OperatingSystem.IsWindows()) {
    int count=0, signal=0;
    for (int n=0;n<5;n++) {
        var levels=await GvPanels.Spectrum(CancellationToken.None);
        if (levels is not {Length:16} || levels.Any(v=>v<0 || v>100))
            throw new InvalidOperationException("WASAPI unavailable or invalid result");
        count++;
        if (levels.Any(v=>v>0)) signal++;
    }
    Console.WriteLine($"OK WASAPI: {count} samples, {signal} with signal");
}
if (GvHardware.Peak([("pid_1_luid_a_eng_0_engtype_3D", 30), ("pid_2_luid_a_eng_0_engtype_3D", 25),
    ("pid_1_luid_b_eng_0_engtype_3D", 50), ("pid_1_luid_a_eng_1_engtype_Copy", 12)]) != 55
    || GvHardware.Peak([]) != null || GvHardware.Peak([("luid_b_eng_0_engtype_Copy", 0)]) != 0
    || GvHardware.Celsius(0) != null || GvHardware.Celsius(582) != 58 || GvHardware.Celsius(65535) != null)
    throw new InvalidOperationException("GPU counters");
if (args.Contains("--sensors") && OperatingSystem.IsWindows() && Environment.Is64BitProcess) {
    Console.WriteLine("OK warmup " + GvHardware.Collect(true));
    await Task.Delay(2100);
    Console.WriteLine("OK sensors " + GvHardware.Collect(false));
}
ConnectionChecks.Run();
var baseline = new Dictionary<string, GvTelemetry.Counter> { ["a"] = new(0, 100), ["b"] = new(100, 0) };
var next = new Dictionary<string, GvTelemetry.Counter> { ["a"] = new(1000000, 100), ["b"] = new(1000100, 250000) };
if (GvTelemetry.Calculate(50, baseline, next, 2000) != new GvTelemetry.Snapshot(50, 8, 1)
    || GvTelemetry.Calculate(null, baseline, baseline, 3000) != new GvTelemetry.Snapshot(null, 0, 0))
    throw new InvalidOperationException("Network rates");
foreach (var sample in new[] {
    GvTelemetry.Calculate(55, next, baseline, 2000), GvTelemetry.Calculate(55, null, next, 2000),
    GvTelemetry.Calculate(55, baseline, next, 12001), GvTelemetry.Calculate(55, baseline, null, 2000),
    GvTelemetry.Calculate(55, baseline, new() { ["b"] = new(110, 0) }, 1000) })
    if (sample != new GvTelemetry.Snapshot(55, null, null)) throw new InvalidOperationException("Stale telemetry");
if (OperatingSystem.IsWindows() && GvTelemetry.Read().Disk is not (>= 0 and <= 100))
    throw new InvalidOperationException("System volume");
Console.WriteLine("OK disk and network sampling");
if (OperatingSystem.IsWindows()) {
    var exe = Path.Combine(Environment.SystemDirectory, "notepad.exe");
    if (!ApplicationDrop.IsLocalExecutable(exe)) throw new InvalidOperationException("Valid executable rejected");
    foreach (var invalid in new[] { "", @"\\host\app.exe", @"C:\app.exe:stream.exe", "app.exe",
        exe + ".lnk", @"C:\folder\..\app.exe", exe + " --flag", "https://example.org/app.exe" })
        if (ApplicationDrop.IsLocalExecutable(invalid)) throw new InvalidOperationException("Unsafe executable");
    Console.WriteLine("OK local executable drop");
}
const string devices = "List of devices attached\nabc device model:android transport_id:42\n";
await Check("manual", expected: null, add: true);
await Check("reconnect", add: true);
await Check("existing", mappings: "UsbFfs tcp:8294 tcp:8294\r\n");
await Check("shared with Xerife", mappings: "UsbFfs tcp:8765 tcp:8765", add: true);
await Check("both tunnels", mappings: "UsbFfs tcp:8765 tcp:8765\nUsbFfs tcp:8294 tcp:8294");
await Check("occupied", mappings: "UsbFfs tcp:8294 tcp:8181", reject: true);
await Check("other device", expected: "xyz", reject: true);
await Check("transport replaced", verified: "xyz", reject: true);
await Check("ambiguous", listing: devices + "abc device transport_id:91", reject: true);
await Check("unauthorized", listing: "abc unauthorized transport_id:42", reject: true, hint: "aceptá");
await Check("offline", listing: "abc offline transport_id:42", reject: true, hint: "sin conexión");
await Check("cancel", cancel: true, reject: true);
foreach (var (error, hint) in new[] {
    ("error: no devices/emulators found", "cable"),
    ("adb: more than one device/emulator", "varios"),
    ("error: device UNAUTHORIZED", "aceptá"),
    ("error: device offline", "sin conexión"),
    ("cannot connect to daemon", "Platform Tools"),
    ("unknown failure", "volvé a intentar")
}) {
    var message = UsbTunnel.Guidance(error + " PRIVATE_SERIAL");
    if (!message.Contains(hint, StringComparison.Ordinal) || message.Contains("PRIVATE_SERIAL", StringComparison.Ordinal))
        throw new InvalidOperationException(error);
}
Console.WriteLine("OK USB guidance and redaction");

static async Task Check(string name, string? expected = "abc", string listing = devices,
    string verified = "abc", string mappings = "", bool add = false, bool reject = false, bool cancel = false,
    string? hint = null)
{
    using var stop = new CancellationTokenSource();
    var writes = 0;
    Task<string> Fake(string[] args, CancellationToken token)
    {
        token.ThrowIfCancellationRequested();
        switch (string.Join(' ', args))
        {
            case "-d get-serialno": return Task.FromResult("abc\r\n");
            case "devices -l": return Task.FromResult(listing);
            case "-t 42 reverse --list": return Task.FromResult(mappings);
            case "-t 42 get-serialno":
                if (cancel) stop.Cancel();
                return Task.FromResult(verified);
            case "-t 42 reverse --no-rebind tcp:8294 tcp:8294":
                writes++;
                return Task.FromResult("");
            default: throw new InvalidOperationException("Unexpected command");
        }
    }
    try {
        var serial = await UsbTunnel.EnsureAsync(expected, Fake, stop.Token);
        if (serial != "abc" || reject) throw new InvalidOperationException(name);
    } catch (IOException e) when (reject && !cancel && (hint == null || e.Message.Contains(hint, StringComparison.Ordinal))) {
        // Expected refusal.
    } catch (OperationCanceledException) when (cancel) {
        // Expected cancellation.
    }
    if (writes != (add ? 1 : 0)) throw new InvalidOperationException(name);
    Console.WriteLine($"OK {name}");
}
