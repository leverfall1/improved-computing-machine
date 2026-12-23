package com.killstreak.hud;

import com.killstreak.config.KillstreakConfig;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix3x2fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class KillstreakHud {
    private static final Identifier HUD_ID = Identifier.of("killstreak", "overlay");
    private static final List<KillPopup> POPUPS = new ArrayList<>();

    private record KillPopup(String title, String subtitle, String streakLine,
                             Vec3d worldPos, long createdMs) {
    }

    public static void register() {
        HudElementRegistry.addLast(HUD_ID, KillstreakHud::render);
    }

    /**
     * Show a floating kill hologram directly above the victim's 3D world position.
     * If worldPos is null (e.g. kill detected only from distant chat), falls back to upper-center HUD.
     */
    public static void showAt(String title, String subtitle, String streakLine, Vec3d worldPos) {
        POPUPS.add(new KillPopup(
                title == null ? "" : title,
                subtitle == null ? "" : subtitle,
                streakLine == null ? "" : streakLine,
                worldPos,
                System.currentTimeMillis()
        ));
        // Keep max 8 active popups
        while (POPUPS.size() > 8) {
            POPUPS.remove(0);
        }
    }

    public static void clear() {
        POPUPS.clear();
    }

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        KillstreakConfig cfg = KillstreakConfig.get();
        if (!cfg.enabled || POPUPS.isEmpty()) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.textRenderer == null) {
            return;
        }

        int screenW = context.getScaledWindowWidth();
        int screenH = context.getScaledWindowHeight();
        long now = System.currentTimeMillis();
        long totalDuration = (long) cfg.fadeInMs + cfg.stayMs + cfg.fadeOutMs;

        Iterator<KillPopup> it = POPUPS.iterator();
        while (it.hasNext()) {
            KillPopup popup = it.next();
            long elapsed = now - popup.createdMs();
            if (totalDuration <= 0 || elapsed >= totalDuration) {
                it.remove();
                continue;
            }

            float progress = Math.max(0.0f, Math.min(1.0f, elapsed / (float) totalDuration));

            if (popup.worldPos() != null && client.world != null && client.gameRenderer != null) {
                // Float gently upward above the dead player's spot
                Vec3d anchor = popup.worldPos().add(0.0, progress * 0.45, 0.0);
                Projected projected = projectToScreen(client, anchor, screenW, screenH);
                if (projected == null) {
                    continue; // Behind camera
                }
                // Subtle distance scaling so far kills remain readable and close kills stay crisp
                float distScale = (float) Math.max(0.55, Math.min(1.25, 7.5 / Math.max(2.5, projected.distance)));
                renderOverlayAt(context, cfg, elapsed, popup.title(), popup.subtitle(), popup.streakLine(),
                        projected.screenX, projected.screenY, distScale);
            } else {
                // Fallback position when victim position is unavailable
                float x = screenW / 2.0f;
                float y = (screenH * cfg.yPercent) + cfg.yOffset;
                renderOverlayAt(context, cfg, elapsed, popup.title(), popup.subtitle(), popup.streakLine(),
                        x, y, 1.0f);
            }
        }
    }

    private record Projected(float screenX, float screenY, double distance) {
    }

    private static Projected projectToScreen(MinecraftClient client, Vec3d worldPos, int screenW, int screenH) {
        Camera camera = client.gameRenderer.getCamera();
        Vec3d camPos = camera.getCameraPos();
        double dx = worldPos.x - camPos.x;
        double dy = worldPos.y - camPos.y;
        double dz = worldPos.z - camPos.z;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

        // Rotate world delta into camera space (camera looks down -Z)
        Quaternionf invRot = new Quaternionf(camera.getRotation()).conjugate();
        Vector3f view = new Vector3f((float) dx, (float) dy, (float) dz).rotate(invRot);

        // Behind camera check
        if (view.z >= -0.05f) {
            return null;
        }

        double fovDeg = client.options.getFov().getValue();
        double fovRad = Math.toRadians(fovDeg);
        double halfH = Math.tan(fovRad / 2.0);
        double aspect = (double) screenW / Math.max(1.0, (double) screenH);

        double ndcX = (view.x / (-view.z)) / (halfH * aspect);
        double ndcY = (view.y / (-view.z)) / halfH;

        float screenX = (float) ((ndcX + 1.0) * 0.5 * screenW);
        float screenY = (float) ((1.0 - ndcY) * 0.5 * screenH);

        return new Projected(screenX, screenY, distance);
    }

    public static void renderOverlay(DrawContext context, KillstreakConfig cfg, long elapsed,
                                     String titleStr, String subtitleStr, String streakStr) {
        float x = context.getScaledWindowWidth() / 2.0f;
        float y = (context.getScaledWindowHeight() * cfg.yPercent) + cfg.yOffset;
        renderOverlayAt(context, cfg, elapsed, titleStr, subtitleStr, streakStr, x, y, 1.0f);
    }

    public static void renderOverlayAt(DrawContext context, KillstreakConfig cfg, long elapsed,
                                       String titleStr, String subtitleStr, String streakStr,
                                       float centerX, float startY, float extraScale) {
        long totalDuration = (long) cfg.fadeInMs + cfg.stayMs + cfg.fadeOutMs;
        if (totalDuration <= 0 || elapsed < 0 || elapsed >= totalDuration) {
            return;
        }

        float alphaFloat;
        if (cfg.fadeInMs > 0 && elapsed < cfg.fadeInMs) {
            alphaFloat = elapsed / (float) cfg.fadeInMs;
        } else if (elapsed < cfg.fadeInMs + cfg.stayMs) {
            alphaFloat = 1.0f;
        } else if (cfg.fadeOutMs > 0) {
            long fadeElapsed = elapsed - cfg.fadeInMs - cfg.stayMs;
            alphaFloat = 1.0f - (fadeElapsed / (float) cfg.fadeOutMs);
        } else {
            alphaFloat = 0.0f;
        }

        int alpha = Math.max(0, Math.min(255, (int) (alphaFloat * 255.0f)));
        if (alpha < 5) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.textRenderer == null) {
            return;
        }
        TextRenderer tr = client.textRenderer;

        int titleRgb = KillstreakConfig.parseHexColor(cfg.titleColor, 0xFF3333);
        int subtitleRgb = KillstreakConfig.parseHexColor(cfg.subtitleColor, 0xFFFFFF);
        int streakRgb = KillstreakConfig.parseHexColor(cfg.streakColor, 0xD0D0D0);

        int titleArgb = (alpha << 24) | titleRgb;
        int subtitleArgb = (alpha << 24) | subtitleRgb;
        int streakArgb = (alpha << 24) | streakRgb;

        Matrix3x2fStack matrices = context.getMatrices();

        float popScale = 1.0f;
        if (cfg.fadeInMs > 0 && elapsed < cfg.fadeInMs) {
            float progress = elapsed / (float) cfg.fadeInMs;
            popScale = 1.18f - 0.18f * progress;
        }

        float tScale = cfg.titleScale * extraScale;
        float sScale = cfg.subtitleScale * extraScale;
        float stScale = cfg.streakScale * extraScale;
        float spacing = cfg.lineSpacing * extraScale;

        float totalH = 0.0f;
        if (!titleStr.isEmpty()) totalH += tr.fontHeight * tScale;
        if (!subtitleStr.isEmpty()) totalH += spacing + tr.fontHeight * sScale;
        if (cfg.showStreakLine && !streakStr.isEmpty()) totalH += Math.max(1.0f, spacing - 1.0f) + tr.fontHeight * stScale;

        // Anchor so the block sits cleanly ABOVE the player's head
        float cursorY = startY - totalH;

        // Line 1: "+1 KILL" (big bold red)
        if (!titleStr.isEmpty()) {
            MutableText titleText = Text.literal(titleStr).setStyle(Style.EMPTY.withBold(cfg.titleBold));
            int titleW = tr.getWidth(titleText);
            float scaledH = tr.fontHeight * tScale;

            matrices.pushMatrix();
            matrices.translate(centerX, cursorY + scaledH / 2.0f);
            matrices.scale(tScale * popScale, tScale * popScale);
            context.drawText(tr, titleText, -titleW / 2, -tr.fontHeight / 2, titleArgb, cfg.shadow);
            matrices.popMatrix();

            cursorY += scaledH + spacing;
        }

        // Line 2: victim name (e.g. "FranCeskoKits", crisp white)
        if (!subtitleStr.isEmpty()) {
            Text subText = Text.literal(subtitleStr);
            int subW = tr.getWidth(subText);
            float scaledH = tr.fontHeight * sScale;

            matrices.pushMatrix();
            matrices.translate(centerX, cursorY);
            matrices.scale(sScale, sScale);
            context.drawText(tr, subText, -subW / 2, 0, subtitleArgb, cfg.shadow);
            matrices.popMatrix();

            cursorY += scaledH + Math.max(1.0f, spacing - 1.0f);
        }

        // Line 3: "{streak}x STREAK" (soft silver-gray, shown on 2+ streak)
        if (cfg.showStreakLine && !streakStr.isEmpty()) {
            Text streakText = Text.literal(streakStr);
            int streakW = tr.getWidth(streakText);

            matrices.pushMatrix();
            matrices.translate(centerX, cursorY);
            matrices.scale(stScale, stScale);
            context.drawText(tr, streakText, -streakW / 2, 0, streakArgb, cfg.shadow);
            matrices.popMatrix();
        }
    }
}
