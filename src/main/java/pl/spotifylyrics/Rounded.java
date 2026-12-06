package pl.spotifylyrics;

import net.minecraft.client.gui.DrawContext;

public final class Rounded {
    private Rounded() {}

    private static int inset(int i, int r) {
        double dy = (double) (r - i) - 0.5;
        return (int) Math.round((double) r - Math.sqrt(Math.max(0.0, (double) (r * r) - dy * dy)));
    }

    public static void fill(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int i = 0; i < r; ++i) {
            int ins = inset(i, r);
            c.fill(x + ins, y + i, x + w - ins, y + i + 1, color);
            c.fill(x + ins, y + h - 1 - i, x + w - ins, y + h - i, color);
        }
        if (h > 2 * r) {
            c.fill(x, y + r, x + w, y + h - r, color);
        }
    }

    public static void box(DrawContext c, int x, int y, int w, int h, int r, int bg, int border) {
        fill(c, x, y, w, h, r, bg);
        // simple border by drawing slightly larger then inner? For thin border:
        // top/bottom
        for (int i = 0; i < r; ++i) {
            int ins = inset(i, r);
            // top
            c.fill(x + ins, y + i, x + ins + 1, y + i + 1, border);
            c.fill(x + w - ins - 1, y + i, x + w - ins, y + i + 1, border);
            // bottom
            c.fill(x + ins, y + h - 1 - i, x + ins + 1, y + h - i, border);
            c.fill(x + w - ins - 1, y + h - 1 - i, x + w - ins, y + h - i, border);
        }
        // side lines
        c.fill(x, y + r, x + 1, y + h - r, border);
        c.fill(x + w - 1, y + r, x + w, y + h - r, border);
        // top and bottom straight
        c.fill(x + r, y, x + w - r, y + 1, border);
        c.fill(x + r, y + h - 1, x + w - r, y + h, border);
    }
}
