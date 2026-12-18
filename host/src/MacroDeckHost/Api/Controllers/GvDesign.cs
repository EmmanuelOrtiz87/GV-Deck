namespace MacroDeckHost.Api.Controllers;

internal static class GvDesign
{
    internal static int? Parse(string value)
    {
        if (value.Length is < 1 or > 3 || value.Any(c => !char.IsAsciiDigit(c))) return null;
        int code = int.Parse(value, System.Globalization.CultureInfo.InvariantCulture);
        return code < 400 && (code / 10 % 10 is 0 or >= 3 and <= 6) && code % 10 <= 2 ? code : null;
    }

    internal static int? Read()
    {
        try
        {
            string path = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "GVDeck", "design.v1");
            using var file = File.OpenRead(path);
            if (file.Length is < 1 or > 3) return null;
            Span<byte> bytes = stackalloc byte[(int)file.Length];
            file.ReadExactly(bytes);
            return Parse(System.Text.Encoding.ASCII.GetString(bytes));
        }
        catch (Exception e) when (e is IOException or UnauthorizedAccessException) { return null; }
    }
}
