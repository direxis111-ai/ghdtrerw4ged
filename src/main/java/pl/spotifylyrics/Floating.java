package pl.spotifylyrics;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Style;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class Floating {
    private static final List<Item> items = new ArrayList<>();
    private static String lastTid = "";
    private static int lastIdx = -2;

    private Floating() {}

    private static boolean overlaps(float x, float y, float w, float h, float ox, float oy, float ow, float oh) {
        return x < ox + ow && x + w > ox && y < oy + oh && y + h > oy;
    }

    public static void tick(String tid, int idx, String text, Config cfg, TextRenderer tr, Style st) {
        if (text == null || text.isBlank() || text.equals("♪")) return;
        if (tid.equals(lastTid) && idx == lastIdx) return;
        lastTid = tid;
        lastIdx = idx;

        var mc = net.minecraft.client.MinecraftClient.getInstance();
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();

        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        int tw = Hud.tw(tr, text, st);
        float scale = 1.0f + rnd.nextFloat() * 0.4f;
        float maxW = (float) (sw - 24);
        if ((float) (tw + 8) * scale > maxW) {
            scale = Math.max(0.5f, maxW / (float) (tw + 8));
        }
        float w = (float) (tw + 8) * scale;
        float h = 15.0f * scale;

        // Prefer higher on screen (top 40%)
        float bx = 6.0f;
        float by = (float) sh * 0.08f;
        for (int attempt = 0; attempt < 16; ++attempt) {
            float x = 6.0f + rnd.nextFloat() * Math.max(1.0f, (float) sw - w - 12.0f);
            float y = (float) sh * 0.06f + rnd.nextFloat() * Math.max(1.0f, (float) sh * 0.40f - h);
            bx = x;
            by = y;
            boolean ok = !overlaps(x, y, w, h, cfg.x, cfg.y, Hud.boxW(cfg), Hud.boxH(cfg));
            for (Item it : items) {
                if (overlaps(x, y, w, h, it.x, it.y, it.w(), it.h())) {
                    ok = false;
                    break;
                }
            }
            if (ok) break;
        }
        items.add(new Item(text, bx, by, scale, tw, System.nanoTime()));
        while (items.size() > 8) items.remove(0);
    }

    public static void render(DrawContext ctx, Config cfg, TextRenderer tr, Style st) {
        long now = System.nanoTime();
        float life = Math.max(1.0f, cfg.floatingSeconds);
        Theme th = Theme.byName(cfg.theme);
        Iterator<Item> it = items.iterator();
        while (it.hasNext()) {
            Item i = it.next();
            float age = (float) (now - i.born) / 1.0E9f;
            if (age >= life) {
                it.remove();
                continue;
            }
            float a = Math.min(1.0f, age / 0.3f) * Math.min(1.0f, (life - age) / 1.0f);
            if (a < 0.05f) continue;
            float drift = -10.0f * (age / life);
            MatrixStack m = ctx.getMatrices();
            m.push();
            m.translate(i.x, i.y + drift, 0.0f);
            m.scale(i.scale, i.scale, 1.0f);
            Rounded.box(ctx, 0, 0, i.tw + 8, 15, 4, Hud.alpha(th.bg(), a), Hud.alpha(th.border(), a));
            ctx.drawText(tr, Hud.T(i.text, st), 4, 4, Hud.alpha(th.accent(), a), true);
            m.pop();
        }
    }

    private record Item(String text, float x, float y, float scale, int tw, long born) {
        float w() { return (float) (this.tw + 8) * this.scale; }
        float h() { return 15.0f * this.scale; }
    }
}
