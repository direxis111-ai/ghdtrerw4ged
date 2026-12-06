package pl.spotifylyrics;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

public final class Hud {
    public static final int W = 210; // a bit wider for cover
    public static final String[][] FONTS = {
            {"default", "Standardowa"},
            {"uniform", "Unifont"},
            {"alt", "Zaklęcia"},
            {"illageralt", "Illager"}
    };
    private static final List<LyricLine> DEMO = List.of(
            new LyricLine(0L, "To jest przykładowy tekst piosenki"),
            new LyricLine(4000L, "Tak będą wyglądać linijki w grze"),
            new LyricLine(8000L, "Przeciągnij okienko myszką, żeby je przesunąć"),
            new LyricLine(12000L, "Zmień motyw przyciskami obok")
    );
    private static String animTid = "";
    private static int animIdx = -2;
    private static boolean animActive = false;
    private static long animStart = 0L;

    private Hud() {}

    public static Style style(Config c) {
        String id = "default";
        for (String[] f : FONTS) {
            if (f[0].equals(c.font)) { id = f[0]; break; }
        }
        Style s = Style.EMPTY.withFont(Identifier.of("minecraft", id));
        if (c.bold) s = s.withBold(true);
        return s;
    }

    public static Text T(String s, Style st) {
        return Text.literal(s).setStyle(st);
    }

    public static int tw(TextRenderer tr, String s, Style st) {
        return tr.getWidth(T(s, st));
    }

    public static int alpha(int c, float f) {
        int a = (int) ((c >>> 24) * Math.max(0f, Math.min(1f, f)));
        return (a << 24) | (c & 0x00FFFFFF);
    }

    public static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF, aa = (a >>> 24);
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF, ba = (b >>> 24);
        int r = (int) (ar + (br - ar) * t);
        int g = (int) (ag + (bg - ag) * t);
        int bl = (int) (ab + (bb - ab) * t);
        int al = (int) (aa + (ba - aa) * t);
        return (al << 24) | (r << 16) | (g << 8) | bl;
    }

    private static String fit(TextRenderer tr, String s, int max, Style st) {
        if (tw(tr, s, st) <= max) return s;
        String r = s;
        while (!r.isEmpty() && tw(tr, r + "…", st) > max) r = r.substring(0, r.length() - 1);
        return r + "…";
    }

    private static List<String> wrap(TextRenderer tr, String s, int max, Style st, int maxLines) {
        ArrayList<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String word : s.split(" ")) {
            String test = cur.length() == 0 ? word : cur + " " + word;
            if (cur.length() == 0 || tw(tr, test, st) <= max) {
                cur = new StringBuilder(test);
            } else {
                out.add(cur.toString());
                cur = new StringBuilder(word);
            }
        }
        if (cur.length() > 0) out.add(cur.toString());
        if (out.size() > maxLines) {
            List<String> cut = new ArrayList<>(out.subList(0, maxLines));
            cut.set(maxLines - 1, cut.get(maxLines - 1) + " …");
            out = new ArrayList<>(cut);
        }
        ArrayList<String> res = new ArrayList<>();
        for (String l : out) res.add(fit(tr, l, max, st));
        return res;
    }

    private static void centered(DrawContext ctx, TextRenderer tr, String s, int y, int color, Style st) {
        ctx.drawText(tr, T(s, st), (W - tw(tr, s, st)) / 2, y, color, false);
    }

    private static void drawKaraoke(DrawContext ctx, TextRenderer tr, String s, int x, int y, int base, int sung, double n, Style st) {
        ctx.drawText(tr, T(s, st), x, y, base, false);
        if (n <= 0.0) return;
        if (n >= s.length()) {
            ctx.drawText(tr, T(s, st), x, y, sung, false);
            return;
        }
        int whole = (int) Math.floor(n);
        if (whole > 0) {
            ctx.drawText(tr, T(s.substring(0, whole), st), x, y, sung, false);
        }
        int px = x + tw(tr, s.substring(0, whole), st);
        ctx.drawText(tr, T(s.substring(whole, whole + 1), st), px, y, lerp(base, sung, (float) (n - whole)), false);
    }

    public static int baseHeight(Config c) {
        return c.showLyrics ? 100 : 46;
    }

    public static int boxW(Config c) {
        return Math.round(W * c.scale);
    }

    public static int boxH(Config c) {
        return Math.round((float) baseHeight(c) * c.scale);
    }

    public static void renderHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden || mc.currentScreen instanceof SettingsScreen) return;
        if (!Config.get().enabled) return;
        render(ctx, false);
    }

    public static void render(DrawContext ctx, boolean preview) {
        Config cfg = Config.get();
        Theme th = Theme.byName(cfg.theme);
        SpotifyService.Track t = SpotifyService.track;

        String tid, title, artist;
        long pos, dur;
        boolean playing;
        List<LyricLine> lines;
        int lstate;
        Identifier coverId = null;

        if (t != null) {
            tid = t.id;
            title = t.title;
            artist = t.artist;
            pos = t.position();
            dur = t.durationMs;
            playing = t.playing;
            lines = t.lyrics;
            lstate = t.lyricsState;
            coverId = t.coverId;
        } else if (preview) {
            tid = "demo";
            title = "Przykładowa piosenka";
            artist = "Wykonawca";
            dur = 16000L;
            pos = System.currentTimeMillis() % 16000L;
            playing = true;
            lines = DEMO;
            lstate = 1;
        } else {
            return;
        }

        // Auto-center X if not set
        if (cfg.x < 0) {
            MinecraftClient mc = MinecraftClient.getInstance();
            cfg.x = (mc.getWindow().getScaledWidth() - boxW(cfg)) / 2;
        }

        long p = pos + (long) cfg.lyricsOffsetMs;
        int idx = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).timeMs() <= p) idx = i;
            else break;
        }

        long nowN = System.nanoTime();
        if (!tid.equals(animTid)) {
            animTid = tid;
            animIdx = idx;
            animActive = false;
        } else if (idx != animIdx) {
            animIdx = idx;
            animStart = nowN;
            animActive = true;
        }
        float a = !cfg.animations || !animActive ? 1.0f : Math.min(1.0f, (float) (nowN - animStart) / 2.8E8f);
        float e = 1.0f - (1.0f - a) * (1.0f - a) * (1.0f - a);

        MinecraftClient mc = MinecraftClient.getInstance();
        TextRenderer tr = mc.textRenderer;
        Style st = style(cfg);
        int h = baseHeight(cfg);

        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate(cfg.x, cfg.y, 0);
        m.scale(cfg.scale, cfg.scale, 1);

        // Rounded main box
        Rounded.box(ctx, 0, 0, W, h, 10, th.bg(), th.border());

        // Cover art (square, not rounded) – left side
        int coverSize = 32;
        int cx = 8, cy = 8;
        if (cfg.showCover) {
            if (coverId != null) {
                ctx.drawTexture(coverId, cx, cy, 0, 0, coverSize, coverSize, coverSize, coverSize);
            } else {
                // empty square placeholder
                ctx.fill(cx, cy, cx + coverSize, cy + coverSize, 0xFF2A2A2A);
                ctx.fill(cx + 1, cy + 1, cx + coverSize - 1, cy + coverSize - 1, 0xFF1A1A1A);
                // small music note
                ctx.drawText(tr, "♪", cx + 12, cy + 12, th.dim(), false);
            }
        }

        int textLeft = cfg.showCover ? 46 : 10;
        int textMax = W - textLeft - 8;

        // Title + artist
        ctx.drawText(tr, T(fit(tr, title, textMax, st), st), textLeft, 10, th.text(), true);
        ctx.drawText(tr, T(fit(tr, artist + (playing ? "" : "  (pauza)"), textMax, st), st), textLeft, 21, th.dim(), false);

        // Progress bar
        int bx = 8;
        int by = 44;
        int bw = W - 16;
        Rounded.fill(ctx, bx, by, bw, 3, 1, (th.border() & 0xFFFFFF) | 0x66000000);
        int filled = dur > 0L ? (int) ((double) bw * Math.min(1.0, (double) pos / (double) dur)) : 0;
        if (filled >= 2) {
            Rounded.fill(ctx, bx, by, filled, 3, 1, th.accent());
        }

        if (cfg.showLyrics) {
            // lyrics area background line
            ctx.fill(10, 50, W - 10, 51, (th.border() & 0xFFFFFF) | 0x44000000);
            int ly = 54;
            if (lstate == 0) {
                centered(ctx, tr, "Ładowanie tekstu…", ly + 20, th.dim(), st);
            } else if (lstate == 2 || lines.isEmpty()) {
                centered(ctx, tr, "Brak zsynchronizowanego tekstu", ly + 20, th.dim(), st);
            } else {
                String prev = idx - 1 >= 0 ? lines.get(idx - 1).text() : "";
                String cur = idx >= 0 ? lines.get(idx).text() : "♪";
                String next = idx + 1 < lines.size() ? lines.get(idx + 1).text() : "";
                if (cur == null || cur.isBlank()) cur = "♪";
                if (prev == null || prev.isBlank()) prev = idx - 1 >= 0 ? "♪" : "";
                if (next == null || next.isBlank()) next = idx + 1 < lines.size() ? "♪" : "";

                int shift = Math.round((1.0f - e) * 6.0f);
                centered(ctx, tr, fit(tr, prev, 190, st), ly + shift, lerp(th.accent(), th.dim(), e), st);

                List<String> wr = wrap(tr, cur, 190, st, 2);
                int n2 = wr.size();
                int cyy = ly + 12 + (n2 == 1 ? 5 : 0) + shift;
                int total = 0;
                for (String s : wr) total += s.length();

                boolean karaoke = cfg.karaoke && idx >= 0;
                double sungChars = 0.0;
                if (karaoke) {
                    long start = lines.get(idx).timeMs();
                    long nextT = idx + 1 < lines.size() ? lines.get(idx + 1).timeMs() : start + 4000L;
                    long span = Math.min(Math.max(1L, nextT - start), Math.max(1200L, (long) total * 75L));
                    sungChars = Math.max(0.0, Math.min(1.0, (double) (p - start) / (double) span)) * (double) total;
                }
                int base = karaoke ? lerp(th.dim(), th.text(), e) : lerp(th.dim(), th.accent(), e);
                int off = 0;
                for (int i2 = 0; i2 < n2; i2++) {
                    String ln = wr.get(i2);
                    int xx = (W - tw(tr, ln, st)) / 2;
                    if (karaoke) {
                        drawKaraoke(ctx, tr, ln, xx, cyy + i2 * 10, base, th.accent(), sungChars - off, st);
                    } else {
                        ctx.drawText(tr, T(ln, st), xx, cyy + i2 * 10, base, true);
                    }
                    off += ln.length();
                }
                centered(ctx, tr, fit(tr, next, 190, st), ly + 34 + shift, alpha(th.dim(), e), st);
            }
        }
        m.pop();

        if (cfg.floating) {
            if (lstate == 1 && !lines.isEmpty()) {
                Floating.tick(tid, idx, idx >= 0 ? lines.get(idx).text() : "", cfg, tr, st);
            }
            Floating.render(ctx, cfg, tr, st);
        }
    }
}
