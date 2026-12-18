using System.Diagnostics;
using System.Net.Http.Json;
using System.Security.Cryptography;
using System.Text;
using System.Text.Json;
using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;

internal sealed class Desktop : Form
{
    readonly WebView2 editor = new() { Dock = DockStyle.Fill };
    readonly ToolStrip toolbar = new() { GripStyle = ToolStripGripStyle.Hidden };
    readonly ToolStripButton pair = new("Vincular teléfono") { Enabled = false };
    readonly ToolStripLabel status = new("Iniciando el servidor local…");
    readonly HttpClient api = new(new HttpClientHandler { UseProxy = false, AllowAutoRedirect = false })
        { Timeout = TimeSpan.FromSeconds(3) };
    readonly byte[] secret = RandomNumberGenerator.GetBytes(32);
    Process? host;
    bool closing;
    string Mac(string text) => Convert.ToHexStringLower(HMACSHA256.HashData(secret, Encoding.UTF8.GetBytes(text)));
    static string Nonce() => Convert.ToHexStringLower(RandomNumberGenerator.GetBytes(16));

    [STAThread]
    static void Main()
    {
        using var mutex = new Mutex(true, @"Local\GVDeckDesktop", out var first);
        if (!first) { MessageBox.Show("GV Deck ya está abierto."); return; }
        ApplicationConfiguration.Initialize();
        Application.Run(new Desktop());
    }

    Desktop()
    {
        Text = "GV Deck";
        Size = new Size(1320, 860);
        MinimumSize = new Size(800,540);
        StartPosition = FormStartPosition.CenterScreen;
        var usb = new ToolStripButton("Conectar USB");
        usb.Click += async (_,_) => {
            usb.Enabled = false;
            try { await ConnectUsb(); }
            catch (Exception error) { MessageBox.Show(this,error.Message,"GV Deck · USB"); }
            finally { usb.Enabled = true; }
        };
        toolbar.Items.AddRange(new ToolStripItem[] { usb, pair, new ToolStripSeparator(), status });
        Controls.Add(editor);
        Controls.Add(toolbar);
        pair.Click += async (_,_) => {
            try {
                var response = await api.GetFromJsonAsync<JsonElement>("api/auth/pairing-code");
                MessageBox.Show(this, response.GetProperty("code").GetString(), "GV Deck · Código temporal");
            } catch (Exception e) { status.Text = e.Message; }
        };
        Shown += async (_,_) => {
            try { await StartEditor(); }
            catch (Exception e) {
                status.Text = "Error al iniciar · " + e.Message;
                if (api.BaseAddress == null && host is { HasExited:false }) host.Kill();
            }
        };
        FormClosing += async (_,e) => {
            if (closing || host is not { HasExited:false }) return;
            if (api.BaseAddress == null) { e.Cancel = true; status.Text = "Esperá a que termine el inicio."; return; }
            e.Cancel = true;
            closing = true;
            try {
                using var result = await api.PostAsync("api/host/shutdown",null);
                result.EnsureSuccessStatusCode();
            } catch (Exception error) {
                MessageBox.Show(this,"Revisá el proceso GVDeckHost. " + error.Message);
            }
            Close();
        };
    }

    async Task ConnectUsb()
    {
        var sdk = Environment.GetEnvironmentVariable("ANDROID_HOME");
        if (string.IsNullOrWhiteSpace(sdk) || !Path.IsPathFullyQualified(sdk))
            throw new IOException("Definí ANDROID_HOME con la ubicación del SDK.");
        var adb = Path.Combine(sdk,"platform-tools","adb.exe");
        async Task<string> RunAdb(string arguments)
        {
            var start = new ProcessStartInfo(adb, arguments) {
                UseShellExecute = false, CreateNoWindow = true,
                RedirectStandardOutput = true, RedirectStandardError = true
            };
            using var child = Process.Start(start) ?? throw new IOException("No se pudo iniciar ADB.");
            var output = child.StandardOutput.ReadToEndAsync();
            var error = child.StandardError.ReadToEndAsync();
            using var limit = new CancellationTokenSource(TimeSpan.FromSeconds(12));
            try { await child.WaitForExitAsync(limit.Token); }
            catch (OperationCanceledException) { child.Kill(); throw new IOException("ADB no respondió."); }
            if (child.ExitCode != 0) throw new IOException((await error).Trim());
            return await output;
        }
        var mappings = await RunAdb("-d reverse --list");
        if (!mappings.Split('\n').Any(row => row.TrimEnd().EndsWith(" tcp:8293 tcp:8293", StringComparison.Ordinal)))
            await RunAdb("-d reverse --no-rebind tcp:8293 tcp:8293");
        status.Text = "USB conectado · Abrí el panel en el teléfono";
    }

    async Task StartEditor()
    {
        var dir = Path.Combine(AppContext.BaseDirectory,"host");
        var start = new ProcessStartInfo(Path.Combine(dir,"GVDeckHost.exe")) {
            WorkingDirectory = dir, UseShellExecute = false, CreateNoWindow = true
        };
        start.Environment["MACRODECK_LOOPBACK_SECRET"] = Convert.ToHexStringLower(secret);
        start.Environment.Remove("GVDECK_WIFI_IP");
        start.Environment.Remove("GVDECK_PHONE_IP");
        var wifi = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"GVDeck","wifi.json");
        string? wifiAddress = null;
        if (File.Exists(wifi)) {
            var settings = JsonSerializer.Deserialize<JsonElement>(await File.ReadAllTextAsync(wifi));
            wifiAddress = settings.GetProperty("pc").GetString();
            start.Environment["GVDECK_WIFI_IP"] = wifiAddress;
            start.Environment["GVDECK_PHONE_IP"] = settings.GetProperty("phone").GetString();
        }
        host = Process.Start(start) ?? throw new IOException("No se pudo iniciar GVDeckHost.");
        var file = Path.Combine(Path.GetTempPath(),"gv-deck-host.port");
        using var probe = new HttpClient(new HttpClientHandler { UseProxy = false, AllowAutoRedirect = false })
            { Timeout = TimeSpan.FromSeconds(2) };
        Uri? origin = null;
        for (int i=0; i<120 && !closing; i++) {
            await Task.Delay(250);
            if (host.HasExited) throw new IOException("GVDeckHost terminó. Revisá los registros de GVDeck.");
            try {
                if (!File.Exists(file) || !ushort.TryParse(await File.ReadAllTextAsync(file),out var port)) continue;
                var candidate = new Uri($"http://127.0.0.1:{port}/");
                var nonce = Nonce();
                using var check = await probe.PostAsJsonAsync(new Uri(candidate,"api/auth/loopback-proof"),new {nonce});
                if (!check.IsSuccessStatusCode) continue;
                var reply = await check.Content.ReadFromJsonAsync<JsonElement>();
                if (reply.GetProperty("proof").GetString() != Mac("macro-deck-loopback-proof:"+nonce)) continue;
                origin = candidate;
                break;
            } catch (Exception e) when (e is IOException or HttpRequestException or TaskCanceledException) {
                status.Text = "Esperando al servidor local…";
            }
        }
        if (origin == null) throw new IOException("No se pudo verificar la identidad del servidor.");
        api.BaseAddress = origin;
        api.DefaultRequestHeaders.Add("X-MacroDeck-Loopback-Secret", Convert.ToHexStringLower(secret));
        var profile = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"GVDeck","Editor");
        await editor.EnsureCoreWebView2Async(await CoreWebView2Environment.CreateAsync(null,profile));
        editor.CoreWebView2.NavigationStarting += (_,e) => {
            if (!origin.IsBaseOf(new Uri(e.Uri))) e.Cancel = true;
        };
        editor.CoreWebView2.NewWindowRequested += (_,e) => e.Handled = true;
        var ticket = $"{DateTimeOffset.UtcNow.ToUnixTimeSeconds()+60}.{Nonce()}";
        var signature = Mac("macro-deck-loopback-code:"+ticket);
        editor.Source = new Uri(origin,$"api/auth/loopback-session?code={ticket}.{signature}");
        pair.Enabled = true;
        var listening = System.Net.NetworkInformation.IPGlobalProperties.GetIPGlobalProperties().GetActiveTcpListeners();
        status.Text = listening.Any(p => p.Port == 8294 && p.Address.ToString() == wifiAddress)
            ? $"Wi-Fi · https://{wifiAddress}:8294      USB · 127.0.0.1:8293"
            : "GV Deck · USB 127.0.0.1:8293";
    }
}
