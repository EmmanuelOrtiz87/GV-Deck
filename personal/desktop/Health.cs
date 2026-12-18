using System.Net.Http.Json;
using System.Text.Json;

internal sealed partial class Desktop
{
    void ShowHealth()
    {
        if (api.BaseAddress == null || closing) return;
        using var dialog = Dialog("Estado, copias e historial", 635, 525);
        dialog.FormBorderStyle = FormBorderStyle.Sizable;
        var info = new Label { Dock = DockStyle.Top, Height = 132, Font = new Font("Segoe UI", 11), ForeColor = Ink };
        var list = new ListBox { Dock = DockStyle.Fill, Font = new Font("Segoe UI", 10), BackColor = Surface,
            ForeColor = Ink, BorderStyle = BorderStyle.None, IntegralHeight = false };
        var actions = new FlowLayoutPanel { Dock = DockStyle.Bottom, Height = 64, Padding = new Padding(0,12,0,0) };
        var update = ActionButton("Actualizar");
        var schedule = ActionButton("Copia diaria");
        var connect = ActionButton("Reconectar USB");
        var help = ActionButton("Guía");
        actions.Controls.AddRange([update,schedule,connect,help]);
        dialog.Controls.AddRange([list,info,actions]);
        async Task RefreshPanel()
        {
            actions.Enabled = false;
            list.Items.Clear();
            info.Text = "Consultando el servidor local…";
            try {
                var clock = System.Diagnostics.Stopwatch.StartNew();
                var items = await api.GetFromJsonAsync<string[]>("api/gv-phone/history");
                clock.Stop();
                if (dialog.IsDisposed) return;
                if (items is {Length: >0}) list.Items.AddRange(items);
                else list.Items.Add("   Todavía no hay acciones en esta sesión.");
                var settings = await api.GetFromJsonAsync<JsonElement>("api/backups/settings");
                var copies = await api.GetFromJsonAsync<JsonElement>("api/backups");
                if (dialog.IsDisposed) return;
                var last = copies.GetProperty("backups").EnumerateArray()
                    .Select(x => x.GetProperty("createdAt").GetDateTimeOffset()).DefaultIfEmpty().Max();
                string Format(DateTimeOffset stamp) => stamp == default ? "Sin registro" : stamp.ToLocalTime().ToString("g", System.Globalization.CultureInfo.CurrentCulture);
                var next = settings.TryGetProperty("nextScheduledAt", out var date) && date.ValueKind == JsonValueKind.String
                    ? Format(date.GetDateTimeOffset()) : "Sin programar";
                schedule.Enabled = settings.GetProperty("scheduleFrequency").GetString() == "off";
                connect.Enabled = usb.Enabled;
                info.Text = $"{presence.Text}   ·   {status.Text}   ·   Local {clock.ElapsedMilliseconds} ms\n\nÚltima copia     {Format(last)}     ·     Próxima     {next}\n\nActividad reciente   ·   Hasta 50 acciones de esta sesión";
            } catch (Exception ex) when (ex is HttpRequestException or JsonException or OperationCanceledException
                or KeyNotFoundException or InvalidOperationException or FormatException) {
                if (!dialog.IsDisposed) {
                    info.Text = "No se pudo consultar el estado completo. Revisá la conexión y pulsá Actualizar.";
                    schedule.Enabled = false;
                }
            } finally { if (!dialog.IsDisposed) actions.Enabled = true; }
        }
        schedule.Click += async (_,_) => {
            if (MessageBox.Show(dialog, "¿Programar una copia diaria a las 20:00 con el almacenamiento y la retención actuales? GV Deck debe estar abierto. Podés cambiarla en Configuración.",
                "Copia automática",MessageBoxButtons.YesNo, MessageBoxIcon.Question, MessageBoxDefaultButton.Button2) != DialogResult.Yes) return;
            actions.Enabled = false;
            try {
                using var response = await api.PatchAsJsonAsync("api/backups/settings", new {scheduleFrequency="daily",scheduleTimeOfDay="20:00"});
                response.EnsureSuccessStatusCode();
            } catch (Exception ex) when (ex is HttpRequestException or OperationCanceledException) {
                if (!dialog.IsDisposed) MessageBox.Show(dialog,"No se pudo confirmar el horario. Revisá Configuración.");
            }
            if (!dialog.IsDisposed) await RefreshPanel();
        };
        update.Click += async (_,_) => await RefreshPanel();
        connect.Click += (_,_) => { dialog.Close(); usb.PerformClick(); };
        help.Click += (_,_) => { dialog.Close(); ShowHelp(); };
        dialog.Shown += async (_,_) => await RefreshPanel();
        dialog.ShowDialog(this);
    }
}
