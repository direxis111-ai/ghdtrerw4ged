package pl.spotifylyrics;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public boolean enabled = true;
    public boolean showLyrics = true;
    public boolean karaoke = true;
    public boolean animations = true;
    public String font = "default";
    public boolean bold = false;
    public boolean floating = false;
    public float floatingSeconds = 5.0f;
    public String theme = "Spotify";
    public int x = -1; // -1 = center later
    public int y = 8;
    public float scale = 1.0f;
    public int lyricsOffsetMs = 0;
    public int offsetStepMs = 50; // new: configurable step
    public boolean showCover = true;
    public String customBg = "#E6101820";
    public String customBorder = "#FF1DB954";
    public String customAccent = "#FF1DB954";
    public String customText = "#FFFFFFFF";
    public String customDim = "#FFB3B3B3";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config instance = new Config();

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("spotifylyrics.json");
    }

    public static Config get() {
        return instance;
    }

    public static void load() {
        try {
            Path p = path();
            if (Files.exists(p)) {
                Config c = GSON.fromJson(Files.readString(p, StandardCharsets.UTF_8), Config.class);
                if (c != null) instance = c;
            }
        } catch (Exception e) {
            System.err.println("[SpotifyLyrics] Nie można wczytać configu: " + e);
        }
        save();
    }

    public static synchronized void save() {
        try {
            Files.writeString(path(), GSON.toJson(instance), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[SpotifyLyrics] Nie można zapisać configu: " + e);
        }
    }
}
