#if WINDOWS
using System.Security.Cryptography;
using Windows.Graphics.Imaging;
using Windows.Media.Control;
using Windows.Storage.Streams;

// Only the current Windows media session. Never fall back to global media keys.
sealed class WindowsPlayer
{
    readonly SemaphoreSlim gate = new(1, 1);
    GlobalSystemMediaTransportControlsSessionManager? manager;
    GlobalSystemMediaTransportControlsSession? selected;
    string key = "", title = "", artist = "";
    long expires;

    static async Task<byte[]?> Cover(IRandomAccessStreamReference? thumbnail, CancellationToken ct)
    {
        if (thumbnail == null) return null;
        try
        {
            using var input = await thumbnail.OpenReadAsync().AsTask(ct);
            if (input.Size is 0 or > 8388608) return null;
            var decoder = await BitmapDecoder.CreateAsync(input).AsTask(ct);
            if ((long)decoder.PixelWidth * decoder.PixelHeight > 16000000) return null;
            var transform = new BitmapTransform { ScaledWidth = 96, ScaledHeight = 96 };
            var pixels = await decoder.GetPixelDataAsync(BitmapPixelFormat.Bgra8, BitmapAlphaMode.Straight,
                transform, ExifOrientationMode.RespectExifOrientation, ColorManagementMode.DoNotColorManage).AsTask(ct);
            using var buffer = new InMemoryRandomAccessStream();
            var encoder = await BitmapEncoder.CreateAsync(BitmapEncoder.PngEncoderId, buffer).AsTask(ct);
            encoder.SetPixelData(BitmapPixelFormat.Bgra8, BitmapAlphaMode.Straight, 96, 96, 96, 96, pixels.DetachPixelData());
            await encoder.FlushAsync().AsTask(ct);
            if (buffer.Size > 30000) return null;
            using var reader = new DataReader(buffer.GetInputStreamAt(0));
            var bytes = new byte[buffer.Size];
            await reader.LoadAsync((uint)bytes.Length).AsTask(ct);
            reader.ReadBytes(bytes);
            return bytes;
        }
        catch (Exception e) when (e is not OperationCanceledException) { return null; }
    }

    public async Task<object> Request(string action, Action<string> log, CancellationToken ct)
    {
        var denied = new { available = false, success = false };
        var parts = action.Split(':');
        if (action != "info" && parts is not ["play" or "pause" or "previous" or "next", {Length:64}]) return denied;
        if (!await gate.WaitAsync(0, ct)) return denied;
        using var timeout = CancellationTokenSource.CreateLinkedTokenSource(ct);
        timeout.CancelAfter(3500);
        var token = timeout.Token;
        try
        {
            manager ??= await GlobalSystemMediaTransportControlsSessionManager.RequestAsync().AsTask(token);
            var session = manager.GetCurrentSession();
            if (session == null) { selected = null; log("media unavailable"); return denied; }
            var meta = await session.TryGetMediaPropertiesAsync().AsTask(token);
            var state = session.GetPlaybackInfo();
            if (meta == null || state == null) return denied;
            bool same = selected == session && title == meta.Title && artist == meta.Artist;
            if (action == "info")
            {
                if (!same) key = Convert.ToHexString(RandomNumberGenerator.GetBytes(32));
                selected = session; title = meta.Title; artist = meta.Artist;
                var cover = await Cover(meta.Thumbnail, token);
                bool playing = state.PlaybackStatus == GlobalSystemMediaTransportControlsSessionPlaybackStatus.Playing;
                expires = Environment.TickCount64 + 20000;
                log($"media playing={playing} cover={cover != null}");
                return new { available = true, key, playing, title = title[..Math.Min(title.Length,160)],
                    artist = artist[..Math.Min(artist.Length,100)], cover };
            }
            if (!same || key != parts[1] || Environment.TickCount64 > expires) return denied;
            expires = -1;
            var controls = state.Controls;
            bool success = parts[0] switch
            {
                "play" when controls.IsPlayEnabled => await session.TryPlayAsync().AsTask(token),
                "pause" when controls.IsPauseEnabled => await session.TryPauseAsync().AsTask(token),
                "next" when controls.IsNextEnabled => await session.TrySkipNextAsync().AsTask(token),
                "previous" when controls.IsPreviousEnabled => await session.TrySkipPreviousAsync().AsTask(token),
                _ => false
            };
            log($"media {parts[0]} success={success}");
            return new { success };
        }
        catch (Exception e) when (!ct.IsCancellationRequested)
        {
            selected = null;
            log("media unavailable " + e.GetType().Name);
            return denied;
        }
        finally { gate.Release(); }
    }
}
#endif
