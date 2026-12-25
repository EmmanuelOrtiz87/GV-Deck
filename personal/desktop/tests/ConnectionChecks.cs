internal static class ConnectionChecks
{
    internal static void Run()
    {
        static void Check(ConnectionGuide result, bool pair, string expected)
        {
            if (result.CanPair != pair || !result.Hint.Contains(expected, StringComparison.Ordinal))
                throw new InvalidOperationException($"Expected {expected}, got {result}");
        }
        const string ip = "192.168.42.10";
        Check(ConnectionGuide.Wifi(true, true, true, true, ip), true, ip);
        Check(ConnectionGuide.Wifi(false, true, true, true, ip), false, "servidor");
        Check(ConnectionGuide.Wifi(true, false, false, true, ip), false, "Configurar");
        Check(ConnectionGuide.Wifi(true, true, false, false, ip), false, "pendiente");
        Check(ConnectionGuide.Wifi(true, false, true, true, ip), false, "pendiente");
        Check(ConnectionGuide.Wifi(true, true, true, false, ip), false, "8294");
        Check(ConnectionGuide.Wifi(true, true, true, true, null), false, "misma red");
        Check(ConnectionGuide.Usb(false, false, true, null), false, "servidor");
        Check(ConnectionGuide.Usb(true, true, true, null), false, "Comprobando");
        Check(ConnectionGuide.Usb(true, false, true, "Puerto ocupado"), false, "Puerto ocupado");
        Check(ConnectionGuide.Usb(true, false, false, null), false, "cable de datos");
        Check(ConnectionGuide.Usb(true, false, true, null), true, "Túnel verificado");
        Console.WriteLine("OK connection guide (12 states)");
    }
}
