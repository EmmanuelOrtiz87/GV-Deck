internal sealed partial class Desktop
{
    // Windows uses a dark system color for disabled checkbox captions even on a dark toolbar.
    sealed class UsbCheckBox : CheckBox
    {
        protected override void OnPaint(PaintEventArgs e)
        {
            if (Enabled || SystemInformation.HighContrast) { base.OnPaint(e); return; }
            e.Graphics.Clear(BackColor);
            var state = Checked ? System.Windows.Forms.VisualStyles.CheckBoxState.CheckedDisabled
                                : System.Windows.Forms.VisualStyles.CheckBoxState.UncheckedDisabled;
            var size = CheckBoxRenderer.GetGlyphSize(e.Graphics, state);
            CheckBoxRenderer.DrawCheckBox(e.Graphics, new Point(0,(Height-size.Height)/2),state);
            int left = size.Width + LogicalToDeviceUnits(3);
            TextRenderer.DrawText(e.Graphics,Text,Font,new Rectangle(left,0,Width-left,Height),
                Muted,TextFormatFlags.VerticalCenter | TextFormatFlags.SingleLine | TextFormatFlags.NoPadding);
        }
    }
    readonly UsbCheckBox reconnect = new() {
        Text = "Reconectar USB", AccessibleName = "Reconectar USB", AutoSize = true, ForeColor = Muted, Cursor = Cursors.Hand,
        Enabled = false, Anchor = AnchorStyles.None, Margin = Padding.Empty
    };
    string? authorizedSerial;
    string usbState = "USB en espera";
    string? usbHint;
    DateTime nextUsbCheck;
    CancellationTokenSource? usbAttempt;
    bool localReady;

    void ConfigureUsb(TableLayoutPanel bar)
    {
        usb.Padding = new Padding(10, 0, 10, 0);
        usb.Enabled = false;
        bar.Controls.Add(usb, 2, 0);
        bar.Controls.Add(reconnect, 2, 1);
        tips.SetToolTip(reconnect, "Reconectar solo este teléfono durante la sesión. Desmarcá para pausar.");
        usb.Click += async (_, _) => {
            if (usbAttempt != null) {
                usbAttempt.Cancel();
                return;
            }
            await RunUsb(false);
            await RefreshStatus();
        };
        reconnect.CheckedChanged += (_, _) => {
            reconnect.ForeColor = reconnect.Checked ? Cyan : Muted;
            if (!reconnect.Checked) usbAttempt?.Cancel();
            nextUsbCheck = DateTime.MinValue;
            UpdateUsbControls();
            _ = RefreshStatus();
        };
    }

    void PauseUsb()
    {
        localReady = false;
        usbAttempt?.Cancel();
        authorizedSerial = null;
        usbHint = null;
        UpdateUsbControls();
    }

    void UpdateUsbControls()
    {
        var automatic = reconnect.Checked;
        usb.Enabled = !closing && !automatic && (localReady || usbAttempt != null);
        usb.Text = automatic ? "USB auto" : usbAttempt != null ? "Cancelar" : "Conectar USB";
        reconnect.Enabled = !closing && authorizedSerial != null && (automatic || usbAttempt == null);
    }

    async Task RunUsb(bool automatic, bool inlineErrors = false)
    {
        if (closing || IsDisposed || !localReady || usbAttempt != null || host is not { HasExited: false }) return;
        if (automatic && (!reconnect.Checked || authorizedSerial == null)) return;
        using var timeout = new CancellationTokenSource(TimeSpan.FromSeconds(12));
        using var attempt = CancellationTokenSource.CreateLinkedTokenSource(timeout.Token);
        usbAttempt = attempt;
        UpdateUsbControls();
        try {
            var expected = automatic ? authorizedSerial : null;
            var serial = await Task.Run(() => UsbTunnel.EnsureAsync(expected, UsbTunnel.RunAdb, attempt.Token));
            attempt.Token.ThrowIfCancellationRequested();
            authorizedSerial = serial;
            usbConfirmed = DateTime.UtcNow;
            usbState = "USB activo";
            usbHint = null;
        } catch (Exception e) when (e is IOException or OperationCanceledException or InvalidOperationException
            or System.ComponentModel.Win32Exception or UnauthorizedAccessException) {
            usbConfirmed = DateTime.MinValue;
            usbState = "USB en espera";
            usbHint = e switch {
                OperationCanceledException when !timeout.IsCancellationRequested => null,
                OperationCanceledException => "La conexión USB tardó demasiado. Revisá el cable y volvé a intentar.",
                IOException => e.Message,
                _ => "No se pudo iniciar ADB. Revisá los permisos de Android Platform Tools."
            };
            if (!automatic && !inlineErrors && !closing && !IsDisposed && usbHint != null)
                MessageBox.Show(this, usbHint, "GV Deck · USB");
        } finally {
            nextUsbCheck = DateTime.UtcNow.AddSeconds(7);
            usbAttempt = null;
            if (!closing && !IsDisposed) UpdateUsbControls();
        }
    }
}
