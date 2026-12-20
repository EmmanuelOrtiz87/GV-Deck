using System.Globalization;
using System.Text.Json.Nodes;
using Avalonia.Threading;
using System.Text.Json;
using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.Primitives;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Platform.Storage;
using Avalonia.Themes.Fluent;
using Avalonia.Styling;

namespace GentleVanguard.Viewer;

internal sealed record Sheet(string Name, int Columns, int Rows, Dictionary<int,string> Labels)
{
    private static int Size(JsonElement data, string key, int fallback) =>
        data.TryGetProperty(key, out var value) && value.ValueKind == JsonValueKind.Number &&
        value.TryGetInt32(out int n) && n is > 0 and <= 32 ? n : fallback;

    private static string Caption(JsonElement widget)
    {
        var kind = widget.GetProperty("type").GetString() ?? "—";
        if (!widget.TryGetProperty("data", out var raw) || raw.ValueKind != JsonValueKind.String)
            return kind;
        using var doc = JsonDocument.Parse(raw.GetString()!);
        var root = doc.RootElement;
        if (root.ValueKind != JsonValueKind.Object) return kind;
        if (root.TryGetProperty("label",out var label) && label.ValueKind == JsonValueKind.String &&
            !string.IsNullOrWhiteSpace(label.GetString())) return label.GetString()!;
        if (!root.TryGetProperty("flows",out var flows) || flows.ValueKind != JsonValueKind.String)
            return kind;
        using var flow = JsonDocument.Parse(flows.GetString()!);
        foreach (var trigger in flow.RootElement.EnumerateArray())
            if (trigger.TryGetProperty("children", out var actions))
                foreach (var action in actions.EnumerateArray())
                    if (action.TryGetProperty("actionId", out var id))
                        return id.GetString()?.Replace('-', ' ') ?? kind;
        return kind;
    }

    public static List<Sheet> Parse(Stream stream)
    {
        if (!stream.CanSeek || stream.Length > 16 * 1024 * 1024) throw new InvalidDataException();
        using var document = JsonDocument.Parse(stream);
        var root = document.RootElement;
        var pages = new List<Sheet>();
        foreach (var folder in root.GetProperty("folders").EnumerateArray())
        {
            if (pages.Count >= 128) throw new InvalidDataException();
            int cols = Size(folder, "cols", Size(root,"defaultColumns",5));
            int rows = Size(folder, "rows", Size(root,"defaultRows",3));
            var labels = new Dictionary<int,string>();
            foreach (var widget in folder.GetProperty("widgets").EnumerateArray())
            {
                int x = widget.GetProperty("positionX").GetInt32();
                int y = widget.GetProperty("positionY").GetInt32();
                if (x < 0 || y < 0 || x >= cols || y >= rows || !labels.TryAdd(y*cols+x, Caption(widget)))
                    throw new InvalidDataException();
            }
            pages.Add(new Sheet(folder.GetProperty("name").GetString() ?? "—",cols,rows,labels));
        }
        return pages.Count > 0 ? pages : throw new InvalidDataException();
    }
}

internal sealed class Profile
{
    private readonly JsonNode root;
    public List<Sheet> Pages { get; }
    public Profile(Stream stream)
    {
        Pages = Sheet.Parse(stream);
        stream.Position = 0;
        root = JsonNode.Parse(stream) ?? throw new InvalidDataException();
    }

    public void Swap(int index, int from, int to)
    {
        var page = Pages[index];
        int size = page.Columns * page.Rows;
        if (from < 0 || from >= size || to < 0 || to >= size || !page.Labels.TryGetValue(from,out var caption))
            throw new InvalidDataException();
        if (from == to) return;
        var widgets = root["folders"]![index]!["widgets"]!.AsArray();
        foreach (var entry in widgets)
        {
            int position = entry!["positionY"]!.GetValue<int>() * page.Columns + entry["positionX"]!.GetValue<int>();
            if (position != from && position != to) continue;
            int destination = position == from ? to : from;
            entry["positionX"] = destination % page.Columns;
            entry["positionY"] = destination / page.Columns;
        }
        if (page.Labels.TryGetValue(to, out var other)) page.Labels[from] = other;
        else page.Labels.Remove(from);
        page.Labels[to] = caption;
    }

    public void SaveCopy(string path)
    {
        byte[] data = JsonSerializer.SerializeToUtf8Bytes(root);
        using var check = new MemoryStream(data);
        Sheet.Parse(check);
        var options = new FileStreamOptions { Mode = FileMode.CreateNew, Access = FileAccess.Write };
        if (!OperatingSystem.IsWindows()) options.UnixCreateMode = UnixFileMode.UserRead | UnixFileMode.UserWrite;
        using var file = new FileStream(path, options);
        file.Write(data);
    }
}

internal sealed class ViewerApp : Application
{
    [STAThread]
    public static int Main(string[] args)
    {
        if (args.Length > 0 && args[0] is "--check" or "--swap")
        {
            try { return RunCommand(args); }
            catch (Exception ex) when (ex is IOException or UnauthorizedAccessException or InvalidDataException or
                JsonException or KeyNotFoundException or ArgumentException or FormatException or InvalidOperationException or OverflowException)
            {
                Console.Error.WriteLine("Check the input, positions and destination. Use a new file.");
                return 1;
            }
        }
        return AppBuilder.Configure<ViewerApp>().UsePlatformDetect().StartWithClassicDesktopLifetime(args);
    }

    private static int RunCommand(string[] args)
    {
        if (args is ["--check", var file])
        {
            using var profile = File.OpenRead(file);
            var sheets = Sheet.Parse(profile);
            Console.WriteLine(FormattableString.Invariant($"{sheets.Count} / {sheets.Sum(s=>s.Labels.Count)}"));
            return 0;
        }
        if (args is ["--swap", var source, var output, var folder, var start, var end])
        {
            using var input = File.OpenRead(source);
            var profile = new Profile(input);
            profile.Swap(int.Parse(folder, CultureInfo.InvariantCulture), int.Parse(start, CultureInfo.InvariantCulture),
                int.Parse(end, CultureInfo.InvariantCulture));
            profile.SaveCopy(output);
            return 0;
        }
        return 2;
    }

    public override void Initialize()
    {
        RequestedThemeVariant = ThemeVariant.Dark;
        Styles.Add(new FluentTheme());
    }

    private static string T(string es,string en,string pt) =>
        CultureInfo.CurrentUICulture.TwoLetterISOLanguageName switch { "es"=>es,"pt"=>pt,_=>en };

    public override void OnFrameworkInitializationCompleted()
    {
        if (ApplicationLifetime is Avalonia.Controls.ApplicationLifetimes.IClassicDesktopStyleApplicationLifetime desktop)
        {
            var window = new Window { Title="GV Deck · Layout",Width=950,Height=540,MinWidth=560,MinHeight=360,
                Background=Brush.Parse("#101223") };
            var layout = new DockPanel { Margin=new Thickness(24) };
            var bar = new WrapPanel { Orientation=Orientation.Horizontal,Margin=new Thickness(0,0,0,18) };
            var open = new Button { Content=T("Abrir perfil","Open profile","Abrir perfil") };
            var tabs = new ComboBox { MinWidth=145,MaxWidth=240 };
            bar.Children.Add(new TextBlock { Text="GV Deck", FontSize=24, FontWeight=FontWeight.Bold,
                VerticalAlignment=VerticalAlignment.Center });
            bar.Children.Add(open);
            bar.Children.Add(tabs);
            var save = new Button { Content=T("Guardar copia","Save copy","Salvar cópia"),IsEnabled=false };
            var undo = new Button { Content=T("Deshacer","Undo","Desfazer"),IsEnabled=false };
            bar.Children.Add(undo);
            bar.Children.Add(save);
            foreach (var item in bar.Children) item.Margin=new Thickness(0,4,12,4);
            DockPanel.SetDock(bar,Dock.Top);
            layout.Children.Add(bar);
            var hint = new TextBlock { Text=T("Abrí un perfil para organizar las teclas","Open a profile to arrange keys","Abra um perfil para organizar as teclas"),
                VerticalAlignment=VerticalAlignment.Center,HorizontalAlignment=HorizontalAlignment.Center };
            var area = new Border();
            DockPanel.SetDock(hint,Dock.Bottom);
            hint.Margin=new Thickness(0,12,0,0);
            layout.Children.Add(hint);
            layout.Children.Add(area);
            Profile? profile = null;
            var history = new Stack<(int Folder, int From, int To)>();
            int selected = -1;
            List<Sheet> pages = [];
            void Draw()
            {
                if (tabs.SelectedIndex < 0 || tabs.SelectedIndex >= pages.Count) return;
                var page = pages[tabs.SelectedIndex];
                hint.Text=selected>=0 ? T("Elegí el destino","Select destination","Escolha o destino") :
                    T("Elegí una tecla para moverla","Select a key to move","Escolha uma tecla para mover") +
                    $"   ·   {page.Rows} × {page.Columns}   ·   {page.Labels.Count} / {page.Columns * page.Rows}";
                undo.IsEnabled=history.Count>0;
                open.IsEnabled=history.Count==0;
                var grid = new UniformGrid { Columns=page.Columns,Rows=page.Rows };
                for (int i=0;i<page.Columns*page.Rows;i++)
                {
                    page.Labels.TryGetValue(i,out var text);
                    int cell = i;
                    var key = new Button { Margin=new Thickness(5),CornerRadius=new CornerRadius(14),
                        IsEnabled=text!=null || selected>=0, HorizontalAlignment=HorizontalAlignment.Stretch,
                        VerticalAlignment=VerticalAlignment.Stretch,HorizontalContentAlignment=HorizontalAlignment.Center,
                        Background=Brush.Parse(text==null?"#171A31":"#302B53"),BorderThickness=new Thickness(1,1,1,5),
                        BorderBrush=Brush.Parse(selected==i?"#65F7EE":text==null?"#23263F":"#544D79"),
                        Content=new TextBlock { Text=text??"＋",Margin=new Thickness(8),FontSize=16,
                            TextAlignment=TextAlignment.Center,TextWrapping=TextWrapping.Wrap,MaxLines=3,
                            TextTrimming=TextTrimming.CharacterEllipsis, VerticalAlignment=VerticalAlignment.Center } };
                    key.Click += (_,_) => {
                        if (profile == null) return;
                        if (selected < 0) selected=cell;
                        else {
                            if (selected!=cell) {
                                profile.Swap(tabs.SelectedIndex, selected, cell);
                                history.Push((tabs.SelectedIndex,cell,selected));
                            }
                            selected=-1;
                        }
                        Draw();
                    };
                    grid.Children.Add(key);
                }
                area.Child=grid;
            }
            tabs.SelectionChanged += (_,_) => { selected=-1; Draw(); };
            undo.Click += (_,_) => {
                if (profile == null || !history.TryPop(out var action)) return;
                profile.Swap(action.Folder,action.From,action.To);
                selected=-1;
                tabs.SelectedIndex=action.Folder;
                Draw();
            };
            save.Click += async (_,_) => {
                if (profile==null) return;
                var target=await window.StorageProvider.SaveFilePickerAsync(new FilePickerSaveOptions {
                    SuggestedFileName="deck-copy.json",DefaultExtension="json" });
                if (target==null) return;
                try {
                    profile.SaveCopy(target.TryGetLocalPath() ?? throw new IOException());
                    hint.Text=T("Copia guardada","Copy saved","Cópia salva");
                    history.Clear();
                    undo.IsEnabled=false;
                    open.IsEnabled=true;
                } catch(Exception ex) when(ex is IOException or InvalidDataException or UnauthorizedAccessException) {
                    hint.Text=T("Elegí un archivo local nuevo","Choose a new local file","Escolha um novo arquivo local");
                }
            };
            void LoadProfile(Stream stream) {
                profile=new Profile(stream);
                pages=profile.Pages;
                history.Clear();
                selected=-1;
                tabs.SelectedIndex=-1;
                tabs.ItemsSource=pages.Select(x=>x.Name).ToArray();
                tabs.SelectedIndex=0;
                save.IsEnabled=true;
                Draw();
            }
            if (desktop.Args is ["--demo"]) {
                using var demo = new MemoryStream(System.Text.Encoding.UTF8.GetBytes(
                    """{"folders":[{"name":"Demo","widgets":[{"type":"Audio","positionX":0,"positionY":0},{"type":"Video","positionX":1,"positionY":0}]}]}"""));
                LoadProfile(demo);
                var timer = new DispatcherTimer { Interval=TimeSpan.FromSeconds(3) };
                timer.Tick += (_,_) => { timer.Stop(); window.Close(); };
                window.Opened += (_,_) => timer.Start();
            }
            open.Click += async (_,_) =>
            {
                var files=await window.StorageProvider.OpenFilePickerAsync(new FilePickerOpenOptions {
                    AllowMultiple=false, FileTypeFilter=[new FilePickerFileType("GV Deck") { Patterns=["*.json"] }] });
                if (files.Count==0) return;
                try
                {
                    await using var source=await files[0].OpenReadAsync();
                    LoadProfile(source);
                }
                catch (Exception ex) when (ex is IOException or JsonException or InvalidDataException or
                    InvalidOperationException or KeyNotFoundException or UnauthorizedAccessException or FormatException)
                {

                    hint.Text=T("Revisá el archivo de perfil","Check the profile file","Verifique o arquivo de perfil");

                }
            };
            window.Content=layout;
            desktop.MainWindow=window;
        }
        base.OnFrameworkInitializationCompleted();
    }
}
