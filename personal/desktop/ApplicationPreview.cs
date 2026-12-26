using System.Text.Json;
using Microsoft.Web.WebView2.Core;

internal sealed partial class Desktop
{
    void ReceiveApplicationDrop(CoreWebView2WebMessageReceivedEventArgs message, Uri source)
    {
        if (!message.WebMessageAsJson.StartsWith("\"gv-drop:", StringComparison.Ordinal)) return;
        var parts = message.TryGetWebMessageAsString().Split(':');
        if (parts.Length != 4 || !Guid.TryParseExact(parts[1], "D", out var id)
            || !int.TryParse(parts[2], out var col) || !int.TryParse(parts[3], out var row)
            || row < 1 || col < 1) return;
        var objects = message.AdditionalObjects;
        var path = objects.Count == 1 && objects[0] is CoreWebView2File file ? file.Path : "";
        // A modal loop inside a WebView2 callback would block the browser message pump.
        BeginInvoke(() => {
            if (closing || IsDisposed || editor.Source != source) return;
            string? accepted = null;
            if (!ApplicationDrop.IsLocalExecutable(path)) {
                MessageBox.Show(this, "Elegí un archivo .exe válido de un disco local.", "GV Deck");
            } else if (ConfirmApplication(path, col, row)) {
                if (ApplicationDrop.IsLocalExecutable(path)) accepted = path;
                else MessageBox.Show(this, "El archivo ya no está disponible.", "GV Deck");
            }
            if (!closing && !IsDisposed && editor.Source == source)
                editor.CoreWebView2.PostWebMessageAsJson(JsonSerializer.Serialize(new { gvDrop = id, path = accepted }));
        });
    }

    static Bitmap? PreviewIcon(string path)
    {
        try {
            using var icon = Icon.ExtractIcon(path, 0, 48);
            return icon?.ToBitmap();
        } catch (Exception ex) when (ex is IOException or ArgumentException or UnauthorizedAccessException
            or System.ComponentModel.Win32Exception or System.Runtime.InteropServices.ExternalException) {
            return null; // The preview and the saved button can both use the label alone.
        }
    }

    bool ConfirmApplication(string path, int col, int row)
    {
        using var dialog = Dialog("Crear botón", 510, 305);
        using var bitmap = PreviewIcon(path);
        var layout = new TableLayoutPanel { Dock = DockStyle.Fill, ColumnCount = 2, RowCount = 5 };
        layout.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute, 65));
        layout.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100));
        foreach (var height in new[] { 58, 34, 68, 38, 54 })
            layout.RowStyles.Add(new RowStyle(SizeType.Absolute, height));
        layout.Controls.Add(new PictureBox { Image = bitmap, Dock = DockStyle.Fill,
            SizeMode = PictureBoxSizeMode.Zoom, AccessibleName = "Icono de la aplicación" }, 0, 0);
        var name = Line(Path.GetFileNameWithoutExtension(path), 15, Ink);
        name.UseMnemonic = false;
        layout.Controls.Add(name, 1, 0);
        var target = Line($"Iniciar o enfocar  ·  Fila {row}, columna {col}", 11, Cyan);
        layout.Controls.Add(target, 0, 1);
        layout.SetColumnSpan(target, 2);
        var location = new TextBox { Text = path, ReadOnly = true, Multiline = true, Dock = DockStyle.Fill,
            BackColor = Surface, ForeColor = Ink, BorderStyle = BorderStyle.None,
            ScrollBars = ScrollBars.Vertical, AccessibleName = "Ruta del programa" };
        layout.Controls.Add(location, 0, 2);
        layout.SetColumnSpan(location, 2);
        var hint = Line(bitmap == null ? "Sin vista previa del icono. Podés personalizarlo después."
            : "Guardar el botón no abre el programa.", 9, Muted);
        layout.Controls.Add(hint, 0, 3);
        layout.SetColumnSpan(hint, 2);
        var buttons = new FlowLayoutPanel { FlowDirection = FlowDirection.RightToLeft, Dock = DockStyle.Fill };
        var cancel = ActionButton("Cancelar");
        var save = ActionButton("Crear botón", true);
        cancel.DialogResult = DialogResult.Cancel;
        save.DialogResult = DialogResult.OK;
        buttons.Controls.AddRange([save, cancel]);
        layout.Controls.Add(buttons, 0, 4);
        layout.SetColumnSpan(buttons, 2);
        dialog.Controls.Add(layout);
        dialog.CancelButton = cancel;
        dialog.Shown += (_, _) => cancel.Focus();
        return dialog.ShowDialog(this) == DialogResult.OK;
    }
}
