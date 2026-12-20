using QRCoder;

internal static class PairQr
{
    public static byte[] Render(string address, string digits, DateTimeOffset expires, byte[]? certificate = null)
    {
        // Not a navigable URL. Never ask the system camera or a web site to resolve a pairing secret.
        var text = $"GVD1|https://{address}:8294|{expires.ToUnixTimeSeconds()}|{digits}";
        if (certificate != null) {
            var fingerprint = System.Convert.ToBase64String(System.Security.Cryptography.SHA256.HashData(certificate));
            var kind = address == "127.0.0.1" ? "GVUSB" : "GVD2";
            text = $"{kind}|https://{address}:8294|{expires.ToUnixTimeSeconds()}|{digits}|{fingerprint}";
        }
        return PngByteQRCodeHelper.GetQRCode(text, QRCodeGenerator.ECCLevel.M, 5);
    }
}
