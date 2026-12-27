using System.Net;

internal static class FirewallChecks
{
    internal static void Run()
    {
        const string path = @"C:\Program Files\GV Deck\host\GVDeckHost.exe";
        static WifiFirewall Plan(string ip, int prefix, int category) =>
            WifiFirewall.Plan(path, IPAddress.Parse(ip), prefix, category);
        static void Reject(string ip, int prefix, int category)
        {
            try { Plan(ip, prefix, category); }
            catch (InvalidOperationException) { return; }
            throw new InvalidOperationException("Unsafe network accepted");
        }
        var home = Plan("192.168.42.3", 24, 0);
        var trusted = Plan("10.20.15.7", 16, 1);
        var args = home.Arguments();
        if (home != Plan("192.168.42.250", 24, 0) || home == Plan("192.168.43.3", 24, 0) ||
            home.Local != "192.168.42.0/255.255.255.0" || home.Remote != home.Local ||
            Plan("172.31.0.201", 26, 0).Remote != "172.31.0.192/255.255.255.192" ||
            trusted != Plan("192.168.55.2", 24, 1) || trusted.Remote != "LocalSubnet" ||
            !trusted.Arguments().Contains("profile=private") ||
            !new[] { "dir=in", "protocol=TCP", "localport=8294", "profile=public", "edge=no",
                "program=" + path, "interfacetype=wireless", "localip=" + home.Local,
                "remoteip=" + home.Remote }.All(args.Contains))
            throw new InvalidOperationException("Incorrect DHCP scope");
        if (!home.Matches(path, 4, home.Local, home.Remote, "Wireless", "8294") ||
            home.Matches("old.exe", 4, home.Local, home.Remote, "Wireless", "8294") ||
            home.Matches(path, 4, home.Local, "192.168.42.8", "Wireless", "8294") ||
            home.Matches(path, 4, "*", home.Remote, "Wireless", "8294") ||
            home.Matches(path, 2, home.Local, home.Remote, "Wireless", "8294") ||
            home.Matches(path, 4, home.Local, home.Remote, "All", "8294") ||
            home.Matches(path, 4, home.Local, home.Remote, "Wireless", "8293"))
            throw new InvalidOperationException("Incorrect rule match");
        Reject("172.32.0.2", 24, 0);
        Reject("169.254.10.5", 24, 1);
        Reject("::1", 24, 1);
        Reject("10.1.2.3", 23, 0);
        Reject("10.1.2.3", 32, 0);
        Reject("10.1.2.3", 24, 2);
        Reject("10.1.2.3", 24, -1);
        Console.WriteLine("OK firewall DHCP, profiles, scope and matching");
    }
}
