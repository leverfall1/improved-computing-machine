package com.killstreak.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class KillstreakConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir().resolve("killstreak");
    private static final Path CONFIG_FILE = CONFIG_DIR.resolve("config.json");
    private static final Path SOUNDS_DIR = CONFIG_DIR.resolve("sounds");

    private static KillstreakConfig instance = new KillstreakConfig();

    public boolean enabled = true;
    public TargetMode targetMode = TargetMode.PLAYERS;

    public String titleFormat = "+1 KILL";
    public String subtitleFormat = "{name}";
    public boolean showStreakLine = true;
    public String streakFormat = "{streak}x STREAK";
    public int streakMinToShow = 2;

    public String titleColor = "#FF3333";
    public String subtitleColor = "#FFFFFF";
    public String streakColor = "#D0D0D0";
    public boolean titleBold = true;

    public float titleScale = 2.0f;
    public float subtitleScale = 1.0f;
    public float streakScale = 0.95f;
    public int lineSpacing = 3;
    public float yPercent = 0.295f;
    public int yOffset = 0;
    public boolean shadow = true;

    public int fadeInMs = 120;
    public int stayMs = 1900;
    public int fadeOutMs = 450;

    public boolean soundEnabled = true;
    public String soundSource = "builtin:kill.wav";
    public float soundVolume = 1.0f;
    public float soundPitch = 1.0f;

    public boolean resetOnDeath = true;
    public int resetTimeoutSeconds = 0;

    public enum TargetMode {
        PLAYERS("killstreak.target_mode.players"),
        HOSTILE("killstreak.target_mode.hostile"),
        ALL("killstreak.target_mode.all");

        private final String translationKey;

        TargetMode(String translationKey) {
            this.translationKey = translationKey;
        }

        public String getTranslationKey() {
            return translationKey;
        }

        public TargetMode next() {
            TargetMode[] values = values();
            return values[(ordinal() + 1) % values.length];
        }
    }

    public static KillstreakConfig get() {
        return instance;
    }

    public static Path getConfigDir() {
        return CONFIG_DIR;
    }

    public static Path getSoundsDir() {
        return SOUNDS_DIR;
    }

    public static void load() {
        ensureDirectories();
        if (Files.exists(CONFIG_FILE)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_FILE, StandardCharsets.UTF_8)) {
                KillstreakConfig loaded = GSON.fromJson(reader, KillstreakConfig.class);
                if (loaded != null) {
                    instance = loaded;
                    instance.sanitize();
                    return;
                }
            } catch (Exception e) {
                System.err.println("[Killstreak] Failed to load config: " + e.getMessage());
            }
        }
        instance = new KillstreakConfig();
        save();
    }

    public static void save() {
        ensureDirectories();
        instance.sanitize();
        try (Writer writer = Files.newBufferedWriter(CONFIG_FILE, StandardCharsets.UTF_8)) {
            GSON.toJson(instance, writer);
        } catch (IOException e) {
            System.err.println("[Killstreak] Failed to save config: " + e.getMessage());
        }
    }

    public static void resetDefaults() {
        instance = new KillstreakConfig();
        save();
    }

    private static void ensureDirectories() {
        try {
            Files.createDirectories(SOUNDS_DIR);
        } catch (IOException e) {
            System.err.println("[Killstreak] Failed to create directories: " + e.getMessage());
        }
    }

    public void sanitize() {
        if (targetMode == null) targetMode = TargetMode.PLAYERS;
        if (titleFormat == null) titleFormat = "+1 KILL";
        if (subtitleFormat == null) subtitleFormat = "{name}";
        if (streakFormat == null) streakFormat = "{streak}x STREAK";
        if (titleColor == null || titleColor.isBlank()) titleColor = "#FF3333";
        if (subtitleColor == null || subtitleColor.isBlank()) subtitleColor = "#FFFFFF";
        if (streakColor == null || streakColor.isBlank()) streakColor = "#D0D0D0";
        if (soundSource == null) soundSource = "";
        titleScale = clamp(titleScale, 0.5f, 6.0f);
        subtitleScale = clamp(subtitleScale, 0.5f, 4.0f);
        streakScale = clamp(streakScale, 0.5f, 4.0f);
        lineSpacing = Math.max(0, Math.min(20, lineSpacing));
        streakMinToShow = Math.max(1, Math.min(100, streakMinToShow));
        yPercent = clamp(yPercent, 0.05f, 0.90f);
        yOffset = Math.max(-300, Math.min(300, yOffset));
        fadeInMs = Math.max(0, Math.min(2000, fadeInMs));
        stayMs = Math.max(200, Math.min(10000, stayMs));
        fadeOutMs = Math.max(0, Math.min(3000, fadeOutMs));
        soundVolume = clamp(soundVolume, 0.0f, 1.0f);
        soundPitch = clamp(soundPitch, 0.5f, 2.0f);
        resetTimeoutSeconds = Math.max(0, Math.min(3600, resetTimeoutSeconds));
    }

    private static float clamp(float val, float min, float max) {
        return Math.max(min, Math.min(max, val));
    }

    public static int parseHexColor(String hex, int fallbackRgb) {
        if (hex == null) return fallbackRgb;
        String clean = hex.trim();
        if (clean.startsWith("#")) clean = clean.substring(1);
        if (clean.startsWith("0x") || clean.startsWith("0X")) clean = clean.substring(2);
        if (clean.length() == 6) {
            try {
                return Integer.parseInt(clean, 16) & 0xFFFFFF;
            } catch (NumberFormatException ignored) {
            }
        }
        return fallbackRgb;
    }
}
