package pl.spotifylyrics;

import java.util.ArrayList;
import java.util.List;

public record Theme(String name, int bg, int border, int accent, int text, int dim) {
    private static final List<Theme> BUILT_IN = List.of(
            new Theme("Spotify", 0xE6121212, 0xFF1DB954, 0xFF1DB954, 0xFFFFFFFF, 0xFFB3B3B3),
            new Theme("Niebieski", 0xE6101820, 0xFF00E5A0, 0xFF00B4D8, 0xFFFFFFFF, 0xFF8899AA),
            new Theme("Pomarańczowy", 0xE61A1208, 0xFFFF7A00, 0xFFFFA500, 0xFFFFF0E0, 0xFFCC9966),
            new Theme("Fiolet", 0xE6181020, 0xFFB44AFF, 0xFF9B5DE5, 0xFFFFFFFF, 0xFFAA99BB),
            new Theme("Różowy", 0xE6201018, 0xFFFF4D9E, 0xFFFF6B9D, 0xFFFFE0F0, 0xFFCC88AA),
            new Theme("Czerwony", 0xE6201010, 0xFFFF3B3B, 0xFFFF5555, 0xFFFFFFFF, 0xFFCC8888),
            new Theme("Midnight", 0xF0080810, 0xFF3A3A5A, 0xFFFFFFFF, 0xFFE0E0F0, 0xFF8888AA),
            new Theme("Szkło", 0x70000000, 0x80FFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFCCCCCC)
    );

    public static List<Theme> all() {
        ArrayList<Theme> l = new ArrayList<>(BUILT_IN);
        Config c = Config.get();
        l.add(new Theme("Własny",
                parse(c.customBg, 0xE6121212),
                parse(c.customBorder, 0xFF1DB954),
                parse(c.customAccent, 0xFF1DB954),
                parse(c.customText, 0xFFFFFFFF),
                parse(c.customDim, 0xFFB3B3B3)));
        return l;
    }

    public static Theme byName(String name) {
        for (Theme t : all()) {
            if (t.name().equals(name)) return t;
        }
        return BUILT_IN.get(0);
    }

    public static int parse(String s, int fallback) {
        try {
            String h = s.trim().replace("#", "");
            long v = Long.parseLong(h, 16);
            if (h.length() <= 6) v |= 0xFF000000L;
            return (int) v;
        } catch (Exception e) {
            return fallback;
        }
    }
}
