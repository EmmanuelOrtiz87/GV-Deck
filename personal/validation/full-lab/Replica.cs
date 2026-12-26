using System.Security.Cryptography;
using System.Text.Json;

// Values on the wire are visual data and per-session identifiers only.
record Tile(string key, string label, int x, int y, int columns, int rows, object artwork, string window = "")
{
    public int width => 1;
    public int height => 1;
    public string digest { get; } = Convert.ToHexString(RandomNumberGenerator.GetBytes(32)).ToLowerInvariant();
}
record Replica(string Start, Tile[] Entries, Dictionary<string, string> Art, object Styles)
{
    static void Check(bool ok)
    {
        if (!ok) throw new InvalidDataException("El tablero cambió. Revisá el perfil antes de compartir.");
    }
    public void Verify()
    {
        Check(Entries.Select(e => e.key).Distinct().Count() == 25);
        Check(Entries.Select(e => e.digest).Distinct().Count() == 25);
        var groups = Entries.GroupBy(e => e.key.Split('/')[1]).ToArray();
        Check(groups.Length == 2 && groups.Single(g => g.Key == Start).Count() == 15);
        var used = new HashSet<string>();
        foreach (var entry in Entries)
        {
            var visual = JsonSerializer.SerializeToElement(entry.artwork);
            var icon = visual.GetProperty("Icon").GetString()!;
            if (icon == "") Check(entry.window is "minimize" or "maximize" or "close");
            else Check(used.Add(icon) && Art.TryGetValue(icon, out var bytes) && bytes.Length <= 44000);
        }
        Check(used.Count == 22 && Entries.Where(e => e.window != "").Select(e => e.window).Distinct().Count() == 3);
    }

    public static Replica Load(string root, string studio)
    {
        using var profile = JsonDocument.Parse(File.ReadAllBytes(Directory.GetFiles(Path.Combine(root, "profiles"), "*.json").Single()));
        var board = profile.RootElement;
        Check(board.GetProperty("defaultColumns").GetInt32() == 5 && board.GetProperty("defaultRows").GetInt32() == 3);
        var folders = board.GetProperty("folders").EnumerateArray().OrderBy(f => f.GetProperty("order").GetInt32()).ToArray();
        Check(folders.Length == 2);
        var packs = Directory.GetDirectories(Path.Combine(root, "icons", "packs"));
        var art = new Dictionary<string, string>();
        var tiles = new List<Tile>();
        var ids = new HashSet<Guid>();
        string start = "";
        foreach (var f in folders)
        {
            var id = Guid.NewGuid().ToString();
            if (f.TryGetProperty("isDefault", out var isDefault) && isDefault.ValueKind == JsonValueKind.True) start = id;
            var group = f.GetProperty("name").GetString()!;
            Check(group.Length is > 0 and <= 40);
            var cells = new HashSet<(int, int)>();
            foreach (var item in f.GetProperty("widgets").EnumerateArray())
            {
                int x = item.GetProperty("positionX").GetInt32(), y = item.GetProperty("positionY").GetInt32();
                Check(x is >= 0 and < 5 && y is >= 0 and < 3 && cells.Add((x, y)) && ids.Add(item.GetProperty("id").GetGuid()));
                Check(item.GetProperty("type").GetString() == "ActionButton" && item.GetProperty("width").GetInt32() == 1 && item.GetProperty("height").GetInt32() == 1);
                using var data = JsonDocument.Parse(item.GetProperty("data").GetString()!);
                var button = data.RootElement;
                string title = button.TryGetProperty("label", out var label) ? label.GetString() ?? "" : "";
                string action = "", name = title, icon = "";
                if (button.TryGetProperty("icon", out var source) && source.ValueKind == JsonValueKind.Object)
                {
                    var reference = source.GetProperty("reference").GetGuid();
                    var pack = packs.Single(path => File.Exists(Path.Combine(path, "icons", reference.ToString(), "128.webp")));
                    var bytes = File.ReadAllBytes(Path.Combine(pack, "icons", reference.ToString(), "128.webp"));
                    Check(bytes.Length is > 12 and <= 32768 && bytes.AsSpan(8, 4).SequenceEqual("WEBP"u8));
                    using var meta = JsonDocument.Parse(File.ReadAllBytes(Path.Combine(pack, "pack.json")));
                    name = meta.RootElement.GetProperty("icons").EnumerateArray().Single(i => i.GetProperty("id").GetGuid() == reference).GetProperty("name").GetString()!;
                    icon = Guid.NewGuid().ToString();
                    art.Add(icon, Convert.ToBase64String(bytes));
                }
                else
                {
                    using var flows = JsonDocument.Parse(button.GetProperty("flows").GetString()!);
                    action = flows.RootElement[0].GetProperty("children")[0].GetProperty("actionId").GetString() switch
                    {
                        "gv-window-close" => "close",
                        "gv-window-minimize" => "minimize",
                        "gv-window-maximize" => "maximize",
                        _ => throw new InvalidDataException("Control sin icono desconocido")
                    };
                }
                Check(title.Length <= 80 && name.Length <= 80);
                tiles.Add(new Tile($"b/{id}/{Guid.NewGuid()}", $"{group} · {y + 1} × {x + 1}", x, y, 5, 3, new { Title = title, Icon = icon, ActionTitle = name }, action));
            }
            Check(cells.Count == (id == start ? 15 : 10));
        }
        Check(start != "" && tiles.Count == 25 && art.Count == 22);
        using var design = JsonDocument.Parse(File.ReadAllBytes(Directory.GetFiles(studio, "*.out").Single()));
        var style = design.RootElement;
        var all = style.GetProperty("all");
        Check(style.GetProperty("v").GetInt32() == 1 && style.EnumerateObject().All(p => p.Name is "v" or "title" or "all"));
        Check(all.EnumerateObject().All(p => p.Name is "back" or "face" or "finish" or "fit" or "relief" or "size" or "press" or "glow" or "bounce"));
        var face = all.GetProperty("face").GetString()!;
        Check(face.Length < 8000000 && face.StartsWith("data:image/jpeg;base64,", StringComparison.Ordinal));
        return new Replica(start, tiles.ToArray(), art, style.Clone());
    }
}
