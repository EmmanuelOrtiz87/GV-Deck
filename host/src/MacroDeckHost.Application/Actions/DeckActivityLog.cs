namespace MacroDeckHost.Application.Actions;

// Session only. Never retain action arguments, window titles, paths or device identifiers.
public static class DeckActivityLog
{
    private static readonly Queue<string> Recent = new();

    public static void Record(string? action, string result, long duration)
    {
        var kind = action switch
        {
            "launch-application" => "Aplicación",
            "press-key" => "Teclado",
            "open-website" => "Sitio web",
            "mute-volume" or "increase-volume" or "decrease-volume" => "Audio",
            _ => "Acción"
        };
        var state = result switch
        {
            "Succeeded" => "Completada", "Failed" => "Falló", "Accepted" => "Aceptada",
            "Cancelled" => "Cancelada", _ => "Sin completar"
        };
        lock (Recent)
        {
            if (Recent.Count >= 50) Recent.Dequeue();
            Recent.Enqueue($"{DateTime.Now:HH:mm:ss}     {kind}   ·   {state}   ·   {duration} ms");
        }
    }

    public static string[] Read()
    {
        lock (Recent) return Recent.Reverse().ToArray();
    }
}
