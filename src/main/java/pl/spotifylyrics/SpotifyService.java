package pl.spotifylyrics;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class SpotifyService {
    public static volatile Track track;
    public static volatile String status = "Szukam aplikacji Spotify...";
    private static ExecutorService lyricsExec;
    private static final AtomicInteger texId = new AtomicInteger();

    private SpotifyService() {}

    public static void start() {
        ScheduledExecutorService exec = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "SpotifyLyrics-Poller");
            t.setDaemon(true);
            return t;
        });
        lyricsExec = Executors.newFixedThreadPool(3, r -> {
            Thread t = new Thread(r, "SpotifyLyrics-Worker");
            t.setDaemon(true);
            return t;
        });
        exec.scheduleWithFixedDelay(() -> {
            try {
                poll();
            } catch (Throwable e) {
                status = "Błąd: " + e.getMessage();
            }
        }, 1L, 1L, TimeUnit.SECONDS);
    }

    public static void resync() {
        Track t = track;
        if (t != null) {
            t.progressMs = 0L;
            t.pollNanos = System.nanoTime();
        }
    }

    private static void poll() {
        if (!Config.get().enabled) return;
        if (!WindowTitle.supported()) {
            status = "Ten tryb działa tylko na Windowsie";
            track = null;
            return;
        }
        String title = WindowTitle.find();
        if (title == null) {
            track = null;
            status = "Nie wykryto aplikacji Spotify na komputerze";
            return;
        }
        int sep = title.indexOf(" - ");
        Track cur = track;
        if (sep < 0) {
            if (cur != null && cur.playing) {
                cur.progressMs = cur.position();
                cur.playing = false;
            }
            status = cur == null ? "Spotify otwarty – nic nie gra" : "Pauza";
            return;
        }
        status = "Wykryto: " + title;
        if (cur == null || !cur.id.equals(title)) {
            Track n = new Track(title, title.substring(sep + 3).trim(), title.substring(0, sep).trim());
            n.progressMs = 0L;
            n.pollNanos = System.nanoTime();
            n.playing = true;
            track = n;
            fetchLyrics(n);
            fetchCover(n);
        } else if (!cur.playing) {
            cur.pollNanos = System.nanoTime();
            cur.playing = true;
        }
    }

    private static void fetchLyrics(Track t) {
        lyricsExec.submit(() -> {
            Lyrics.Result r = Lyrics.fetch(t.artist, t.title);
            t.durationMs = r.durationMs();
            t.lyrics = r.lines();
            t.lyricsState = r.lines().isEmpty() ? 2 : 1;
        });
    }

    private static void fetchCover(Track t) {
        lyricsExec.submit(() -> {
            try {
                // iTunes Search API – free, no key
                String q = Http.enc(t.artist + " " + t.title);
                Http.Response r = Http.get("https://itunes.apple.com/search?term=" + q + "&entity=song&limit=5", "application/json");
                if (r.code() != 200) return;
                JsonObject root = JsonParser.parseString(r.body()).getAsJsonObject();
                if (!root.has("results")) return;
                JsonArray arr = root.getAsJsonArray("results");
                String artUrl = null;
                for (var el : arr) {
                    JsonObject o = el.getAsJsonObject();
                    if (o.has("artworkUrl100")) {
                        artUrl = o.get("artworkUrl100").getAsString().replace("100x100bb", "300x300bb");
                        break;
                    }
                }
                if (artUrl == null) return;
                byte[] bytes = Http.getBytes(artUrl);
                if (bytes == null || bytes.length < 100) return;
                MinecraftClient.getInstance().execute(() -> {
                    try {
                        NativeImage img = NativeImage.read(new java.io.ByteArrayInputStream(bytes));
                        if (img == null) return;
                        // scale to 64x64 for HUD
                        NativeImage small = new NativeImage(64, 64, true);
                        img.resizeSubRectTo(0, 0, img.getWidth(), img.getHeight(), small);
                        img.close();
                        Identifier id = Identifier.of("spotifylyrics", "cover/" + texId.incrementAndGet());
                        NativeImageBackedTexture tex = new NativeImageBackedTexture(small);
                        MinecraftClient.getInstance().getTextureManager().registerTexture(id, tex);
                        if (track == t) {
                            t.coverId = id;
                        }
                    } catch (Exception e) {
                        System.err.println("[SpotifyLyrics] Cover load error: " + e);
                    }
                });
            } catch (Exception e) {
                // ignore
            }
        });
    }

    public static final class Track {
        public final String id;
        public final String title;
        public final String artist;
        public volatile long durationMs;
        public volatile long progressMs;
        public volatile long pollNanos;
        public volatile boolean playing;
        public volatile List<LyricLine> lyrics = List.of();
        public volatile int lyricsState = 0; // 0 loading, 1 ok, 2 none
        public volatile Identifier coverId;

        Track(String id, String title, String artist) {
            this.id = id;
            this.title = title;
            this.artist = artist;
        }

        public long position() {
            long p = this.progressMs;
            if (this.playing) {
                p += (System.nanoTime() - this.pollNanos) / 1_000_000L;
            }
            if (this.durationMs > 0L) p = Math.min(p, this.durationMs);
            return Math.max(0L, p);
        }
    }
}
