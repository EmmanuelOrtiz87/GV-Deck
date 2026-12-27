using System.Net;
using System.Net.NetworkInformation;
using Timer = System.Windows.Forms.Timer;

internal sealed partial class Desktop
{
    bool wifiAtLaunch, wifiListening;

    string? CurrentWifiAddress()
    {
        if (!wifiAtLaunch || !File.Exists(WifiMode) || !localReady) return null;
        try {
            var address = WirelessAddress();
            if (address != wifiAddress || !IPGlobalProperties.GetIPGlobalProperties().GetActiveTcpListeners()
                .Any(p => p.Port == 8294 && p.Address.Equals(IPAddress.Any))) return null;
            return address;
        } catch (NetworkInformationException) {
            return null; // ShowCode asks the user to check the network before requesting a code.
        }
    }

    void ShowConnectionWizard()
    {
        using var dialog = Dialog("Vincular teléfono", 550, 545);
        var layout = new TableLayoutPanel { Dock = DockStyle.Fill, ColumnCount = 1, RowCount = 10 };
        layout.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100));
        foreach (var height in new[] { 42, 34, 35, 62, 53, 35, 62, 53, 60, 55 })
            layout.RowStyles.Add(new RowStyle(SizeType.Absolute, height));
        var state = Line("", 10, Cyan);
        var usbHelp = Line("", 10, Ink);
        var wifiHelp = Line("", 10, Ink);
        var connect = ActionButton("Conectar USB", true);
        var usbQr = ActionButton("Ver QR USB");
        var wifiQr = ActionButton("Ver QR Wi-Fi", true);
        var configure = ActionButton("Configurar Wi-Fi");
        var close = ActionButton("Cerrar");
        close.DialogResult = DialogResult.Cancel;
        dialog.CancelButton = close;
        static FlowLayoutPanel Actions(params Control[] controls)
        {
            var row = new FlowLayoutPanel { Dock = DockStyle.Fill, WrapContents = false };
            row.Controls.AddRange(controls);
            return row;
        }
        layout.Controls.Add(Line("Elegí cómo conectar tu teléfono", 17, Ink));
        layout.Controls.Add(state);
        layout.Controls.Add(Line("Por cable USB", 12, Cyan));
        layout.Controls.Add(usbHelp);
        layout.Controls.Add(Actions(connect, usbQr));
        layout.Controls.Add(Line("Por Wi-Fi", 12, Cyan));
        layout.Controls.Add(wifiHelp);
        var firewall = ActionButton("Firewall");
        firewall.Click += (_, _) => ReviewFirewall(dialog);
        layout.Controls.Add(Actions(wifiQr, configure, firewall));
        layout.Controls.Add(Line("Si ya vinculaste esta PC, podés cambiar de conexión sin pedir otro código. Para recuperar el túnel, usá Reconectar USB en la barra principal.", 9, Muted));
        var browser = ActionButton("Usar navegador");
        browser.Click += (_, _) => MessageBox.Show(dialog,
            "El cliente web es opcional. Abrí el paquete web de GV Deck con Node.js 24 en una PC de confianza.\n\n" +
            "Ejecutá el control según el README del paquete y entregale el contenido de un QR nuevo por USB o Wi-Fi. " +
            "Abrí el enlace privado que genera en esa misma PC. Para otro equipo necesitás HTTPS configurado.\n\n" +
            "El QR de vinculación no es una dirección web. No compartas el código ni el enlace.",
            "Control desde el navegador", MessageBoxButtons.OK, MessageBoxIcon.Information);
        var footer = Actions(close, browser);
        footer.FlowDirection = FlowDirection.RightToLeft;
        layout.Controls.Add(footer);
        dialog.Controls.Add(layout);

        bool connecting = false;
        void Render()
        {
            if (dialog.IsDisposed || closing) return;
            var ready = localReady;
            var usbGuide = ConnectionGuide.Usb(ready, usbAttempt != null,
                authorizedSerial != null && usbConfirmed != DateTime.MinValue, usbHint);
            var wifiGuide = ConnectionGuide.Wifi(ready, File.Exists(WifiMode), wifiAtLaunch, wifiListening, wifiAddress);
            state.Text = presence.Text;
            state.ForeColor = ready ? Cyan : Alert;
            usbHelp.Text = usbGuide.CanPair && !reconnect.Checked && DateTime.UtcNow - usbConfirmed > TimeSpan.FromSeconds(12)
                ? "Ya verificaste este teléfono. Si cambiaste el cable o el equipo, volvé a verificar antes de escanear."
                : usbGuide.Hint;
            wifiHelp.Text = wifiGuide.Hint;
            usbHelp.ForeColor = usbHint != null && !usbGuide.CanPair && usbAttempt == null ? Alert : Ink;
            connect.Text = connecting ? "Cancelar intento" : reconnect.Checked ? "USB automático"
                : usbGuide.CanPair ? "Verificar USB" : "Conectar USB";
            connect.Enabled = connecting || (ready && !reconnect.Checked && usbAttempt == null);
            usbQr.Enabled = !connecting && usbGuide.CanPair;
            wifiQr.Enabled = !connecting && wifiGuide.CanPair;
            configure.Enabled = !connecting;
            firewall.Enabled = !connecting && File.Exists(WifiMode);
        }

        using var refresh = new Timer { Interval = 500 };
        refresh.Tick += (_, _) => Render();
        connect.Click += async (_, _) => {
            if (connecting) {
                usbAttempt?.Cancel();
                return;
            }
            if (reconnect.Checked || usbAttempt != null) return;
            connecting = true;
            try {
                var pending = RunUsb(false, inlineErrors: true);
                Render();
                await pending;
            } finally {
                connecting = false;
                Render();
            }
        };
        usbQr.Click += async (_, _) => {
            Render();
            if (usbQr.Enabled) await ShowCode(dialog, true);
        };
        wifiQr.Click += async (_, _) => await ShowCode(dialog, false);
        configure.Click += (_, _) => ConfigureWifi(dialog);
        dialog.FormClosing += (_, _) => {
            refresh.Stop();
            if (connecting) usbAttempt?.Cancel();
        };
        Render();
        refresh.Start();
        dialog.ShowDialog(this);
    }
}
