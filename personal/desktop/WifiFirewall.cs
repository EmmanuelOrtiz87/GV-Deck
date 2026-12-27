using System.Net;
using System.Net.NetworkInformation;
using System.Runtime.Versioning;

internal sealed record WifiFirewall(string Program, int Profile, string Local, string Remote)
{
    internal static bool PrivateLan(IPAddress address) =>
        address.GetAddressBytes() is [10,_,_,_] or [192,168,_,_] or [172,>=16 and <=31,_,_];

    internal static WifiFirewall Plan(string program, IPAddress address, int prefix, int category)
    {
        if (!PrivateLan(address) || prefix < 1 || prefix > 30)
            throw new InvalidOperationException("Usá una red Wi-Fi doméstica con IPv4 o conectá por USB.");
        if (category == 1) return new(program, 2, "*", "LocalSubnet");
        if (category != 0 || prefix < 24)
            throw new InvalidOperationException("En dominios o redes públicas mayores que /24, consultá al administrador o usá USB.");
        var bytes = address.GetAddressBytes();
        byte mask = (byte)(255 << (32 - prefix));
        bytes[3] &= mask;
        var subnet = $"{new IPAddress(bytes)}/255.255.255.{mask}";
        return new(program, 4, subnet, subnet);
    }

    internal string[] Arguments() => [
        "advfirewall", "firewall", "add", "rule", "name=GV Deck Wi-Fi DHCP 8294 " +
            (Profile == 2 ? "Private" : "Public " + Local.Split('/')[0]),
        "dir=in", "action=allow", "protocol=TCP", "localport=8294",
        "localip=" + (Local == "*" ? "any" : Local), "remoteip=" + Remote,
        "interfacetype=wireless", "profile=" + (Profile == 2 ? "private" : "public"),
        "program=" + Program, "enable=yes", "edge=no"
    ];

    internal bool Matches(string? program, int profiles, string? local, string? remote,
        string? interfaces, string? ports) =>
        string.Equals(Program, program, StringComparison.OrdinalIgnoreCase) && profiles == Profile &&
        Local == local && string.Equals(Remote, remote, StringComparison.OrdinalIgnoreCase) &&
        string.Equals(interfaces, "Wireless", StringComparison.OrdinalIgnoreCase) && ports == "8294";

    [SupportedOSPlatform("windows")]
    internal static WifiFirewall Current(string program)
    {
        var candidates = (from adapter in NetworkInterface.GetAllNetworkInterfaces()
            where adapter.NetworkInterfaceType == NetworkInterfaceType.Wireless80211 &&
                  adapter.OperationalStatus == OperationalStatus.Up
            let properties = adapter.GetIPProperties()
            from ip in properties.UnicastAddresses
            where PrivateLan(ip.Address)
            select (Index: properties.GetIPv4Properties().Index, IP: ip)).ToArray();
        if (candidates.Length != 1)
            throw new InvalidOperationException("Se necesita una sola dirección IPv4 privada de Wi-Fi. Revisá los adaptadores o usá USB.");
        var (index, ipAddress) = candidates[0];
        dynamic locator = Activator.CreateInstance(Type.GetTypeFromProgID("WbemScripting.SWbemLocator", true)!)!;
        dynamic service = locator.ConnectServer(".", @"root\StandardCimv2");
        int? category = null;
        foreach (dynamic row in service.ExecQuery("SELECT * FROM MSFT_NetConnectionProfile"))
        {
            if (Convert.ToInt32((object)row.Properties_.Item("InterfaceIndex").Value, System.Globalization.CultureInfo.InvariantCulture) != index) continue;
            object? value = row.Properties_.Item("NetworkCategory").Value;
            if (value == null || category != null) throw new InvalidOperationException("Perfil Wi-Fi ambiguo.");
            category = Convert.ToInt32(value, System.Globalization.CultureInfo.InvariantCulture);
        }
        return Plan(program, ipAddress.Address, ipAddress.PrefixLength,
            category ?? throw new InvalidOperationException("Windows no identificó el perfil Wi-Fi."));
    }

    [SupportedOSPlatform("windows")]
    internal bool Exists()
    {
        dynamic policy = Activator.CreateInstance(Type.GetTypeFromProgID("HNetCfg.FwPolicy2", true)!)!;
        foreach (dynamic rule in policy.Rules)
        {
            if (rule.Protocol != 6 || rule.Direction != 1 || rule.Action != 1 || !rule.Enabled ||
                !string.Equals((string?)rule.ApplicationName, Program, StringComparison.OrdinalIgnoreCase)) continue;
            if (!rule.EdgeTraversal && rule.Interfaces == null && string.IsNullOrEmpty((string?)rule.ServiceName) &&
                rule.RemotePorts == "*" && Matches(rule.ApplicationName, rule.Profiles, rule.LocalAddresses,
                    rule.RemoteAddresses, rule.InterfaceTypes, rule.LocalPorts)) return true;
        }
        return false;
    }
}
