// Run with dotnet run --project personal/desktop/tests. All ADB calls are simulated.
// For an offline round trip, use --test-qr <fresh PNG path>. Compile QrDataTest, Endpoint and
// QrData with ZXing on the JVM classpath. Pass the PNG path to app.gentlevanguard.deck.QrDataTest.
if (args is ["--test-qr", var output]) {
    using var file = new FileStream(output, FileMode.CreateNew);
    file.Write(PairQr.Render("192.168.0.2", "001234", DateTimeOffset.FromUnixTimeSeconds(1900000000)));
    return;
}
await ReleaseChecks.Run(args.Contains("--check-release"));
const string devices = "List of devices attached\nabc device model:android transport_id:42\n";
await Check("manual", expected: null, add: true);
await Check("reconnect", add: true);
await Check("existing", mappings: "UsbFfs tcp:8294 tcp:8294\r\n");
await Check("other mappings", mappings: "UsbFfs tcp:8181 tcp:8181", add: true);
await Check("occupied", mappings: "UsbFfs tcp:8294 tcp:8181", reject: true);
await Check("other device", expected: "xyz", reject: true);
await Check("transport replaced", verified: "xyz", reject: true);
await Check("ambiguous", listing: devices + "abc device transport_id:91", reject: true);
await Check("unauthorized", listing: "abc unauthorized transport_id:42", reject: true);
await Check("cancel", cancel: true, reject: true);

static async Task Check(string name, string? expected = "abc", string listing = devices,
    string verified = "abc", string mappings = "", bool add = false, bool reject = false, bool cancel = false)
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
    } catch (IOException) when (reject && !cancel) {
        // Expected refusal.
    } catch (OperationCanceledException) when (cancel) {
        // Expected cancellation.
    }
    if (writes != (add ? 1 : 0)) throw new InvalidOperationException(name);
    Console.WriteLine($"OK {name}");
}
