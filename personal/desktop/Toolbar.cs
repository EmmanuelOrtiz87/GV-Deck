using System.Net.Http.Json;
using System.Net.NetworkInformation;
using System.Text.Json;
using Timer = System.Windows.Forms.Timer;

internal sealed partial class Desktop
{
    static bool light;
    static Color Primary => Color.FromArgb(124,58,237);
    static Color Canvas => light ? Color.FromArgb(245,247,251) : Color.FromArgb(11,16,32);
    static Color Surface => light ? Color.FromArgb(255,255,255) : Color.FromArgb(26,31,42);
    static Color Ink => light ? Color.FromArgb(15,23,42) : Color.FromArgb(232,238,244);
    static Color Cyan => light ? Color.FromArgb(21,94,117) : Color.FromArgb(6,182,212);
    static Color Muted => light ? Color.FromArgb(51,65,85) : Color.FromArgb(196,205,216);
    static Color Alert => light ? Color.DarkRed : Color.LightSalmon;
    readonly TableLayoutPanel header = new();
    readonly Label wordmark = Line("GV Deck", 15, Ink);

    void ApplyTheme(bool useLight)
    {
        if (light == useLight || closing || IsDisposed) return;
        light = useLight;
        BackColor = header.BackColor = editor.DefaultBackgroundColor = Canvas;
        wordmark.ForeColor = Ink;
        presence.ForeColor = Cyan;
        status.ForeColor = Muted;
        reconnect.ForeColor = reconnect.Checked ? Cyan : Muted;
        foreach (var button in header.Controls.OfType<DeckButton>()) {
            button.BackColor = button == pair ? Primary : Surface;
            button.ForeColor = button == pair ? Color.White : Ink;
        }
        header.Invalidate(true);
    }

    readonly DeckButton usb = ActionButton("Conectar USB");
    readonly DeckButton pair = ActionButton("Vincular teléfono", true);
    readonly Label status = Line("Iniciando el servidor local…", 9, Muted);
    readonly Label presence = Line("Conectando…", 10, Cyan);
    readonly Timer diagnostics = new() { Interval = 4000 };
    readonly Timer activation = new() { Interval = 350 };
    readonly ToolTip tips = new();
    string? wifiAddress;
    DateTime usbConfirmed;
    bool polling;

    sealed class DeckButton : Button
    {
        protected override void OnPaint(PaintEventArgs e)
        {
            if (SystemInformation.HighContrast) {
                base.OnPaint(e);
                return;
            }
            var g = e.Graphics;
            g.Clear(Parent?.BackColor ?? Canvas);
            g.SmoothingMode = System.Drawing.Drawing2D.SmoothingMode.AntiAlias;
            var bounds = new Rectangle(2, 2, Width - 4, Height - 4);
            if (bounds.Width <= 0 || bounds.Height <= 0) return;
            var radius = Math.Min(bounds.Height / 2, LogicalToDeviceUnits(10));
            var corners = new Size(radius, radius);
            var hover = Enabled && ClientRectangle.Contains(PointToClient(MousePosition));
            var highlight = light ? ControlPaint.Dark(BackColor, .08f) : ControlPaint.Light(BackColor, .16f);
            using var fill = new SolidBrush(!Enabled ? Surface : Capture && hover ? ControlPaint.Dark(BackColor, .12f) : hover ? highlight : BackColor);
            g.FillRoundedRectangle(fill, bounds, corners);
            if (Focused && ShowFocusCues) {
                using var ring = new Pen(ForeColor, 2);
                g.DrawRoundedRectangle(ring, bounds, corners);
            }
            TextRenderer.DrawText(g, Text, Font, bounds, Enabled ? ForeColor : Muted,
                TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter | TextFormatFlags.SingleLine);
        }
    }

    static DeckButton ActionButton(string text, bool primary = false)
    {
        var button = new DeckButton {
            Text = text, AutoSize = true, AutoSizeMode = AutoSizeMode.GrowAndShrink,
            Font = new Font("Segoe UI Semibold", 9.5f), Cursor = Cursors.Hand,
            BackColor = primary ? Primary : Surface, ForeColor = primary ? Color.White : Ink,
            Padding = new Padding(11, 5, 11, 5), Margin = new Padding(4, 0, 4, 0),
            FlatStyle = FlatStyle.Flat, Anchor = AnchorStyles.None
        };
        button.FlatAppearance.BorderSize = 0;
        return button;
    }

    static Label Line(string text, float size, Color color) => new() {
        Text = text, ForeColor = color, AutoEllipsis = true, Dock = DockStyle.Fill,
        Font = new Font(size >= 10 ? "Segoe UI Semibold" : "Segoe UI", size),
        TextAlign = ContentAlignment.MiddleLeft
    };

    void BuildToolbar(EventWaitHandle activate)
    {
        AutoScaleMode = AutoScaleMode.Dpi;
        AutoScaleDimensions = new SizeF(96, 96);
        BackColor = editor.DefaultBackgroundColor = Canvas;
        var bar = header;
        bar.Dock = DockStyle.Top;
        bar.Height = 74;
        bar.BackColor = Canvas;
        bar.Padding = new Padding(15, 9, 11, 9);
        bar.ColumnCount = 7;
        bar.RowCount = 2;
        bar.ColumnStyles.Add(new ColumnStyle(SizeType.AutoSize));
        bar.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100));
        for (int i = 0; i < 5; i++) bar.ColumnStyles.Add(new ColumnStyle(SizeType.AutoSize));
        bar.RowStyles.Add(new RowStyle(SizeType.Percent, 52));
        bar.RowStyles.Add(new RowStyle(SizeType.Percent, 48));
        using var panel = typeof(Desktop).Assembly.GetManifestResourceStream("Panel.ico")!;
        Icon = new Icon(panel, 64, 64);
        ShowIcon = true;
        var brand = wordmark;
        brand.Text = "";
        brand.AccessibleName = "GentleVanguard · GV Deck";
        brand.Cursor = Cursors.Hand;
        brand.TabStop = true;
        brand.Width = 238;
        brand.Dock = DockStyle.None;
        brand.Height = 54;
        brand.Anchor = AnchorStyles.Left;
        using var picture = typeof(Desktop).Assembly.GetManifestResourceStream("GV.png")!;
        using var source = Image.FromStream(picture);
        var star = new Bitmap(source, 96, 96);
        // Keep the private GDI+ font alive for the lifetime of this control.
        using var resource = typeof(Desktop).Assembly.GetManifestResourceStream("GV.ttf")!;
        var fontData = GC.AllocateArray<byte>(checked((int)resource.Length), pinned: true);
        resource.ReadExactly(fontData);
        var fonts = new System.Drawing.Text.PrivateFontCollection();
        fonts.AddMemoryFont(System.Runtime.InteropServices.Marshal.UnsafeAddrOfPinnedArrayElement(fontData, 0), fontData.Length);
        var family = fonts.Families.Single();
        brand.Disposed += (_,_) => {
            star.Dispose();
            family.Dispose();
            fonts.Dispose();
            GC.KeepAlive(fontData);
        };
        brand.Paint += (_, e) => {
            var g = e.Graphics;
            var side = LogicalToDeviceUnits(32);
            g.InterpolationMode = System.Drawing.Drawing2D.InterpolationMode.HighQualityBicubic;
            g.DrawImage(star, 0, (brand.Height - side) / 2, side, side);
            float x = LogicalToDeviceUnits(42);
            using var face = new Font(family, 12.75f, FontStyle.Bold);
            using var context = new Font("Segoe UI Semibold", 9);
            using var ink = new SolidBrush(Ink);
            using var muted = new SolidBrush(Muted);
            var format = StringFormat.GenericTypographic;
            var y = (brand.Height - face.GetHeight(g) - context.GetHeight(g)) / 2;
            g.DrawString("Gentle", face, ink, x, y, format);
            var split = x + g.MeasureString("Gentle", face, PointF.Empty, format).Width;
            using var gradient = new System.Drawing.Drawing2D.LinearGradientBrush(
                new PointF(split,0),new PointF(split+g.MeasureString("Vanguard", face, PointF.Empty, format).Width,0),
                Color.FromArgb(110,77,235), Color.FromArgb(6,182,212));
            gradient.InterpolationColors = new System.Drawing.Drawing2D.ColorBlend {
                Colors = [Color.FromArgb(110,77,235), Color.FromArgb(123,99,232), Color.FromArgb(6,182,212)],
                Positions = [0f, 0.52f, 1f]
            };
            g.DrawString("Vanguard", face, gradient, split, y, format);
            g.DrawString(light ? "GV Deck   /   Luz" : "GV Deck   /   Estudio", context, muted, x, y + face.GetHeight(g), format);
        };
        brand.Click += (_,_) => ShowHealth();
        brand.KeyDown += (_,e) => { if(e.KeyCode == Keys.Enter || e.KeyCode == Keys.Space) ShowHealth(); };
        tips.SetToolTip(brand, "Estado, copias e historial");
        brand.Margin = new Padding(0, 0, 8, 0);
        var help = ActionButton("Ayuda");
        bar.Controls.Add(brand, 0, 0);
        bar.Controls.Add(presence, 1, 0);
        bar.Controls.Add(status, 1, 1);
        ConfigureUsb(bar);
        bar.Controls.Add(pair, 3, 0);
        bar.Controls.Add(phone, 4, 0);
        var design = ActionButton("Diseño");
        design.Click += async (_, _) => await Studio();
        tips.SetToolTip(design,"Estudio visual");
        bar.Controls.Add(design, 5, 0);
        bar.SetRowSpan(design, 2);
        bar.Controls.Add(help, 6, 0);
        phone.Click += async (_, _) => await ShowPhone();
        foreach (var item in new Control[] { brand, pair, phone, help }) bar.SetRowSpan(item, 2);
        Controls.Add(editor);
        Controls.Add(bar);
        pair.Enabled = false;
        pair.Click += (_, _) => ShowConnectionWizard();
        // Windows may still access a dropdown handle after Closed. Keep it for the form lifetime.
        var helpMenu = new ContextMenuStrip();
        helpMenu.Items.Add("Vincular por QR USB", null, async (_,_) => {
            if (pair.Enabled) await ShowCode(this, true);
        });
        helpMenu.Items.Add("Diseño clásico", null, (_,_) => ShowDesign());
        helpMenu.Items.Add("Actualizaciones de GV Deck", null, (_,_) => ShowUpdates());
        helpMenu.Items.Add("Guía visual", null, (_,_) => {
            try {
                var path = Path.Combine(AppContext.BaseDirectory, "docs", "guia.html");
                if (!File.Exists(path)) { ShowHelp(); return; }
                using var browser = System.Diagnostics.Process.Start(new System.Diagnostics.ProcessStartInfo(path) { UseShellExecute = true });
            } catch (System.ComponentModel.Win32Exception) { ShowHelp(); }
        });
        helpMenu.Items.Add("Guía de uso", null, (_,_) => ShowHelp());
        helpMenu.Items.Add("Activación automática", null, (_,_) => ShowHelp("contexto"));
        helpMenu.Items.Add("Estado, copias e historial", null, (_,_) => ShowHealth());
        helpMenu.Items.Add("Salir de GV Deck", null, (_,_) => ExitDeck());
        help.Click += (_, _) => helpMenu.Show(help, 0, help.Height);
        FormClosed += (_, _) => helpMenu.Dispose();
        diagnostics.Tick += async (_, _) => await RefreshStatus();
        activation.Tick += (_, _) => {
            if (!activate.WaitOne(0)) return;
            RestoreEditor();
        };
        activation.Start();
        FormClosed += (_, _) => {
            PauseUsb();
            activation.Dispose();
            diagnostics.Dispose();
            tips.Dispose();
            api.Dispose();
            host?.Dispose();
            System.Security.Cryptography.CryptographicOperations.ZeroMemory(secret);
        };
    }

    async Task RefreshStatus()
    {
        if (polling || closing || IsDisposed) return;
        polling = true;
        try {
            if (host is not { HasExited: false }) {
                PauseUsb();
                diagnostics.Stop();
                pair.Enabled = false;
                presence.ForeColor = Alert;
                presence.Text = "Servidor detenido";
                status.Text = "Cerrá y volvé a abrir GV Deck";
                return;
            }
            var data = await api.GetFromJsonAsync<JsonElement>("api/devices");
            if (IsDisposed || closing) return;
            var online = data.GetProperty("devices").EnumerateArray().Count(d => d.TryGetProperty("online", out var value) && value.ValueKind == JsonValueKind.True);
            var sockets = IPGlobalProperties.GetIPGlobalProperties().GetActiveTcpListeners();
            wifiAddress = WirelessAddress();
            wifiListening = wifiAtLaunch && sockets.Any(p => p.Port == 8294 && p.Address.Equals(System.Net.IPAddress.Any));
            var wifi = wifiAddress != null && wifiListening;
            var local = sockets.Any(p => p.Port == 8294 && (System.Net.IPAddress.IsLoopback(p.Address) || p.Address.Equals(System.Net.IPAddress.Any)));
            presence.ForeColor = Cyan;
            presence.Text = online switch {
                0 => "Servidor activo · Sin dispositivos",
                1 => "1 dispositivo conectado",
                _ => $"{online} dispositivos conectados"
            };
            var cable = DateTime.UtcNow - usbConfirmed < TimeSpan.FromSeconds(10)
                ? "Túnel USB creado" : local ? "Puerto USB disponible" : "Puerto USB inactivo";
            if (reconnect.Checked) cable = local ? usbState : "USB en espera";
            var network = wifi ? "Wi-Fi disponible" : "Wi-Fi inactivo";
            status.Text = $"{network}    ·    {cable}";
            var detail = wifi ? $"{wifiAddress}:8294  ·  {cable}" : status.Text;
            tips.SetToolTip(status, usbHint == null ? detail : $"{detail}\n{usbHint}");
            pair.Enabled = wifi || local;
            localReady = local;
            UpdateUsbControls();
            if (local && reconnect.Checked && DateTime.UtcNow >= nextUsbCheck) _ = RunUsb(true);
        } catch (Exception e) when (e is HttpRequestException or OperationCanceledException or IOException
            or JsonException or NetworkInformationException or KeyNotFoundException or InvalidOperationException) {
            if (IsDisposed || closing) return;
            pair.Enabled = false;
            localReady = false;
            UpdateUsbControls();
            presence.ForeColor = Alert;
            presence.Text = "Sin conexión al servidor";
            status.Text = "Reintentando · Consultá Ayuda";
            tips.SetToolTip(status, e.Message);
        } finally { polling = false; }
    }

    static Form Dialog(string title, int width, int height) => new() {
        Text = $"GV Deck · {title}", ClientSize = new Size(width, height),
        AutoScaleMode = AutoScaleMode.Dpi, AutoScaleDimensions = new SizeF(96, 96),
        BackColor = Canvas, ForeColor = Ink, Padding = new Padding(24),
        StartPosition = FormStartPosition.CenterParent, ShowInTaskbar = false,
        MinimizeBox = false, MaximizeBox = false, FormBorderStyle = FormBorderStyle.FixedDialog
    };

    async Task ShowCode(Form owner, bool usbOnly)
    {
        var wifi = !usbOnly;
        var address = usbOnly ? "127.0.0.1" : CurrentWifiAddress();
        if (!localReady || address == null) {
            MessageBox.Show(owner, "La conexión cambió. Revisá el estado antes de pedir otro QR.", "GV Deck");
            return;
        }
        using var dialog = Dialog("Vinculación", 475, 615);
        using var qr = new PictureBox { Dock = DockStyle.Fill, SizeMode = PictureBoxSizeMode.Zoom };
        var stack = new TableLayoutPanel { Dock = DockStyle.Fill, RowCount = 7, ColumnCount = 1 };
        foreach (int height in new[] { 42, 72, 208, 88, 46, 55, 49 })
            stack.RowStyles.Add(new RowStyle(SizeType.Absolute, height));
        var code = Line("···", 32, Cyan);
        code.BackColor = Surface;
        code.TextAlign = ContentAlignment.MiddleCenter;
        var remaining = Line("Solicitando código…", 10, Muted);
        remaining.TextAlign = ContentAlignment.MiddleCenter;
        var close = ActionButton("Listo", true);
        close.DialogResult = DialogResult.OK;
        dialog.CancelButton = close;
        stack.Controls.Add(Line(wifi ? "Vincular por Wi-Fi" : "Vincular por USB", 17, Ink));
        stack.Controls.Add(Line(wifi
            ? "En GV Deck para Android, tocá Escanear QR para vincular por Wi-Fi. Compará la dirección con la que muestra el teléfono."
            : "Con el túnel USB preparado, tocá Escanear QR en Android. Mantené el cable conectado y elegí USB.", 10, Muted));
        stack.Controls.Add(qr);
        stack.Controls.Add(code);
        stack.Controls.Add(remaining);
        stack.Controls.Add(Line("El código es privado. Usalo solo en tu teléfono.", 10, Muted));
        stack.Controls.Add(close);
        dialog.Controls.Add(stack);
        using var clock = new Timer { Interval = 500 };
        dialog.Shown += async (_, _) => {
            try {
                var data = await api.GetFromJsonAsync<JsonElement>("api/auth/pairing-code");
                if (dialog.IsDisposed || !dialog.Visible) return;
                var digits = data.GetProperty("code").GetString();
                if (digits is not { Length: 6 } || !digits.All(char.IsAsciiDigit)) throw new InvalidDataException();
                var expires = data.GetProperty("expiresAt").GetDateTimeOffset();
                code.Text = digits.Insert(3, "  ");
                {
                    var pem = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),
                        "GVDeck","keys","public-tls.crt.pem");
                    using var cert = System.Security.Cryptography.X509Certificates.X509Certificate2.CreateFromPem(File.ReadAllText(pem));
                    using var stream = new MemoryStream(PairQr.Render(address, digits, expires, cert.RawData));
                    using var bitmap = new Bitmap(stream);
                    qr.Image = new Bitmap(bitmap);
                }
                void UpdateClock()
                {
                    var seconds = Math.Ceiling((expires - DateTimeOffset.UtcNow).TotalSeconds);
                    var changed = !localReady || (wifi && (address != wifiAddress || !wifiListening));
                    if (seconds <= 0 || changed) {
                        clock.Stop();
                        qr.Image?.Dispose();
                        qr.Image = null;
                        code.Text = "···";
                        remaining.Text = changed ? "Conexión interrumpida. Volvé a pedir el QR."
                            : "Código vencido. Cerrá y volvé a vincular.";
                    } else remaining.Text = (wifi ? address + "  ·  " : "") + $"Vence en {seconds:0} s";
                }
                clock.Tick += (_, _) => UpdateClock();
                clock.Start();
                UpdateClock();
            } catch (Exception ex) when (ex is HttpRequestException or OperationCanceledException or IOException
                or JsonException or FormatException or KeyNotFoundException or InvalidOperationException or InvalidDataException or System.Security.Cryptography.CryptographicException or UnauthorizedAccessException) {
                if (!dialog.IsDisposed) remaining.Text = "No hay código disponible. Revisá el servidor.";
            }
        };
        dialog.ShowDialog(owner);
        clock.Stop();
        qr.Image?.Dispose();
        qr.Image = null;
        await RefreshStatus();
    }

    readonly DeckButton phone = ActionButton("Pantalla");

    async Task ShowPhone()
    {
        if (api.BaseAddress is null || closing) return;
        try {
            var data = await api.GetFromJsonAsync<JsonElement>("api/gv-phone");
            if (IsDisposed || closing) return;
            if (!data.GetProperty("connected").GetBoolean()) {
                MessageBox.Show(this, "En Android, activá «Controles desde la PC» y abrí el panel por USB o Wi-Fi. Mantenelo visible y usá un solo teléfono a la vez.", "GV Deck · Pantalla");
                return;
            }
            var id = data.GetProperty("id").GetGuid();
            string Percent(string name, string fallback) =>
                data.TryGetProperty(name, out var val) && val.ValueKind == JsonValueKind.Number
                    ? $"{val.GetInt32()}%" : fallback;
            var charging = data.TryGetProperty("isCharging", out var power) && power.GetBoolean() ? " · Cargando" : "";
            var orientation = data.GetProperty("orientation").GetString() == "portrait" ? "Vertical" : "Horizontal";
            var menu = new ContextMenuStrip { BackColor = Surface, ForeColor = Ink,
                ShowImageMargin = false, Font = new Font("Segoe UI", 11), RenderMode = ToolStripRenderMode.System };
            menu.BackColor = SystemColors.Menu;
            menu.ForeColor = SystemColors.MenuText;
            menu.Closed += (_, _) => BeginInvoke(() => menu.Dispose());
            menu.Items.Add($"Batería {Percent("batteryLevelPercent", "—")}{charging} · {orientation}").Enabled = false;
            menu.Items.Add($"Brillo de la app · {Percent("screenBrightnessPercent", "Sistema")}").Enabled = false;
            void Option(string label, string value) => menu.Items.Add(label, null, async (_, _) => {
                try {
                    using var response = await api.PostAsync($"api/gv-phone/{id}/{value}", null);
                    response.EnsureSuccessStatusCode();
                } catch (Exception e) when (e is HttpRequestException or OperationCanceledException or ObjectDisposedException) {
                    if (!IsDisposed) MessageBox.Show(this, "No se pudo enviar el cambio. Revisá la conexión.", "GV Deck");
                }
            });
            foreach (var level in new[] { "25", "50", "75", "100" }) Option($"Brillo al {level}%", level);
            menu.Items.Add(new ToolStripSeparator());
            Option("Giro automático", "automatic");
            Option("Vertical", "portrait");
            Option("Horizontal", "landscape");
            menu.Items.Add(new ToolStripSeparator());
            Option("Vibración breve", "vibrate");
            menu.Show(phone, 0, phone.Height);
        } catch (Exception e) when (e is HttpRequestException or OperationCanceledException or JsonException
            or InvalidOperationException or KeyNotFoundException or FormatException) {
            if (!IsDisposed) MessageBox.Show(this, "No se pudo consultar el teléfono.", "GV Deck");
        }
    }

    void ShowHelp(string page = "uso")
    {
        using var dialog = Dialog("Guía de uso", 680, 530);
        dialog.FormBorderStyle = FormBorderStyle.Sizable;
        var text = new RichTextBox {
            ReadOnly = true, DetectUrls = false, Dock = DockStyle.Fill, BackColor = Canvas,
            ForeColor = Ink, Font = new Font("Segoe UI", 11), BorderStyle = BorderStyle.None
        };
        dialog.Controls.Add(text);
        try {
            foreach (var line in File.ReadLines(Path.Combine(AppContext.BaseDirectory, "docs", page + ".md"))) {
                var heading = line.StartsWith('#');
                text.SelectionColor = heading ? Cyan : Ink;
                using var font = new Font(heading ? "Segoe UI Semibold" : "Segoe UI", heading ? 14 : 11);
                text.SelectionFont = font;
                text.AppendText(line.TrimStart('#', ' ').Replace("**", "", StringComparison.Ordinal)
                    .Replace("`", "", StringComparison.Ordinal) + Environment.NewLine);
            }
            text.Select(0, 0);
            text.ScrollToCaret();
        } catch (Exception ex) when (ex is IOException or UnauthorizedAccessException) {
            text.Text = "No se pudo leer docs/uso.md. Revisá la instalación de GV Deck.";
        }
        dialog.ShowDialog(this);
    }
}
