package pl.spotifylyrics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Lyrics {
    private static final Pattern TS = Pattern.compile("\\[(\\d+):(\\d+(?:[.:]\\d+)?)\\]");
    // Clean common suffixes that break matching
    private static final Pattern CLEAN = Pattern.compile(
            "(?i)\\s*[\\(\\[](?:official\\s*(?:video|audio|lyric[s]?)|lyrics?|audio|video|visualizer|hd|4k|remaster(?:ed)?|feat\\.?|ft\\.?|with).*$");

    private Lyrics() {}

    public static String clean(String s) {
        if (s == null) return "";
        String t = CLEAN.matcher(s.trim()).replaceAll("").trim();
        // remove trailing - Topic / - Topic etc
        t = t.replaceAll("(?i)\\s*-\\s*topic$", "").trim();
        return t.isEmpty() ? s.trim() : t;
    }

    public static Result fetch(String artist, String title) {
        String ca = clean(artist);
        String ct = clean(title);
        try {
            // 1) exact get
            Result res = tryGet(ca, ct);
            if (res != null) return res;
            // 2) search with cleaned
            res = trySearch(ct, ca);
            if (res != null) return res;
            // 3) original names
            if (!ca.equals(artist) || !ct.equals(title)) {
                res = tryGet(artist, title);
                if (res != null) return res;
                res = trySearch(title, artist);
                if (res != null) return res;
            }
            // 4) free query
            Http.Response r = Http.get("https://lrclib.net/api/search?q=" + Http.enc(ca + " " + ct), null);
            if (r.code() == 200) {
                res = firstSynced(JsonParser.parseString(r.body()).getAsJsonArray(), ca, ct);
                if (res != null) return res;
            }
        } catch (Exception e) {
            System.err.println("[SpotifyLyrics] Błąd pobierania tekstu: " + e);
        }
        return new Result(List.of(), 0L);
    }

    private static Result tryGet(String artist, String title) {
        Http.Response r = Http.get("https://lrclib.net/api/get?artist_name=" + Http.enc(artist) + "&track_name=" + Http.enc(title), null);
        if (r.code() == 200) {
            return fromObj(JsonParser.parseString(r.body()).getAsJsonObject());
        }
        return null;
    }

    private static Result trySearch(String title, String artist) {
        Http.Response r = Http.get("https://lrclib.net/api/search?track_name=" + Http.enc(title) + "&artist_name=" + Http.enc(artist), null);
        if (r.code() == 200) {
            return firstSynced(JsonParser.parseString(r.body()).getAsJsonArray(), artist, title);
        }
        return null;
    }

    private static Result firstSynced(JsonArray arr, String preferArtist, String preferTitle) {
        Result best = null;
        int bestScore = -1;
        for (JsonElement e : arr) {
            JsonObject o = e.getAsJsonObject();
            Result r = fromObj(o);
            if (r == null) continue;
            int score = 0;
            String a = o.has("artistName") ? o.get("artistName").getAsString() : "";
            String t = o.has("trackName") ? o.get("trackName").getAsString() : "";
            if (a.equalsIgnoreCase(preferArtist)) score += 3;
            else if (a.toLowerCase().contains(preferArtist.toLowerCase()) || preferArtist.toLowerCase().contains(a.toLowerCase())) score += 1;
            if (t.equalsIgnoreCase(preferTitle)) score += 3;
            else if (t.toLowerCase().contains(preferTitle.toLowerCase()) || preferTitle.toLowerCase().contains(t.toLowerCase())) score += 1;
            if (score > bestScore) {
                bestScore = score;
                best = r;
            }
            if (score >= 5) break; // good enough
        }
        return best;
    }

    private static Result fromObj(JsonObject o) {
        if (!o.has("syncedLyrics") || o.get("syncedLyrics").isJsonNull()) return null;
        List<LyricLine> l = parse(o.get("syncedLyrics").getAsString());
        if (l.isEmpty()) return null;
        long dur = 0L;
        if (o.has("duration") && !o.get("duration").isJsonNull()) {
            dur = (long) (o.get("duration").getAsDouble() * 1000.0);
        }
        return new Result(l, dur);
    }

    public static List<LyricLine> parse(String lrc) {
        ArrayList<LyricLine> out = new ArrayList<>();
        for (String line : lrc.split("\\R")) {
            Matcher m = TS.matcher(line);
            ArrayList<Long> times = new ArrayList<>();
            int end = 0;
            while (m.find() && m.start() == end) {
                long min = Long.parseLong(m.group(1));
                double sec = Double.parseDouble(m.group(2).replace(':', '.'));
                times.add(min * 60000L + (long) (sec * 1000.0));
                end = m.end();
            }
            if (times.isEmpty()) continue;
            String text = line.substring(end).replaceAll("<\\d+:\\d+(\\.\\d+)?>", "").trim();
            for (long t : times) {
                out.add(new LyricLine(t, text));
            }
        }
        out.sort(Comparator.comparingLong(LyricLine::timeMs));
        return out;
    }

    public record Result(List<LyricLine> lines, long durationMs) {}
}
