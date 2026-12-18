internal sealed partial class Desktop
{
    readonly CheckBox reconnect = new() {
        Text = "Reconectar", AutoSize = true, ForeColor = Muted, Cursor = Cursors.Hand,
        Enabled = false, Anchor = AnchorStyles.None, Margin = Padding.Empty
    };
    string? authorizedSerial;
    string usbState = "USB en espera";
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
            reconnect.ForeColor = reconnect.Checked ? LightCyan : Muted;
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
        UpdateUsbControls();
    }

    void UpdateUsbControls()
    {
        var automatic = reconnect.Checked;
        usb.Enabled = !closing && !automatic && (localReady || usbAttempt != null);
        usb.Text = automatic ? "USB auto" : usbAttempt != null ? "Cancelar" : "Conectar USB";
        reconnect.Enabled = !closing && authorizedSerial != null && (automatic || usbAttempt == null);
    }

    async Task RunUsb(bool automatic)
    {
        if (closing || IsDisposed || !localReady || usbAttempt != null || host is not { HasExited: false }) return;
        if (automatic && (!reconnect.Checked || authorizedSerial == null)) return;
        using var attempt = new CancellationTokenSource(TimeSpan.FromSeconds(12));
        usbAttempt = attempt;
        UpdateUsbControls();
        try {
            var expected = automatic ? authorizedSerial : null;
            var serial = await Task.Run(() => UsbTunnel.EnsureAsync(expected, UsbTunnel.RunAdb, attempt.Token));
            attempt.Token.ThrowIfCancellationRequested();
            authorizedSerial = serial;
            usbConfirmed = DateTime.UtcNow;
            usbState = "USB activo";
        } catch (Exception e) when (e is IOException or OperationCanceledException or InvalidOperationException
            or System.ComponentModel.Win32Exception or UnauthorizedAccessException) {
            usbConfirmed = DateTime.MinValue;
            usbState = "USB en espera";
            if (!automatic && !closing && !IsDisposed && e is not OperationCanceledException)
                MessageBox.Show(this, e.Message, "GV Deck · USB");
        } finally {
            nextUsbCheck = DateTime.UtcNow.AddSeconds(7);
            usbAttempt = null;
            if (!closing && !IsDisposed) UpdateUsbControls();
        }
    }
}
