using System.Diagnostics;

internal static class UsbTunnel
{
    // ADB diagnostics can include serial numbers and local paths. Show only known guidance.
    internal static string Guidance(string error)
    {
        if (error.Contains("unauthorized", StringComparison.OrdinalIgnoreCase))
            return "Desbloqueá el teléfono y aceptá la depuración USB solo si reconocés esta PC.";
        if (error.Contains("offline", StringComparison.OrdinalIgnoreCase))
            return "El teléfono está sin conexión. Desbloquealo y volvé a conectar el cable de datos.";
        if (error.Contains("more than one", StringComparison.OrdinalIgnoreCase))
            return "Hay varios dispositivos. Dejá conectado por USB solo el teléfono que querés usar.";
        if (error.Contains("no device", StringComparison.OrdinalIgnoreCase)
            || error.Contains("device not found", StringComparison.OrdinalIgnoreCase))
            return "ADB no detecta el teléfono. Revisá el cable de datos y la depuración USB.";
        if (error.Contains("cannot connect to daemon", StringComparison.OrdinalIgnoreCase)
            || error.Contains("failed to start daemon", StringComparison.OrdinalIgnoreCase)
            || error.Contains("server version", StringComparison.OrdinalIgnoreCase))
            return "ADB no responde. Revisá si otra aplicación usa una versión distinta de Platform Tools.";
        return "No se pudo completar la conexión USB. Revisá el teléfono y volvé a intentar.";
    }

    // -d selects a single physical USB transport. Pin subsequent operations to its
    // transport ID so a different phone attached during a reconnect cannot inherit it.
    internal static async Task<string> EnsureAsync(string? expectedSerial,
        Func<string[], CancellationToken, Task<string>> run, CancellationToken token)
    {
        var serial = (await run(["-d", "get-serialno"], token)).Trim();
        if (serial.Length == 0 || serial == "unknown" || serial.Any(char.IsWhiteSpace)
            || (expectedSerial != null && serial != expectedSerial))
            throw new IOException("Conectá el teléfono USB autorizado en esta sesión.");

        var list = await run(["devices", "-l"], token);
        var rows = list.Split('\n').Select(row => row.Split((char[]?)null, StringSplitOptions.RemoveEmptyEntries))
            .Where(fields => fields.Length >= 2 && fields[0] == serial).ToArray();
        if (rows.Length == 1 && rows[0][1] is "unauthorized" or "offline")
            throw new IOException(Guidance(rows[0][1]));
        const string prefix = "transport_id:";
        var id = rows.Length == 1 && rows[0][1] == "device"
            ? rows[0].FirstOrDefault(field => field.StartsWith(prefix, StringComparison.Ordinal))?[prefix.Length..]
            : null;
        if (string.IsNullOrEmpty(id) || !id.All(char.IsAsciiDigit))
            throw new IOException("Revisá la autorización USB del teléfono y la versión de ADB.");

        var mappings = await run(["-t", id, "reverse", "--list"], token);
        foreach (var row in mappings.Split('\n')) {
            var parts = row.Split((char[]?)null, StringSplitOptions.RemoveEmptyEntries);
            if (parts.Length < 2 || parts[^2] != "tcp:8294") continue;
            if (parts[^1] == "tcp:8294") return serial;
            throw new IOException("El puerto USB 8294 está en uso. Se conservó la conexión existente.");
        }
        if ((await run(["-t", id, "get-serialno"], token)).Trim() != serial)
            throw new IOException("Cambió el dispositivo USB. Volvé a intentar.");
        token.ThrowIfCancellationRequested();
        await run(["-t", id, "reverse", "--no-rebind", "tcp:8294", "tcp:8294"], token);
        return serial;
    }

    internal static async Task<string> RunAdb(string[] args, CancellationToken token)
    {
        token.ThrowIfCancellationRequested();
        var sdk = Environment.GetEnvironmentVariable("ANDROID_HOME");
        if (string.IsNullOrWhiteSpace(sdk))
            sdk = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "Android", "Sdk");
        if (!Path.IsPathFullyQualified(sdk) || !File.Exists(Path.Combine(sdk,"platform-tools","adb.exe")))
            throw new IOException("Instalá Android Platform Tools o definí ANDROID_HOME con la ubicación del SDK.");
        var start = new ProcessStartInfo(Path.Combine(sdk, "platform-tools", "adb.exe")) {
            UseShellExecute = false, CreateNoWindow = true,
            RedirectStandardOutput = true, RedirectStandardError = true
        };
        foreach (var arg in args) start.ArgumentList.Add(arg);
        start.Environment.Remove("ADB_SERVER_SOCKET");
        start.Environment.Remove("ANDROID_ADB_SERVER_ADDRESS");
        using var child = Process.Start(start) ?? throw new IOException("No se pudo iniciar ADB.");
        var output = child.StandardOutput.ReadToEndAsync(token);
        var error = child.StandardError.ReadToEndAsync(token);
        try {
            await Task.WhenAll(child.WaitForExitAsync(token), output, error);
        } catch (OperationCanceledException) {
            if (!child.HasExited) child.Kill();
            throw;
        }
        if (child.ExitCode != 0)
            throw new IOException(Guidance(await error));
        return await output;
    }
}
