using NAudio.Wave;
using System.Security.Cryptography;

// Private finite test signal. Never opens a system player or changes endpoint volume.
sealed class CandidatePlayer : IDisposable
{
    readonly string key = Convert.ToHexString(RandomNumberGenerator.GetBytes(32));
    readonly byte[] cover = File.ReadAllBytes("cover.png");
    readonly int[] frequencies = [220, 880, 3520];
    readonly object gate = new();
    WasapiOut? output;
    RawSourceWaveStream? stream;
    int index;

    public object Request(string action, Action<string> log)
    {
        lock (gate)
        {
            int hz = frequencies[index];
            if (action == "info")
            {
                bool playing = output?.PlaybackState == PlaybackState.Playing;
                log($"player info {index} playing={playing}");
                return new { available = true, key, playing, cover, title = $"Tono suave · {hz} Hz", artist = "GV Deck RC1 · 12 s" };
            }
            var parts = action.Split(':');
            if (parts is not ["play" or "pause" or "next" or "previous", var id] || id != key)
                return new { success = false };
            try
            {
                bool resume = output?.PlaybackState == PlaybackState.Playing;
                switch (parts[0])
                {
                    case "pause": output?.Pause(); break;
                    case "play": Play(); break;
                    default:
                        Dispose();
                        index = (index + (parts[0] == "next" ? 1 : 2)) % frequencies.Length;
                        if (resume) Play();
                        break;
                }
                log($"player {parts[0]} {index}");
                return new { success = true };
            }
            catch (Exception e) when (e is System.Runtime.InteropServices.COMException or InvalidOperationException or ArgumentException or NotSupportedException or NAudio.MmException)
            {
                log("audio unavailable " + e.GetType().Name);
                Dispose();
                return new { success = false };
            }
        }
    }

    void Play()
    {
        if (output == null || output.PlaybackState == PlaybackState.Stopped)
        {
            Dispose();
            const int rate = 48000;
            var pcm = new short[rate * 12];
            for (int i = 0; i < pcm.Length; i++)
            {
                double fade = Math.Min(1, Math.Min(i, pcm.Length - i) / 2400d);
                pcm[i] = (short)(800 * fade * Math.Sin(2 * Math.PI * frequencies[index] * i / rate));
            }
            var bytes = new byte[pcm.Length * 2];
            Buffer.BlockCopy(pcm, 0, bytes, 0, bytes.Length);
            stream = new RawSourceWaveStream(new MemoryStream(bytes), new WaveFormat(rate, 16, 1));
            output = new WasapiOut();
            output.Init(stream);
        }
        output.Play();
    }

    public void Dispose()
    {
        lock (gate)
        {
            output?.Dispose();
            stream?.Dispose();
            output = null;
            stream = null;
        }
    }
}
