using System.Diagnostics;
using System.Net.Http.Json;
using System.Security.Cryptography;
using System.Text;
using System.Text.Json;
using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;

internal sealed partial class Desktop : Form
{
    readonly WebView2 editor = new() { Dock = DockStyle.Fill };
    readonly HttpClient api = new(new HttpClientHandler { UseProxy = false, AllowAutoRedirect = false })
        { Timeout = TimeSpan.FromSeconds(3) };
    readonly byte[] secret = RandomNumberGenerator.GetBytes(32);
    Process? host;
    bool closing, exitRequested;
    void ExitDeck()
    {
        if (closing) return;
        exitRequested = true;
        Close();
    }

    void RestoreEditor()
    {
        if (closing) return;
        Show();
        if (WindowState == FormWindowState.Minimized) WindowState = FormWindowState.Normal;
        var target = OwnedForms.FirstOrDefault(f => f.Visible) ?? this;
        target.BringToFront();
        target.Activate();
    }
    string Mac(string text) => Convert.ToHexStringLower(HMACSHA256.HashData(secret, Encoding.UTF8.GetBytes(text)));
    static string Nonce() => Convert.ToHexStringLower(RandomNumberGenerator.GetBytes(16));

    [STAThread]
    static void Main()
    {
        using var mutex = new Mutex(true, @"Local\GVDeckDesktop", out var first);
        using var activate = new EventWaitHandle(false, EventResetMode.AutoReset, @"Local\GVDeckShow");
        if (!first) { activate.Set(); return; }
        ApplicationConfiguration.Initialize();
        Application.Run(new Desktop(activate));
    }

    Desktop(EventWaitHandle activate)
    {
        Text = "GV Deck";
        Size = new Size(1320, 860);
        MinimumSize = new Size(960,540);
        StartPosition = FormStartPosition.CenterScreen;
        BuildToolbar(activate);
        var menu = new ContextMenuStrip();
        menu.Items.Add("Abrir GV Deck", null, (_,_) => RestoreEditor());
        menu.Items.Add("Salir de GV Deck", null, (_,_) => ExitDeck());
        var tray = new NotifyIcon { Icon = Icon, Text = "GV Deck", ContextMenuStrip = menu, Visible = true };
        tray.DoubleClick += (_,_) => RestoreEditor();
        FormClosed += (_,_) => { tray.Dispose(); menu.Dispose(); };
        Shown += async (_,_) => {
            try { await StartEditor(); if (!closing && !IsDisposed) CheckUpdatesOnStartup(); }
            catch (Exception e) {
                if (closing || IsDisposed) return;
                presence.ForeColor = Alert;
                presence.Text = "No se pudo iniciar GV Deck";
                status.Text = e.Message;
                tips.SetToolTip(status, e.Message);
                if (api.BaseAddress == null && host is { HasExited:false }) host.Kill();
            }
        };
        FormClosing += async (_,e) => {
            if (!closing && !exitRequested && e.CloseReason == CloseReason.UserClosing && host is { HasExited:false }) {
                e.Cancel = true;
                Hide();
                tray.ShowBalloonTip(3000, "GV Deck sigue activo", "Doble clic para volver. Para desconectar, elegí Salir de GV Deck.", ToolTipIcon.Info);
                return;
            }
            if (closing || host is not { HasExited:false }) return;
            if (api.BaseAddress == null) { exitRequested = false; RestoreEditor(); e.Cancel = true; status.Text = "Esperá a que termine el inicio."; return; }
            e.Cancel = true;
            closing = true;
            PauseUsb();
            diagnostics.Stop();
            try {
                using var result = await api.PostAsync("api/host/shutdown",null);
                result.EnsureSuccessStatusCode();
            } catch (Exception error) {
                MessageBox.Show(this,"Revisá el proceso GVDeckHost. " + error.Message);
            }
            Close();
        };
    }

    async Task StartEditor()
    {
        var dir = Path.Combine(AppContext.BaseDirectory,"host");
        var start = new ProcessStartInfo(Path.Combine(dir,"GVDeckHost.exe")) {
            WorkingDirectory = dir, UseShellExecute = false, CreateNoWindow = true
        };
        start.Environment["MACRODECK_LOOPBACK_SECRET"] = Convert.ToHexStringLower(secret);
        start.Environment.Remove("GVDECK_HOST_PORT");
        start.Environment["MACRO_DECK_PORT"] = "8293";
        start.Environment["MACRO_DECK_HTTPS_PORT"] = "8294";
        start.Environment.Remove("GVDECK_WIFI_IP");
        start.Environment.Remove("GVDECK_PHONE_IP");
        var wifi = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"GVDeck","wifi.json");
        wifiAddress = null;
        if (File.Exists(wifi)) {
            var settings = JsonSerializer.Deserialize<JsonElement>(await File.ReadAllTextAsync(wifi));
            wifiAddress = settings.GetProperty("pc").GetString();
            start.Environment["GVDECK_WIFI_IP"] = wifiAddress;
            start.Environment["GVDECK_PHONE_IP"] = settings.GetProperty("phone").GetString();
        }
        if (closing || IsDisposed) return;
        host = Process.Start(start) ?? throw new IOException("No se pudo iniciar GVDeckHost.");
        var file = Path.Combine(Path.GetTempPath(),"gv-deck-host.port");
        using var probe = new HttpClient(new HttpClientHandler { UseProxy = false, AllowAutoRedirect = false })
            { Timeout = TimeSpan.FromSeconds(2) };
        Uri? origin = null;
        var elapsed = Stopwatch.StartNew();
        bool rejected = false;
        while (elapsed.Elapsed < TimeSpan.FromMinutes(2) && !closing) {
            status.Text = $"Esperando al servidor local · {(int)elapsed.Elapsed.TotalSeconds} s";
            await Task.Delay(250);
            if (host.HasExited) throw new IOException("GVDeckHost terminó. Revisá los registros de GVDeck.");
            try {
                if (!File.Exists(file) || !ushort.TryParse(await File.ReadAllTextAsync(file),out var port)) continue;
                var candidate = new Uri($"http://127.0.0.1:{port}/");
                var nonce = Nonce();
                using var check = await probe.PostAsJsonAsync(new Uri(candidate,"api/auth/loopback-proof"),new {nonce});
                if (!check.IsSuccessStatusCode) continue;
                var reply = await check.Content.ReadFromJsonAsync<JsonElement>();
                if (reply.GetProperty("proof").GetString() != Mac("macro-deck-loopback-proof:"+nonce)) { rejected = true; continue; }
                origin = candidate;
                break;
            } catch (Exception e) when (e is IOException or HttpRequestException or TaskCanceledException) {
                status.Text = "Esperando al servidor local…";
            }
        }
        if (origin == null) throw new IOException(rejected ? "La identidad del servidor no coincide." : "El servidor local tardó más de dos minutos. Revisá los registros de GV Deck.");
        api.BaseAddress = origin;
        api.DefaultRequestHeaders.Add("X-MacroDeck-Loopback-Secret", Convert.ToHexStringLower(secret));
        var profile = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"GVDeck","Editor");
        await editor.EnsureCoreWebView2Async(await CoreWebView2Environment.CreateAsync(null,profile));
        if (closing || IsDisposed) return;
        editor.CoreWebView2.NavigationStarting += (_,e) => {
            if (!origin.IsBaseOf(new Uri(e.Uri))) e.Cancel = true;
        };
        editor.CoreWebView2.NewWindowRequested += (_,e) => {
            e.Handled = true;
            if (editor.Source is not { } page || !origin.IsBaseOf(page) ||
                !page.AbsolutePath.StartsWith("/admin/", StringComparison.Ordinal)) return;
            if (!Uri.TryCreate(e.Uri, UriKind.Absolute, out var link) || link.Scheme != Uri.UriSchemeHttps ||
                !link.IsDefaultPort || link.UserInfo.Length != 0 || link.HostNameType != UriHostNameType.Dns) {
                status.Text = "El enlace requiere una dirección HTTPS válida.";
                return;
            }
            bool store = link.IdnHost is "auth.macro-deck.app" or "store.macro-deck.app" or "creators.macro-deck.app"
                || (link.IdnHost == "macro-deck.app" && link.AbsolutePath is "/imprint" or "/privacy/platform");
            if (!store && (!e.IsUserInitiated || MessageBox.Show(this,
                $"¿Abrir {link.IdnHost} en el navegador?", "Enlace externo", MessageBoxButtons.YesNo,
                MessageBoxIcon.Question, MessageBoxDefaultButton.Button2) != DialogResult.Yes)) return;
            try { using var browser = Process.Start(new ProcessStartInfo(link.AbsoluteUri) { UseShellExecute = true }); }
            catch (Exception ex) when (ex is System.ComponentModel.Win32Exception or InvalidOperationException) {
                MessageBox.Show(this,"No se pudo abrir el navegador. Revisá el navegador predeterminado de Windows.","GV Deck");
            }
        };
        // The editor owns theme selection. Only accept a theme change from its local document.
        editor.CoreWebView2.WebMessageReceived += (_, message) => {
            if (!Uri.TryCreate(message.Source, UriKind.Absolute, out var source) ||
                !origin.IsBaseOf(source) || !source.AbsolutePath.StartsWith("/admin/", StringComparison.Ordinal)) return;
            switch (message.WebMessageAsJson) {
                case "\"gv-light\"": ApplyTheme(true); break;
                case "\"gv-dark\"": ApplyTheme(false); break;
            }
        };
        await editor.CoreWebView2.AddScriptToExecuteOnDocumentCreatedAsync("""
            if (self === top && location.pathname.startsWith('/admin/')) {
              document.addEventListener('DOMContentLoaded', () => {
                const root = document.documentElement;
                const sync = () => window.chrome.webview.postMessage(root.classList.contains('light') ? 'gv-light' : 'gv-dark');
                new MutationObserver(sync).observe(root,{attributeFilter:['class']});
                sync();
              }, {once:true});
            }
            """);
        if (closing || IsDisposed) return;
        var ticket = $"{DateTimeOffset.UtcNow.ToUnixTimeSeconds()+60}.{Nonce()}";
        var signature = Mac("macro-deck-loopback-code:"+ticket);
        editor.Source = new Uri(origin,$"api/auth/loopback-session?code={ticket}.{signature}");
        await RefreshStatus();
        if (!closing && !IsDisposed) diagnostics.Start();
    }
}
