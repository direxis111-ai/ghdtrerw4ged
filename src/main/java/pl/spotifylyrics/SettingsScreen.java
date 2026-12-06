package pl.spotifylyrics;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class SettingsScreen extends Screen {
    private final Screen parent;
    private ButtonWidget modBtn, lyrBtn, karaokeBtn, animBtn, fontBtn, boldBtn, floatBtn, scaleBtn, offsetBtn, coverBtn, stepBtn;
    private final List<ButtonWidget> themeBtns = new ArrayList<>();
    private TextFieldWidget bgField, borderField, accentField, textField, dimField;
    private boolean dragging;
    private double grabX, grabY;
    private int panelX, panelY, panelW = 300;

    public SettingsScreen(Screen parent) {
        super(Text.literal("Spotify Lyrics HUD"));
        this.parent = parent;
    }

    private ButtonWidget btn(int x, int y, int w, Runnable action) {
        return ButtonWidget.builder(Text.empty(), b -> {
            action.run();
            refresh();
        }).dimensions(x, y, w, 20).build();
    }

    @Override
    protected void init() {
        Config cfg = Config.get();
        panelW = 300;
        panelX = (this.width - panelW) / 2;
        panelY = 20;

        int x = panelX;
        int y = panelY;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Piosenka zaczęła się od nowa (resync)"), b -> SpotifyService.resync())
                .dimensions(x, y, panelW, 20).build());

        int hw = (panelW - 4) / 2;
        y += 24;
        modBtn = btn(x, y, hw, () -> cfg.enabled = !cfg.enabled);
        this.addDrawableChild(modBtn);
        lyrBtn = btn(x + hw + 4, y, hw, () -> cfg.showLyrics = !cfg.showLyrics);
        this.addDrawableChild(lyrBtn);

        y += 22;
        karaokeBtn = btn(x, y, hw, () -> cfg.karaoke = !cfg.karaoke);
        this.addDrawableChild(karaokeBtn);
        animBtn = btn(x + hw + 4, y, hw, () -> cfg.animations = !cfg.animations);
        this.addDrawableChild(animBtn);

        y += 22;
        fontBtn = btn(x, y, hw, () -> {
            int cur = 0;
            for (int i = 0; i < Hud.FONTS.length; i++) {
                if (Hud.FONTS[i][0].equals(cfg.font)) { cur = i; break; }
            }
            cfg.font = Hud.FONTS[(cur + 1) % Hud.FONTS.length][0];
        });
        this.addDrawableChild(fontBtn);
        boldBtn = btn(x + hw + 4, y, hw, () -> cfg.bold = !cfg.bold);
        this.addDrawableChild(boldBtn);

        y += 22;
        floatBtn = btn(x, y, hw, () -> cfg.floating = !cfg.floating);
        this.addDrawableChild(floatBtn);
        coverBtn = btn(x + hw + 4, y, hw, () -> cfg.showCover = !cfg.showCover);
        this.addDrawableChild(coverBtn);

        // Themes
        y += 28;
        themeBtns.clear();
        List<Theme> themes = Theme.all();
        int tbw = (panelW - 8) / 3;
        for (int i = 0; i < themes.size(); i++) {
            Theme th = themes.get(i);
            int bx = x + (i % 3) * (tbw + 4);
            int by = y + (i / 3) * 22;
            ButtonWidget b = btn(bx, by, tbw, () -> cfg.theme = th.name());
            themeBtns.add(b);
            this.addDrawableChild(b);
        }

        y += ((themes.size() + 2) / 3) * 22 + 6;

        // Scale
        this.addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> {
            cfg.scale = Math.max(0.5f, Math.round((cfg.scale - 0.1f) * 10f) / 10f);
            refresh();
        }).dimensions(x, y, 30, 20).build());
        scaleBtn = btn(x + 32, y, panelW - 64, () -> cfg.scale = 1.0f);
        this.addDrawableChild(scaleBtn);
        this.addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
            cfg.scale = Math.min(2.0f, Math.round((cfg.scale + 0.1f) * 10f) / 10f);
            refresh();
        }).dimensions(x + panelW - 30, y, 30, 20).build());

        y += 22;
        // Offset with smaller step
        this.addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> {
            cfg.lyricsOffsetMs = Math.max(-60000, cfg.lyricsOffsetMs - cfg.offsetStepMs);
            refresh();
        }).dimensions(x, y, 30, 20).build());
        offsetBtn = btn(x + 32, y, panelW - 64, () -> cfg.lyricsOffsetMs = 0);
        this.addDrawableChild(offsetBtn);
        this.addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
            cfg.lyricsOffsetMs = Math.min(60000, cfg.lyricsOffsetMs + cfg.offsetStepMs);
            refresh();
        }).dimensions(x + panelW - 30, y, 30, 20).build());

        y += 22;
        // Step size
        stepBtn = btn(x, y, panelW, () -> {
            int[] steps = {25, 50, 100, 250, 500, 1000};
            int cur = 0;
            for (int i = 0; i < steps.length; i++) if (steps[i] == cfg.offsetStepMs) { cur = i; break; }
            cfg.offsetStepMs = steps[(cur + 1) % steps.length];
        });
        this.addDrawableChild(stepBtn);

        y += 26;
        // Custom colors – only useful for Własny
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Kolory własne (hex) – zapisuje do motywu Własny"), b -> {}).dimensions(x, y, panelW, 16).build());

        y += 18;
        int fw = (panelW - 8) / 2;
        bgField = new TextFieldWidget(this.textRenderer, x, y, fw, 16, Text.literal("BG"));
        bgField.setMaxLength(10);
        bgField.setText(cfg.customBg);
        this.addDrawableChild(bgField);
        borderField = new TextFieldWidget(this.textRenderer, x + fw + 4, y, fw, 16, Text.literal("Border"));
        borderField.setMaxLength(10);
        borderField.setText(cfg.customBorder);
        this.addDrawableChild(borderField);

        y += 18;
        accentField = new TextFieldWidget(this.textRenderer, x, y, fw, 16, Text.literal("Accent"));
        accentField.setMaxLength(10);
        accentField.setText(cfg.customAccent);
        this.addDrawableChild(accentField);
        textField = new TextFieldWidget(this.textRenderer, x + fw + 4, y, fw, 16, Text.literal("Text"));
        textField.setMaxLength(10);
        textField.setText(cfg.customText);
        this.addDrawableChild(textField);

        y += 18;
        dimField = new TextFieldWidget(this.textRenderer, x, y, fw, 16, Text.literal("Dim"));
        dimField.setMaxLength(10);
        dimField.setText(cfg.customDim);
        this.addDrawableChild(dimField);
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Zastosuj kolory"), b -> {
            cfg.customBg = bgField.getText();
            cfg.customBorder = borderField.getText();
            cfg.customAccent = accentField.getText();
            cfg.customText = textField.getText();
            cfg.customDim = dimField.getText();
            cfg.theme = "Własny";
            Config.save();
            refresh();
        }).dimensions(x + fw + 4, y, fw, 16).build());

        y += 24;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Gotowe"), b -> close())
                .dimensions(x, y, panelW, 20).build());

        refresh();
    }

    private static String onOff(boolean b) {
        return b ? "WŁ" : "WYŁ";
    }

    private void refresh() {
        Config cfg = Config.get();
        if (modBtn != null) modBtn.setMessage(Text.literal("Mod: " + onOff(cfg.enabled)));
        if (lyrBtn != null) lyrBtn.setMessage(Text.literal("Tekst: " + onOff(cfg.showLyrics)));
        if (karaokeBtn != null) karaokeBtn.setMessage(Text.literal("Karaoke: " + onOff(cfg.karaoke)));
        if (animBtn != null) animBtn.setMessage(Text.literal("Animacje: " + onOff(cfg.animations)));
        String fontName = Hud.FONTS[0][1];
        for (String[] f : Hud.FONTS) if (f[0].equals(cfg.font)) fontName = f[1];
        if (fontBtn != null) fontBtn.setMessage(Text.literal("Czcionka: " + fontName));
        if (boldBtn != null) boldBtn.setMessage(Text.literal("Pogrubienie: " + onOff(cfg.bold)));
        if (floatBtn != null) floatBtn.setMessage(Text.literal("Napisy losowe: " + onOff(cfg.floating)));
        if (coverBtn != null) coverBtn.setMessage(Text.literal("Okładka: " + onOff(cfg.showCover)));
        if (scaleBtn != null) scaleBtn.setMessage(Text.literal("Rozmiar: " + Math.round(cfg.scale * 100) + "% (klik=reset)"));
        if (offsetBtn != null) offsetBtn.setMessage(Text.literal("Synchro: " + cfg.lyricsOffsetMs + " ms (klik=reset)"));
        if (stepBtn != null) stepBtn.setMessage(Text.literal("Krok offsetu: " + cfg.offsetStepMs + " ms (klik=zmień)"));

        List<Theme> themes = Theme.all();
        for (int i = 0; i < themeBtns.size() && i < themes.size(); i++) {
            Theme th = themes.get(i);
            String label = (th.name().equals(cfg.theme) ? "▶ " : "") + th.name();
            themeBtns.get(i).setMessage(Text.literal(label).styled(s -> s.withColor(th.accent() & 0xFFFFFF)));
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawText(this.textRenderer, "Motywy:", panelX, panelY + 120, 0xFFFFFF, false);
        ctx.drawText(this.textRenderer, "Przeciągnij okienko HUD myszką, żeby zmienić pozycję", 12, this.height - 28, 0xAAAAAA, false);
        ctx.drawText(this.textRenderer, SpotifyService.status, 12, this.height - 16, 0xFFFFFF, false);
        Hud.render(ctx, true);
    }

    private boolean overHud(double mx, double my) {
        Config c = Config.get();
        return mx >= c.x && mx <= c.x + Hud.boxW(c) && my >= c.y && my <= c.y + Hud.boxH(c);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && overHud(mouseX, mouseY)) {
            dragging = true;
            grabX = mouseX - Config.get().x;
            grabY = mouseY - Config.get().y;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (dragging) {
            Config c = Config.get();
            c.x = (int) Math.max(0, Math.min(this.width - Hud.boxW(c), mouseX - grabX));
            c.y = (int) Math.max(0, Math.min(this.height - Hud.boxH(c), mouseY - grabY));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging) {
            dragging = false;
            Config.save();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void close() {
        // save custom colors from fields
        Config cfg = Config.get();
        if (bgField != null) {
            cfg.customBg = bgField.getText();
            cfg.customBorder = borderField.getText();
            cfg.customAccent = accentField.getText();
            cfg.customText = textField.getText();
            cfg.customDim = dimField.getText();
        }
        Config.save();
        this.client.setScreen(parent);
    }
}
