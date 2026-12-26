using Microsoft.Web.WebView2.WinForms;
using Microsoft.Web.WebView2.Core;
using System.Text.Json;
internal sealed partial class Desktop : Form
{
	readonly WebView2 editor = new() { Dock = DockStyle.Fill };
	bool closing => Disposing;
	static Color Ink => Color.Black;
	static Color Muted => Color.Gray;
	static Color Surface => Color.White;
	static Color Cyan => Color.Blue;
	static Button ActionButton(string name, bool primary = false) => new() { Text = name };
	static Label Line(string text, float size, Color color) => new() { Text = text };
	static int step;
	static string NameForTest => step < 2 ? "notepad" : "where";
	static string TestPath => Path.Combine(Environment.SystemDirectory, NameForTest + ".exe");
	static Form Dialog(string title, int w, int h)
	{
		var form = new Form { Opacity = 0, ShowInTaskbar = false, ClientSize = new Size(w, h) };
		form.Shown += (_, _) => form.BeginInvoke(() =>
		{
			var layout = (TableLayoutPanel)form.Controls[0];
			var icon = (PictureBox)layout.GetControlFromPosition(0, 0)!;
			if ((icon.Image != null) != (step < 2) || layout.GetControlFromPosition(1, 0)!.Text != NameForTest ||
			  !layout.GetControlFromPosition(0, 1)!.Text.Contains("Fila 2, columna 3")) throw new InvalidOperationException("preview");
			Console.WriteLine("OK icon, label and destination");
			form.DialogResult = step % 2 == 0 ? DialogResult.Cancel : DialogResult.OK;
		});
		return form;
	}
	[STAThread]
	static void Main()
	{
		Application.SetUnhandledExceptionMode(UnhandledExceptionMode.ThrowException);
		using var panel = new Desktop { Opacity = 0, ShowInTaskbar = false };
		panel.Controls.Add(panel.editor);
		panel.Shown += async (_, _) => await panel.Test();
		using var timer = new System.Windows.Forms.Timer { Interval = 30000, Enabled = true };
		timer.Tick += (_, _) => Environment.Exit(2);
		Application.Run(panel);
	}
	async Task Test()
	{

		await editor.EnsureCoreWebView2Async(await CoreWebView2Environment.CreateAsync(null, Directory.CreateTempSubdirectory("gv-drop-").FullName));
		var web = editor.CoreWebView2;
		web.WebMessageReceived += async (_, e) =>
		{
			if (e.WebMessageAsJson.StartsWith("\"gv-drop:", StringComparison.Ordinal))
			{
				if (e.AdditionalObjects.Count != 1 || ((CoreWebView2File)e.AdditionalObjects[0]).Path != TestPath) throw new InvalidOperationException("path");
				Console.WriteLine("OK real file via WebView2");
				ReceiveApplicationDrop(e, editor.Source);
			}
			else
			{
				using var json = JsonDocument.Parse(e.WebMessageAsJson);
				if (json.RootElement.GetProperty("path").GetString() != (step % 2 == 0 ? null : TestPath)) throw new InvalidOperationException("reply");
				Console.WriteLine("OK " + (step % 2 == 0 ? "cancel" : "confirm"));
				if (++step == 4) Close(); else await Drag();
			}
		};
		async Task Drag()
		{
			var data = new { items = Array.Empty<object>(), files = new[] { TestPath }, dragOperationsMask = 1 };
			foreach (var type in new[] { "dragEnter", "dragOver", "drop" })
				await web.CallDevToolsProtocolMethodAsync("Input.dispatchDragEvent", JsonSerializer.Serialize(new { type, x = 40, y = 40, data }));
		}
		web.NavigationCompleted += async (_, _) => await Drag();
		web.NavigateToString("""
            <html><body>GV Deck
            <script>
            window.ondragover=e=>e.preventDefault();
            window.ondrop=e=>{
              e.preventDefault();
              chrome.webview.postMessageWithAdditionalObjects("gv-drop:abcde012-1234-1234-1234-123456789012:3:2",[e.dataTransfer.files[0]]);
            };
            chrome.webview.addEventListener("message",e=>chrome.webview.postMessage(e.data));
            </script></body></html>
            """);
	}
}
