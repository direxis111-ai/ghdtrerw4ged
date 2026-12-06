package pl.spotifylyrics;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public final class Http {
    private Http() {}

    public record Response(int code, String body) {}

    public static String enc(String s) {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8);
    }

    public static Response get(String url, String accept) {
        try {
            HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("User-Agent", "SpotifyLyricsHUD/1.1 (Minecraft)");
            if (accept != null) conn.setRequestProperty("Accept", accept);
            int code = conn.getResponseCode();
            InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
            if (in == null) return new Response(code, "");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            in.transferTo(bos);
            return new Response(code, bos.toString(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return new Response(-1, e.getMessage() == null ? "" : e.getMessage());
        }
    }

    public static byte[] getBytes(String url) {
        try {
            HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("User-Agent", "SpotifyLyricsHUD/1.1 (Minecraft)");
            if (conn.getResponseCode() != 200) return null;
            try (InputStream in = conn.getInputStream()) {
                return in.readAllBytes();
            }
        } catch (Exception e) {
            return null;
        }
    }
}
