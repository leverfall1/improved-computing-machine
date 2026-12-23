package com.killstreak.audio;

import com.killstreak.config.KillstreakConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

public class KillstreakSound {

    public static void playConfiguredSound() {
        KillstreakConfig cfg = KillstreakConfig.get();
        if (!cfg.soundEnabled || cfg.soundSource == null || cfg.soundSource.isBlank()) {
            return;
        }
        String src = cfg.soundSource.trim();

        // Built-in bundled WAV sound inside the mod JAR
        if (src.startsWith("builtin:")) {
            String resourceName = src.substring("builtin:".length()).trim();
            playResourceWavAsync("/assets/killstreak/sounds/" + resourceName, cfg.soundVolume);
            return;
        }

        // Custom external .wav file (inside config/killstreak/sounds or absolute path)
        Path wavPath = resolveWavFile(src);
        if (wavPath != null && Files.isRegularFile(wavPath)) {
            playWavFileAsync(wavPath.toFile(), cfg.soundVolume);
            return;
        }

        // Minecraft sound ID fallback
        playMinecraftSound(src, cfg.soundVolume, cfg.soundPitch);
    }

    private static Path resolveWavFile(String src) {
        if (!src.toLowerCase().endsWith(".wav")) {
            return null;
        }
        Path direct = Path.of(src);
        if (direct.isAbsolute() && Files.isRegularFile(direct)) {
            return direct;
        }
        return KillstreakConfig.getSoundsDir().resolve(src);
    }

    private static void playResourceWavAsync(String resourcePath, float volume) {
        Thread thread = new Thread(() -> {
            try (InputStream raw = KillstreakSound.class.getResourceAsStream(resourcePath)) {
                if (raw == null) {
                    System.err.println("[Killstreak] Built-in sound not found: " + resourcePath);
                    return;
                }
                try (BufferedInputStream bis = new BufferedInputStream(raw);
                     AudioInputStream audioIn = AudioSystem.getAudioInputStream(bis)) {
                    playStream(audioIn, volume);
                }
            } catch (Exception e) {
                System.err.println("[Killstreak] Failed to play built-in sound '" + resourcePath + "': " + e.getMessage());
            }
        }, "killstreak-builtin-wav");
        thread.setDaemon(true);
        thread.start();
    }

    private static void playWavFileAsync(File file, float volume) {
        Thread thread = new Thread(() -> {
            try (AudioInputStream audioIn = AudioSystem.getAudioInputStream(file)) {
                playStream(audioIn, volume);
            } catch (Exception e) {
                System.err.println("[Killstreak] Failed to play WAV sound '" + file.getName() + "': " + e.getMessage());
            }
        }, "killstreak-wav-player");
        thread.setDaemon(true);
        thread.start();
    }

    private static void playStream(AudioInputStream audioIn, float volume) throws Exception {
        Clip clip = AudioSystem.getClip();
        clip.open(audioIn);
        if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float clamped = Math.max(0.0001f, Math.min(1.0f, volume));
            float dB = (float) (20.0 * Math.log10(clamped));
            dB = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB));
            gain.setValue(dB);
        }
        clip.addLineListener(event -> {
            if (event.getType() == javax.sound.sampled.LineEvent.Type.STOP) {
                clip.close();
            }
        });
        clip.start();
    }

    private static void playMinecraftSound(String idString, float volume, float pitch) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getSoundManager() == null) {
            return;
        }
        Identifier id = Identifier.tryParse(idString);
        if (id == null) {
            return;
        }
        Optional<SoundEvent> soundOpt = Registries.SOUND_EVENT.getOptionalValue(id);
        SoundEvent event = soundOpt.orElseGet(() -> SoundEvent.of(id));
        client.execute(() -> client.getSoundManager().play(PositionedSoundInstance.ui(event, pitch, volume)));
    }
}
