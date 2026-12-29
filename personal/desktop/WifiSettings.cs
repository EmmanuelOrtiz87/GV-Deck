using System.Net.NetworkInformation;

internal sealed partial class Desktop
{
    static string WifiMode => Path.Combine(Environment.GetFolderPath(
        Environment.SpecialFolder.LocalApplicationData), "GVDeck", "wifi-auto.enabled");

    static string? WirelessAddress() => NetworkInterface.GetAllNetworkInterfaces()
        .Where(n => n.NetworkInterfaceType == NetworkInterfaceType.Wireless80211 &&
            n.OperationalStatus == OperationalStatus.Up)
        .SelectMany(n => n.GetIPProperties().UnicastAddresses)
        .FirstOrDefault(ip => WifiFirewall.PrivateLan(ip.Address))?.Address.ToString();

    static void ConfigureWifi(Form owner)
    {
        bool enabled = File.Exists(WifiMode);
        string message = enabled ? "¿Desactivar Wi-Fi y usar solo USB?" :
            "¿Activar Wi-Fi en la subred local? Usá una red de confianza. El firewall debe permitir solo GVDeckHost, Wi-Fi y TCP 8294. El teléfono se vincula por QR.";
        if (MessageBox.Show(owner,message,"GV Deck",MessageBoxButtons.YesNo) != DialogResult.Yes) return;
        try {
            Directory.CreateDirectory(Path.GetDirectoryName(WifiMode)!);
            if (enabled) File.Delete(WifiMode);
            else {
                if (MessageBox.Show(owner, "¿Revisar el firewall antes de activar Wi-Fi? Podés hacerlo después desde Vincular teléfono.",
                    "GV Deck", MessageBoxButtons.YesNo) == DialogResult.Yes && !ReviewFirewall(owner)) return;
                File.WriteAllText(WifiMode,"1");
            }
            MessageBox.Show(owner,"Elegí Ayuda → Salir de GV Deck y volvé a abrirlo para aplicar el cambio.","GV Deck");
            owner.Close();
        } catch(Exception e) when(e is IOException or UnauthorizedAccessException or System.ComponentModel.Win32Exception) {
            MessageBox.Show(owner,"No se pudo guardar la opción de Wi-Fi. Revisá los permisos.","GV Deck");
        }
    }

    static bool ReviewFirewall(Form owner)
    {
        string program = Path.Combine(AppContext.BaseDirectory, "host", "GVDeckHost.exe");
        try {
            if (!File.Exists(program)) throw new IOException("No se encontró GVDeckHost.exe.");
            var plan = WifiFirewall.Current(program);
            if (plan.Exists()) {
                MessageBox.Show(owner, "Ya hay una regla compatible con DHCP para esta instalación. Probá Buscar en Android. Las políticas de Windows o del router podrían limitar la conexión.", "GV Deck");
                return true;
            }
            string scope = plan.Profile == 2
                ? "En redes Wi-Fi privadas, Windows actualizará la subred local al cambiar de red."
                : $"Windows clasifica esta red como pública. Se permitirá el segmento {plan.Local} en esta y otras redes Wi-Fi públicas con la misma numeración. Si cambia el segmento, revisá la regla de nuevo.";
            if (MessageBox.Show(owner, $"{scope}\n\nOtros equipos dentro del alcance podrán llegar a GVDeckHost.exe por TCP 8294. GV Deck seguirá exigiendo vinculación. Se conservarán las reglas anteriores.\n\nSolo en una red de confianza, ¿querés agregar la regla con permisos de administrador?",
                "GV Deck · Firewall", MessageBoxButtons.YesNo, MessageBoxIcon.Warning, MessageBoxDefaultButton.Button2) != DialogResult.Yes) return false;
            if (WifiFirewall.Current(program) != plan) throw new InvalidOperationException("La red cambió. Volvé a revisar el firewall.");
            if (!plan.Exists()) {
                var setup = new System.Diagnostics.ProcessStartInfo(Path.Combine(Environment.SystemDirectory, "netsh.exe")) {
                    UseShellExecute = true, Verb = "runas", WindowStyle = System.Diagnostics.ProcessWindowStyle.Hidden
                };
                foreach (var arg in plan.Arguments()) setup.ArgumentList.Add(arg);
                using var child = System.Diagnostics.Process.Start(setup);
                if (child == null || !child.WaitForExit(15000) || child.ExitCode != 0)
                    throw new IOException("No se pudo verificar la regla. Revisá el firewall antes de repetir.");
            }
            if (WifiFirewall.Current(program) != plan || !plan.Exists())
                throw new IOException("No se pudo confirmar la regla para la red actual. Volvé a revisar el firewall.");
            MessageBox.Show(owner, "Windows tiene una regla compatible. Para comprobar la conexión, tocá Buscar en Android.", "GV Deck");
            return true;
        } catch (Exception e) when (e is InvalidOperationException or IOException or UnauthorizedAccessException
            or System.Runtime.InteropServices.COMException or Microsoft.CSharp.RuntimeBinder.RuntimeBinderException
            or System.ComponentModel.Win32Exception or TypeLoadException) {
            MessageBox.Show(owner, e is InvalidOperationException or IOException ? e.Message :
                "No se pudo comprobar el firewall. Revisá los permisos de Windows o usá USB.", "GV Deck");
            return false;
        }
    }
}
