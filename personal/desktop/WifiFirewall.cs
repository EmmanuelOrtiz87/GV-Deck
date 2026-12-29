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
        if (policy.BlockAllInboundTraffic[Profile])
            throw new InvalidOperationException("Windows bloquea las conexiones entrantes en este perfil. Revisá el firewall o usá USB.");
        return CheckRules((System.Collections.IEnumerable)policy.Rules);
    }

    internal bool CheckRules(System.Collections.IEnumerable rules)
    {
        bool found = false;
        foreach (dynamic rule in rules)
        {
            if (!rule.Enabled || rule.Direction != 1 || ((int)rule.Profiles & Profile) == 0) continue;
            int protocol = rule.Protocol;
            if (protocol is not (6 or 256)) continue;
            string? app = rule.ApplicationName;
            if (!string.IsNullOrEmpty(app) && app != "*" &&
                !string.Equals(Environment.ExpandEnvironmentVariables(app), Program, StringComparison.OrdinalIgnoreCase)) continue;
            if (rule.Action == 0) {
                if (!string.IsNullOrEmpty((string?)rule.ServiceName) && rule.ServiceName != "*") continue;
                if (protocol == 6 && !IncludesPort(rule.LocalPorts)) continue;
                string? types = rule.InterfaceTypes;
                if (!string.IsNullOrEmpty(types) && types != "*" && !types.Split(',').Any(t =>
                    t.Trim().Equals("All", StringComparison.OrdinalIgnoreCase) ||
                    t.Trim().Equals("Wireless", StringComparison.OrdinalIgnoreCase))) continue;
                if (!Overlaps(rule.LocalAddresses) || !Overlaps(rule.RemoteAddresses)) continue;
                throw new InvalidOperationException("Una regla de bloqueo de Windows puede impedir la conexión Wi-Fi por TCP 8294. Revisá las reglas de entrada con el administrador o usá USB. GV Deck no eliminó ninguna regla.");
            }
            if (protocol != 6 || rule.Action != 1) continue;
            if (!rule.EdgeTraversal && rule.Interfaces == null && string.IsNullOrEmpty((string?)rule.ServiceName) &&
                rule.RemotePorts == "*" && Matches(rule.ApplicationName, rule.Profiles, rule.LocalAddresses,
                    rule.RemoteAddresses, rule.InterfaceTypes, rule.LocalPorts)) found = true;
        }
        return found;
    }

    // Unknown selectors are possible conflicts, never proof of access.
    static bool IncludesPort(string? ports) => string.IsNullOrWhiteSpace(ports) ||
        ports.Split(',').Any(item => {
            var bounds = item.Split('-', 2);
            return !int.TryParse(bounds[0], out int first) || !int.TryParse(bounds[^1], out int last) ||
                (first <= 8294 && last >= 8294);
        });

    static uint? IPv4(string text) =>
        IPAddress.TryParse(text.Trim(), out var ip) && ip.AddressFamily == System.Net.Sockets.AddressFamily.InterNetwork
            ? System.Buffers.Binary.BinaryPrimitives.ReadUInt32BigEndian(ip.GetAddressBytes()) : null;

    bool Overlaps(string? addresses)
    {
        if (string.IsNullOrWhiteSpace(addresses)) return true;
        foreach (string raw in addresses.Split(',')) {
            string item = raw.Trim();
            if (item.Contains(':') || item.Equals("LocalSubnet6", StringComparison.OrdinalIgnoreCase)) continue;
            if (Profile == 2) return true; // LocalSubnet follows Windows routing.
            var subnet = Local.Split('/');
            uint start = IPv4(subnet[0])!.Value, end = start | ~IPv4(subnet[1])!.Value;
            var parts = item.Split(['-', '/'], 2);
            if (IPv4(parts[0]) is not uint low) return true;
            uint high = low;
            if (item.Contains('/')) {
                uint mask;
                if (int.TryParse(parts[1], out int bits) && bits is >= 0 and <= 32)
                    mask = bits == 0 ? 0 : uint.MaxValue << (32 - bits);
                else if (IPv4(parts[1]) is uint parsed) mask = parsed;
                else return true;
                low &= mask;
                high = low | ~mask;
            } else if (parts.Length == 2) {
                if (IPv4(parts[1]) is not uint last) return true;
                high = last;
            }
            if (low <= end && high >= start) return true;
        }
        return false;
    }
}
