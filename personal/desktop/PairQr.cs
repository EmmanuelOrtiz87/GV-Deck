using QRCoder;

internal static class PairQr
{
    public static byte[] Render(string address, string digits, DateTimeOffset expires)
    {
        // Not a navigable URL. Never ask the system camera or a web site to resolve a pairing secret.
        var text = $"GVD1|https://{address}:8294|{expires.ToUnixTimeSeconds()}|{digits}";
        return PngByteQRCodeHelper.GetQRCode(text, QRCodeGenerator.ECCLevel.M, 5);
    }
}
