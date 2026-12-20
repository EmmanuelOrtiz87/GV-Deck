using System.Globalization;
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

internal sealed class ViewerApp : Application
{
    [STAThread]
    public static int Main(string[] args)
    {
        if (args is ["--check", var file])
        {
            using var profile = File.OpenRead(file);
            var sheets = Sheet.Parse(profile);
            Console.WriteLine(FormattableString.Invariant($"{sheets.Count} / {sheets.Sum(s=>s.Labels.Count)}"));
            return 0;
        }
        return AppBuilder.Configure<ViewerApp>().UsePlatformDetect().StartWithClassicDesktopLifetime(args);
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
            var window = new Window { Title="GV Deck",Width=950,Height=540,MinWidth=560,MinHeight=360,
                Background=Brush.Parse("#101223") };
            var layout = new DockPanel { Margin=new Thickness(24) };
            var bar = new StackPanel { Orientation=Orientation.Horizontal,Spacing=18,Margin=new Thickness(0,0,0,18) };
            var open = new Button { Content=T("Abrir perfil","Open profile","Abrir perfil") };
            var tabs = new ComboBox { MinWidth=145,MaxWidth=240 };
            bar.Children.Add(new TextBlock { Text="GV Deck", FontSize=24, FontWeight=FontWeight.Bold,
                VerticalAlignment=VerticalAlignment.Center });
            bar.Children.Add(open);
            bar.Children.Add(tabs);
            DockPanel.SetDock(bar,Dock.Top);
            layout.Children.Add(bar);
            var hint = new TextBlock { Text=T("Vista local de solo lectura","Local read-only preview","Prévia local somente leitura"),
                VerticalAlignment=VerticalAlignment.Center,HorizontalAlignment=HorizontalAlignment.Center };
            var area = new Border { Child=hint };
            layout.Children.Add(area);
            List<Sheet> pages = [];
            tabs.SelectionChanged += (_,_) =>
            {
                if (tabs.SelectedIndex < 0 || tabs.SelectedIndex >= pages.Count) return;
                var page = pages[tabs.SelectedIndex];
                var grid = new UniformGrid { Columns=page.Columns,Rows=page.Rows };
                for (int i=0;i<page.Columns*page.Rows;i++)
                {
                    page.Labels.TryGetValue(i,out var text);
                    grid.Children.Add(new Border { Margin=new Thickness(5),CornerRadius=new CornerRadius(14),
                        Background=Brush.Parse(text==null?"#171A31":"#302B53"),BorderThickness=new Thickness(1,1,1,5),
                        BorderBrush=Brush.Parse(text==null?"#23263F":"#544D79"),
                        Child=new TextBlock { Text=text??"",Margin=new Thickness(8),FontSize=16,
                            TextAlignment=TextAlignment.Center,TextWrapping=TextWrapping.Wrap,MaxLines=3,
                            TextTrimming=TextTrimming.CharacterEllipsis, VerticalAlignment=VerticalAlignment.Center } });
                }
                area.Child=grid;
            };
            open.Click += async (_,_) =>
            {
                var files=await window.StorageProvider.OpenFilePickerAsync(new FilePickerOpenOptions {
                    AllowMultiple=false, FileTypeFilter=[new FilePickerFileType("GV Deck") { Patterns=["*.json"] }] });
                if (files.Count==0) return;
                try
                {
                    await using var source=await files[0].OpenReadAsync();
                    pages=Sheet.Parse(source);
                    tabs.SelectedIndex=-1;
                    tabs.ItemsSource=pages.Select(x=>x.Name).ToArray();
                    tabs.SelectedIndex=0;
                }
                catch (Exception ex) when (ex is IOException or JsonException or InvalidDataException or
                    InvalidOperationException or KeyNotFoundException or UnauthorizedAccessException or FormatException)
                {
                    tabs.ItemsSource=null;
                    hint.Text=T("Revisá el archivo de perfil","Check the profile file","Verifique o arquivo de perfil");
                    area.Child=hint;
                }
            };
            window.Content=layout;
            desktop.MainWindow=window;
        }
        base.OnFrameworkInitializationCompleted();
    }
}
