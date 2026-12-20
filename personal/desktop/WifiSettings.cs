using System.Net;
using System.Net.NetworkInformation;
using System.Text.Json;

internal sealed partial class Desktop
{
    static bool PrivateLan(IPAddress address) =>
        address.GetAddressBytes() is [10,_,_,_] or [192,168,_,_] or [172,>=16 and <=31,_,_];

    static string WifiMode => Path.Combine(Environment.GetFolderPath(
        Environment.SpecialFolder.LocalApplicationData), "GVDeck", "wifi-auto.enabled");

    static string? WirelessAddress() => NetworkInterface.GetAllNetworkInterfaces()
        .Where(n => n.NetworkInterfaceType == NetworkInterfaceType.Wireless80211 &&
            n.OperationalStatus == OperationalStatus.Up)
        .SelectMany(n => n.GetIPProperties().UnicastAddresses)
        .FirstOrDefault(ip => PrivateLan(ip.Address))?.Address.ToString();

    static void ConfigureWifi(Form owner)
    {
        bool enabled = File.Exists(WifiMode);
        string message = enabled ? "¿Desactivar Wi-Fi y usar solo USB?" :
            "¿Activar Wi-Fi en la subred local? Usá una red de confianza. El firewall debe permitir solo GVDeckHost, Wi-Fi y TCP 8294. El teléfono se vincula por QR.";
        if (MessageBox.Show(owner,message,"GV Deck",MessageBoxButtons.YesNo) != DialogResult.Yes) return;
        try {
            Directory.CreateDirectory(Path.GetDirectoryName(WifiMode)!);
            if (enabled) File.Delete(WifiMode);
            else File.WriteAllText(WifiMode,"1");
            MessageBox.Show(owner,"Elegí Ayuda → Salir de GV Deck y volvé a abrirlo para aplicar el cambio.","GV Deck");
            owner.Close();
        } catch(Exception e) when(e is IOException or UnauthorizedAccessException) {
            MessageBox.Show(owner,"No se pudo guardar la opción de Wi-Fi. Revisá los permisos.","GV Deck");
        }
    }
}
