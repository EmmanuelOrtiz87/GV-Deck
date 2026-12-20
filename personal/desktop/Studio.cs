using System.Text.Json;
using Microsoft.Web.WebView2.WinForms;
using Microsoft.Web.WebView2.Core;

internal sealed partial class Desktop
{
    async Task Studio()
    {
        using var window = new Form { Text="GV Deck · Estudio visual", Icon=Icon, BackColor=Canvas,
            ClientSize=new Size(1080,680), MinimumSize=new Size(720,480), StartPosition=FormStartPosition.CenterParent };
        var web = new WebView2 { Dock=DockStyle.Fill };
        window.Controls.Add(web);
        string dir=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"GVDeck","Studio");
        Directory.CreateDirectory(dir);
        var devices=Directory.GetFiles(dir,"*.in").Where(f=>Guid.TryParseExact(Path.GetFileNameWithoutExtension(f),"N",out _))
            .OrderByDescending(File.GetLastWriteTimeUtc).ToArray();
        int device=0;
        string Read(string file) {
            if(new FileInfo(file).Length>12582912) throw new InvalidDataException();
            return File.ReadAllText(file);
        }
        void Post(object body)=>web.CoreWebView2.PostWebMessageAsJson(JsonSerializer.Serialize(body));
        using var watch=new System.Windows.Forms.Timer { Interval=2400 };
        DateTime stamp=default;
        void LoadDevice(bool refresh=false){
            stamp=devices.Length==0?default:File.GetLastWriteTimeUtc(devices[device]);
            var incoming=devices.Length==0?"{}":Read(devices[device]);
            Post(new { refresh,packet=JsonSerializer.Deserialize<JsonElement>(incoming),
                devices=devices.Select(f=>Path.GetFileName(f)[..8]).ToArray(),device,
                received=devices.Select(f=>File.GetLastWriteTime(f).ToString("dd/MM HH:mm",System.Globalization.CultureInfo.InvariantCulture)).ToArray() });
        }
        watch.Tick+=(_,_)=>{
            if(devices.Length==0 || window.IsDisposed || !File.Exists(devices[device]))return;
            try {
                if(File.GetLastWriteTimeUtc(devices[device])!=stamp)LoadDevice(true);
            }catch(Exception ex) when(ex is IOException or UnauthorizedAccessException or JsonException or InvalidDataException){
                Post(new {error="No se pudo actualizar el tablero."});
            }
        };
        window.Shown+=async (_,_)=>{
            try {
                await web.EnsureCoreWebView2Async(editor.CoreWebView2?.Environment);
                if(window.IsDisposed)return;
                var core=web.CoreWebView2;
                core.Settings.AreHostObjectsAllowed=false;
                core.Settings.AreDevToolsEnabled=false;
                const string page="https://studio.invalid/index.html";
                core.AddWebResourceRequestedFilter("*",CoreWebView2WebResourceContext.All);
                core.WebResourceRequested+=(_,e)=>{
                    bool allowed=e.Request.Uri==page && e.Request.Method=="GET";
                    var stream=allowed?typeof(Desktop).Assembly.GetManifestResourceStream("studio.html"):null;
                    e.Response=core.Environment.CreateWebResourceResponse(stream,allowed?200:404,allowed?"OK":"Not Found",
                        "Content-Type: text/html; charset=utf-8\r\nCache-Control: no-store");
                };
                core.NavigationStarting+=(_,e)=>e.Cancel=e.Uri!=page;
                core.NewWindowRequested+=(_,e)=>e.Handled=true;
                core.WebMessageReceived+=(_,e)=>{
                    try {
                        if(e.Source!=page)return;
                        using var json=JsonDocument.Parse(e.WebMessageAsJson);
                        var msg=json.RootElement;
                        string op=msg.GetProperty("op").GetString()!;
                        if(op=="ready"){LoadDevice();watch.Start();return;}
                        if(op=="classic"){ShowDesign();return;}
                        if(op=="device"){
                            int index=msg.GetProperty("index").GetInt32();
                            if(index>=0 && index<devices.Length){device=index;LoadDevice();}
                            return;
                        }
                        if(op=="import"){
                            using var dialog=new OpenFileDialog {Filter="Diseño GV Deck|*.gvstyle"};
                            if(dialog.ShowDialog(window)==DialogResult.OK)
                                Post(new { imported=JsonSerializer.Deserialize<JsonElement>(Read(dialog.FileName)) });
                            return;
                        }
                        if(op!="export" && op!="publish")return;
                        var data=msg.GetProperty("data");
                        if(data.ValueKind!=JsonValueKind.Object || data.GetRawText().Length>8500000)throw new InvalidDataException();
                        string file;
                        if(op=="export"){
                            using var dialog=new SaveFileDialog {Filter="Diseño GV Deck|*.gvstyle",FileName="Panel.gvstyle",InitialDirectory=dir,RestoreDirectory=true};
                            if(dialog.ShowDialog(window)!=DialogResult.OK)return;
                            file=dialog.FileName;
                        }else{
                            if(devices.Length==0){Post(new { error="Primero enviá el tablero desde el móvil y reabrí el Estudio." });return;}
                            file=Path.ChangeExtension(devices[device],".out");
                        }
                        string tmp=file+"."+Guid.NewGuid().ToString("N")+".tmp";
                        try { File.WriteAllText(tmp,data.GetRawText()); File.Move(tmp,file,true); }
                        finally { File.Delete(tmp); }
                        Post(new { done=op });
                    } catch(Exception ex) when(ex is IOException or UnauthorizedAccessException or JsonException or InvalidDataException or InvalidOperationException or KeyNotFoundException){
                        Post(new { error="No se pudo leer o guardar el diseño. Revisá el archivo y los permisos." });
                    }
                };
                core.Navigate(page);
            } catch(Exception ex){
                MessageBox.Show(window,"No se pudo iniciar el Estudio. "+ex.Message);window.Close();
            }
        };
        window.ShowDialog(this);
        await Task.CompletedTask;
    }
}
