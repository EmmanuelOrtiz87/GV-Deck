internal readonly record struct ConnectionGuide(string Hint, bool CanPair)
{
    internal static ConnectionGuide Wifi(bool ready, bool configured, bool atLaunch, bool listening, string? address)
    {
        if (!ready) return new("Esperá a que el servidor local esté disponible.", false);
        if (configured != atLaunch)
            return new("Hay un cambio pendiente. Salí de GV Deck desde Ayuda y volvé a abrirlo.", false);
        if (!configured) return new("Usá Configurar Wi-Fi para habilitar el acceso desde una red privada.", false);
        if (address == null) return new("Conectá la PC y el teléfono a la misma red Wi-Fi privada.", false);
        if (!listening) return new("El puerto 8294 no está disponible para Wi-Fi. Revisá el servidor.", false);
        return new($"Dirección de la PC · {address}\nEn la misma red privada, tocá Buscar en Android. Si es la primera vez, escaneá el QR.", true);
    }

    internal static ConnectionGuide Usb(bool ready, bool busy, bool verified, string? error)
    {
        if (!ready) return new("Esperá a que el servidor local esté disponible.", false);
        if (busy) return new("Comprobando el teléfono y el túnel USB…", false);
        if (error != null) return new(error, false);
        if (!verified)
            return new("Conectá un cable de datos, desbloqueá el teléfono y autorizá la depuración USB en esta PC.", false);
        return new("Túnel verificado. Mantené el cable conectado y elegí USB en Android. Si pide vinculación, escaneá el QR.", true);
    }
}
