using System.Diagnostics;
using System.Security.Cryptography;
using System.Text.Json;
using System.Text.RegularExpressions;

internal sealed record DeckRelease(Version Version, DeckRelease.Asset WindowsSetup, DeckRelease.Asset Android)
{
    internal sealed record Asset(string Name, long Id, long Size, string Digest)
    {
        internal async Task Verify(Stream data, CancellationToken token)
        {
            if (data.Length != Size || !Digest.Equals("sha256:" + Convert.ToHexStringLower(await SHA256.HashDataAsync(data, token)), StringComparison.Ordinal))
                throw new InvalidDataException("No coincide el SHA-256 del instalador.");
        }
    }

    internal static DeckRelease Parse(JsonElement release)
    {
        var tag = release.GetProperty("tag_name").GetString() ?? "";
        if (release.GetProperty("draft").GetBoolean() || release.GetProperty("prerelease").GetBoolean()
            || !Regex.IsMatch(tag, @"\Av[0-9]{1,5}\.[0-9]{1,5}\.[0-9]{1,5}\z")
            || !System.Version.TryParse(tag[1..], out var version) || tag != "v" + version)
            throw new InvalidDataException();
        Asset Read(string suffix)
        {
            var name = $"GV-Deck-{version}-{suffix}";
            var item = release.GetProperty("assets").EnumerateArray().Single(x => x.GetProperty("name").GetString() == name);
            if (item.GetProperty("state").GetString() != "uploaded") throw new InvalidDataException();
            var size = item.GetProperty("size").GetInt64();
            var id = item.GetProperty("id").GetInt64();
            var digest = item.GetProperty("digest").GetString() ?? "";
            if (size is <= 0 or > 512_000_000 || id <= 0 || !Regex.IsMatch(digest, @"\Asha256:[0-9a-f]{64}\z"))
                throw new InvalidDataException();
            return new(name,id,size,digest);
        }
        var windows = Read("Windows-x64.exe");
        var android = Read("Android.apk");
        if (windows.Id == android.Id || windows.Digest == android.Digest) throw new InvalidDataException();
        return new(version,windows,android);
    }

    // gh handles private authentication. Never pass a token to the phone or to a log.
    static async Task Fetch(Asset? asset, Stream output, CancellationToken token)
    {
        var gh = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles), "GitHub CLI", "gh.exe");
        var start = new ProcessStartInfo(gh) { UseShellExecute = false, CreateNoWindow = true,
            RedirectStandardOutput = true, RedirectStandardError = true, WorkingDirectory = Path.GetDirectoryName(gh)! };
        start.Environment["GH_PROMPT_DISABLED"] = "1";
        start.Environment["GH_NO_UPDATE_NOTIFIER"] = "1";
        const string repo = "repos/EmmanuelOrtiz87/GV-Deck/releases/";
        foreach (var arg in new[]{"api","--hostname","github.com",
            repo + (asset == null ? "latest" : $"assets/{asset.Id}"), "-H",
            asset == null ? "Accept: application/vnd.github+json" : "Accept: application/octet-stream"})
            start.ArgumentList.Add(arg);
        using var child = Process.Start(start) ?? throw new IOException();
        try {
            var errors = child.StandardError.BaseStream.CopyToAsync(Stream.Null,token);
            var buf = new byte[81920];
            int n;
            while ((n = await child.StandardOutput.BaseStream.ReadAsync(buf,token).ConfigureAwait(false)) > 0) {
                if (output.Position+n > (asset?.Size ?? 2_000_000)) throw new InvalidDataException();
                await output.WriteAsync(buf.AsMemory(0,n),token).ConfigureAwait(false);
            }
            await Task.WhenAll(errors,child.WaitForExitAsync(token)).ConfigureAwait(false);
            if (child.ExitCode != 0) throw new IOException();
        } finally {
            if (!child.HasExited) child.Kill();
        }
    }

    internal static async Task<DeckRelease> Latest(CancellationToken token)
    {
        using var data = new MemoryStream();
        await Fetch(null,data,token);
        using var json = JsonDocument.Parse(data.ToArray());
        return Parse(json.RootElement);
    }

    internal static async Task<FileStream> Download(Asset asset, string path, CancellationToken token)
    {
        await using (var output = new FileStream(path,FileMode.CreateNew,FileAccess.Write,FileShare.None))
            await Fetch(asset,output,token);
        var locked = new FileStream(path,FileMode.Open,FileAccess.Read,FileShare.Read);
        try {
            await asset.Verify(locked,token);
            return locked;
        } catch {
            locked.Dispose();
            throw;
        }
    }
}

#if WINDOWS
internal sealed partial class Desktop
{
    static readonly string UpdateRoot = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"GVDeck","updates");
    static readonly string AutoFlag = Path.Combine(UpdateRoot,"check-on-start");
    static readonly Version Installed = new(typeof(Desktop).Assembly.GetName().Version!.ToString(3));
    bool updateOpen;

    async void CheckUpdatesOnStartup()
    {
        if (!File.Exists(AutoFlag)) return;
        try {
            using var limit = new CancellationTokenSource(TimeSpan.FromSeconds(20));
            var latest = await DeckRelease.Latest(limit.Token);
            if (!closing && !IsDisposed && !updateOpen && latest.Version > Installed && File.Exists(AutoFlag))
                ShowUpdates(latest);
        } catch (Exception) {
            if (!closing && !IsDisposed) tips.SetToolTip(status,"No se pudo consultar GitHub. Revisá Actualizaciones.");
        }
    }

    void ShowUpdates() => ShowUpdates(null);
    void ShowUpdates(DeckRelease? latest)
    {
        if (closing || updateOpen) return;
        using var form = Dialog("Actualizaciones",620,335);
        using var lifetime = new CancellationTokenSource();
        var info = new Label { Dock = DockStyle.Fill, Font = new Font("Segoe UI",11), ForeColor = Ink };
        var auto = new CheckBox { Dock = DockStyle.Bottom, Height = 54, Text = "Buscar versiones estables en GitHub al abrir GV Deck", Checked = File.Exists(AutoFlag) };
        var buttons = new FlowLayoutPanel { Dock = DockStyle.Bottom, Height = 58 };
        var check = ActionButton("Buscar");
        var win = ActionButton("Windows",true);
        var apk = ActionButton("Android USB");
        buttons.Controls.AddRange([check,win,apk]);
        form.Controls.AddRange([info,auto,buttons]);
        form.FormClosing += (_,_) => lifetime.Cancel();
        auto.Click += (_,_) => {
            try {
                Directory.CreateDirectory(UpdateRoot);
                if (auto.Checked) File.WriteAllText(AutoFlag,"1");
                else File.Delete(AutoFlag);
            } catch(Exception) {
                auto.Checked = File.Exists(AutoFlag);
                info.Text = "No se pudo guardar la preferencia.";
            }
        };
        void ShowRelease()
        {
            var newer = latest != null && latest.Version > Installed;
            win.Enabled = newer;
            apk.Enabled = latest != null && latest.Version >= Installed;
            info.Text = $"GV Deck   ·   Windows {Installed}\n\n" + (latest == null
                ? "Buscá una versión estable en el repositorio privado.\nSe requiere GitHub CLI con acceso a GV-Deck."
                : $"GitHub   ·   {latest.Version}\n" + (newer ? "Hay una actualización para Windows." : "Windows está al día.") +
                    "\n\nElegí un equipo para descargar y verificar su instalador.");
        }
        bool Confirm(string message) => MessageBox.Show(form,message,"GV Deck",MessageBoxButtons.YesNo,
            MessageBoxIcon.Question,MessageBoxDefaultButton.Button2)==DialogResult.Yes;

        async Task Run(DeckRelease.Asset? asset)
        {
            using var timeout = CancellationTokenSource.CreateLinkedTokenSource(lifetime.Token);
            timeout.CancelAfter(TimeSpan.FromSeconds(asset==null ? 25 : 300));
            var token = timeout.Token;
            buttons.Enabled = false;
            string error = "No se pudo consultar la release. Revisá GitHub CLI, tu sesión y los dos instaladores con SHA-256.";
            try {
                if (asset == null) {
                    info.Text = "Consultando GitHub…";
                    latest = await DeckRelease.Latest(token);
                    if (!token.IsCancellationRequested) ShowRelease();
                    return;
                }
                if (!Confirm($"¿Descargar {asset.Name} y verificar su SHA-256?")) return;
                info.Text = "Descargando y verificando…";
                error = "Descarga o verificación fallida. No se inició la instalación.";
                var dir = Path.Combine(UpdateRoot,Guid.NewGuid().ToString("N"));
                Directory.CreateDirectory(dir);
                var path = Path.Combine(dir,asset.Name);
                using var verified = await DeckRelease.Download(asset,path,token);
                token.ThrowIfCancellationRequested();
                info.Text = "SHA-256 verificado. Archivo guardado en\n" + path;
                if (asset == latest!.WindowsSetup) {
                    if (!Confirm("¿Guardaste las ediciones? Se cerrará GV Deck y se abrirá el instalador verificado de Windows.")) return;
                    error = "No se pudo abrir el instalador de Windows.";
                    var start = new ProcessStartInfo(path,"/WAIT") { UseShellExecute = false, WorkingDirectory = dir };
                    using var setup = Process.Start(start) ?? throw new IOException();
                    form.Close();
                    BeginInvoke(() => ExitDeck());
                } else {
                    error = "Revisá que haya un solo teléfono USB autorizado con GV Deck instalado.";
                    var serial = (await UsbTunnel.RunAdb(["-d","get-serialno"],token)).Trim();
                    if (!Regex.IsMatch(serial,@"\A[A-Za-z0-9._-]{1,100}\z")) throw new IOException();
                    const string package = "app.gentlevanguard.deck";
                    var existing = await UsbTunnel.RunAdb(["-s",serial,"shell","pm","path","--user","0",package],token);
                    token.ThrowIfCancellationRequested();
                    if (!existing.StartsWith("package:",StringComparison.Ordinal)) throw new IOException();
                    // No -d flag. Android must reject any downgrade or signature mismatch.
                    if (!Confirm("¿Actualizar GV Deck en el teléfono conectado por USB? Se conservarán los datos.")) return;
                    error = "No se confirmó la actualización. Revisá la versión instalada en Android.";
                    info.Text = "Actualizando Android…";
                    var result = await UsbTunnel.RunAdb(["-s",serial,"install","--no-incremental","-r","--pkg",package,path],token);
                    if (!result.Contains("Success",StringComparison.Ordinal)) throw new IOException();
                    if (!form.IsDisposed) info.Text = "Android actualizado.";
                }
            } catch(Exception) {
                if (!form.IsDisposed && !lifetime.IsCancellationRequested) info.Text = error;
            } finally {
                if (!form.IsDisposed) buttons.Enabled = true;
            }
        }
        check.Click += async (_,_) => await Run(null);
        win.Click += async (_,_) => await Run(latest?.WindowsSetup);
        apk.Click += async (_,_) => await Run(latest?.Android);
        ShowRelease();
        updateOpen = true;
        try { form.ShowDialog(this); }
        finally { updateOpen = false; }
    }
}
#endif
