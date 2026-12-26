using System.Reflection.PortableExecutable;

internal static class ApplicationDrop
{
    internal static bool IsLocalExecutable(string path)
    {
        if (path.Length < 7 || !char.IsAsciiLetter(path[0]) || path[1] != ':' || path[2] != '\\'
            || path.AsSpan(2).Contains(':') || !path.EndsWith(".exe", StringComparison.OrdinalIgnoreCase)
            || path.Any(c => char.IsControl(c) || char.GetUnicodeCategory(c) == System.Globalization.UnicodeCategory.Format))
            return false;
        try {
            if (Path.GetFullPath(path) != path || new DriveInfo(path[..3]).DriveType != DriveType.Fixed)
                return false;
            var file = new FileInfo(path);
            for (var parent = file.Directory; parent != null; parent = parent.Parent)
                if ((parent.Attributes & FileAttributes.ReparsePoint) != 0) return false;
            if (!file.Exists || (file.Attributes & FileAttributes.ReparsePoint) != 0) return false;
            using var stream = file.OpenRead();
            using var image = new PEReader(stream);
            var headers = image.PEHeaders;
            return headers.PEHeader != null && !headers.IsDll
                && (headers.CoffHeader.Characteristics & Characteristics.ExecutableImage) != 0;
        } catch (Exception ex) when (ex is IOException or UnauthorizedAccessException or BadImageFormatException
            or ArgumentException or NotSupportedException) {
            return false;
        }
    }
}
