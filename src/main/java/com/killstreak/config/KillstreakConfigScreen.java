package com.killstreak.config;

import com.killstreak.audio.KillstreakSound;
import com.killstreak.hud.KillstreakHud;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.nio.file.Path;

public class KillstreakConfigScreen extends Screen {
    private final Screen parent;
    private final KillstreakConfig cfg = KillstreakConfig.get();

    private TextFieldWidget titleFormatField;
    private TextFieldWidget subtitleFormatField;
    private TextFieldWidget streakFormatField;
    private TextFieldWidget titleColorField;
    private TextFieldWidget subtitleColorField;
    private TextFieldWidget streakColorField;
    private TextFieldWidget titleScaleField;
    private TextFieldWidget subtitleScaleField;
    private TextFieldWidget yOffsetField;
    private TextFieldWidget stayMsField;
    private TextFieldWidget soundSourceField;
    private TextFieldWidget soundVolumeField;
    private TextFieldWidget timeoutField;

    private long previewStartMs = 0L;

    public KillstreakConfigScreen(Screen parent) {
        super(Text.translatable("killstreak.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int colW = 150;
        int gap = 12;
        int leftX = this.width / 2 - colW - gap / 2;
        int rightX = this.width / 2 + gap / 2;
        int y = 26;
        int rowH = 30;

        // Row 1: Enabled / Target mode
        addDrawableChild(ButtonWidget.builder(toggleText("killstreak.enabled", cfg.enabled), btn -> {
            cfg.enabled = !cfg.enabled;
            btn.setMessage(toggleText("killstreak.enabled", cfg.enabled));
        }).dimensions(leftX, y, colW, 18).build());

        addDrawableChild(ButtonWidget.builder(
                Text.translatable("killstreak.target_mode").append(": ").append(Text.translatable(cfg.targetMode.getTranslationKey())),
                btn -> {
                    cfg.targetMode = cfg.targetMode.next();
                    btn.setMessage(Text.translatable("killstreak.target_mode").append(": ").append(Text.translatable(cfg.targetMode.getTranslationKey())));
                }).dimensions(rightX, y, colW, 18).build());
        y += 24;

        // Row 2: Title format / Subtitle format
        titleFormatField = addField(leftX, y + 9, colW, cfg.titleFormat, 64);
        subtitleFormatField = addField(rightX, y + 9, colW, cfg.subtitleFormat, 64);
        y += rowH;

        // Row 3: Show streak line / Streak format
        addDrawableChild(ButtonWidget.builder(toggleText("killstreak.show_streak", cfg.showStreakLine), btn -> {
            cfg.showStreakLine = !cfg.showStreakLine;
            btn.setMessage(toggleText("killstreak.show_streak", cfg.showStreakLine));
        }).dimensions(leftX, y + 9, colW, 18).build());
        streakFormatField = addField(rightX, y + 9, colW, cfg.streakFormat, 64);
        y += rowH;

        // Row 4: Title color / Subtitle color
        titleColorField = addField(leftX, y + 9, colW - 22, cfg.titleColor, 16);
        subtitleColorField = addField(rightX, y + 9, colW - 22, cfg.subtitleColor, 16);
        y += rowH;

        // Row 5: Streak color / Shadow toggle
        streakColorField = addField(leftX, y + 9, colW - 22, cfg.streakColor, 16);
        addDrawableChild(ButtonWidget.builder(toggleText("killstreak.shadow", cfg.shadow), btn -> {
            cfg.shadow = !cfg.shadow;
            btn.setMessage(toggleText("killstreak.shadow", cfg.shadow));
        }).dimensions(rightX, y + 9, colW, 18).build());
        y += rowH;

        // Row 6: Title scale / Subtitle scale
        titleScaleField = addField(leftX, y + 9, colW, String.valueOf(cfg.titleScale), 8);
        subtitleScaleField = addField(rightX, y + 9, colW, String.valueOf(cfg.subtitleScale), 8);
        y += rowH;

        // Row 7: Y Offset / Duration
        yOffsetField = addField(leftX, y + 9, colW, String.format(java.util.Locale.US, "%.1f", cfg.yPercent * 100.0f), 8);
        stayMsField = addField(rightX, y + 9, colW, String.valueOf(cfg.stayMs), 8);
        y += rowH;

        // Row 8: Sound enabled / Volume
        addDrawableChild(ButtonWidget.builder(toggleText("killstreak.sound_enabled", cfg.soundEnabled), btn -> {
            cfg.soundEnabled = !cfg.soundEnabled;
            btn.setMessage(toggleText("killstreak.sound_enabled", cfg.soundEnabled));
        }).dimensions(leftX, y + 9, colW, 18).build());
        soundVolumeField = addField(rightX, y + 9, colW, String.valueOf((int) (cfg.soundVolume * 100)), 6);
        y += rowH;

        // Row 9: Sound source (full width)
        soundSourceField = addField(leftX, y + 9, colW * 2 + gap, cfg.soundSource, 256);
        y += rowH;

        // Row 10: Timeout / Open Sounds Folder
        timeoutField = addField(leftX, y + 9, colW, String.valueOf(cfg.resetTimeoutSeconds), 6);
        addDrawableChild(ButtonWidget.builder(Text.translatable("killstreak.open_sounds"), btn -> {
            Path soundsDir = KillstreakConfig.getSoundsDir();
            Util.getOperatingSystem().open(soundsDir.toFile());
        }).dimensions(rightX, y + 9, colW, 18).build());

        // Bottom action buttons
        int bottomY = this.height - 26;
        int btnW = 100;
        addDrawableChild(ButtonWidget.builder(Text.translatable("killstreak.preview"), btn -> {
            applyFieldsToConfig();
            previewStartMs = System.currentTimeMillis();
            KillstreakSound.playConfiguredSound();
        }).dimensions(this.width / 2 - btnW - 56, bottomY, btnW, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.translatable("killstreak.reset"), btn -> {
            KillstreakConfig.resetDefaults();
            this.clearAndInit();
        }).dimensions(this.width / 2 - 50, bottomY, btnW, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.translatable("killstreak.save"), btn -> {
            applyFieldsToConfig();
            KillstreakConfig.save();
            close();
        }).dimensions(this.width / 2 + 56, bottomY, btnW, 20).build());
    }

    private TextFieldWidget addField(int x, int y, int width, String initial, int maxLength) {
        TextFieldWidget field = new TextFieldWidget(this.textRenderer, x, y, width, 16, Text.empty());
        field.setMaxLength(maxLength);
        field.setText(initial == null ? "" : initial);
        addDrawableChild(field);
        return field;
    }

    private Text toggleText(String key, boolean value) {
        return Text.translatable(key).append(": ").append(Text.translatable(value ? "killstreak.on" : "killstreak.off"));
    }

    private void applyFieldsToConfig() {
        cfg.titleFormat = titleFormatField.getText();
        cfg.subtitleFormat = subtitleFormatField.getText();
        cfg.streakFormat = streakFormatField.getText();
        cfg.titleColor = titleColorField.getText().trim();
        cfg.subtitleColor = subtitleColorField.getText().trim();
        cfg.streakColor = streakColorField.getText().trim();
        cfg.titleScale = parseFloat(titleScaleField.getText(), cfg.titleScale);
        cfg.subtitleScale = parseFloat(subtitleScaleField.getText(), cfg.subtitleScale);
        cfg.yPercent = parseFloat(yOffsetField.getText(), cfg.yPercent * 100.0f) / 100.0f;
        cfg.stayMs = parseInt(stayMsField.getText(), cfg.stayMs);
        cfg.soundSource = soundSourceField.getText().trim();
        cfg.soundVolume = parseFloat(soundVolumeField.getText(), cfg.soundVolume * 100f) / 100f;
        cfg.resetTimeoutSeconds = parseInt(timeoutField.getText(), cfg.resetTimeoutSeconds);
        cfg.sanitize();
    }

    private static float parseFloat(String s, float fallback) {
        try {
            return Float.parseFloat(s.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static int parseInt(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        int colW = 150;
        int gap = 12;
        int leftX = this.width / 2 - colW - gap / 2;
        int rightX = this.width / 2 + gap / 2;

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 10, 0xFFFFFFFF);

        int y = 50;
        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.title_format"), leftX, y, 0xFFCCCCCC);
        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.subtitle_format"), rightX, y, 0xFFCCCCCC);
        y += 30;
        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.streak_format"), rightX, y, 0xFFCCCCCC);
        y += 30;
        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.title_color"), leftX, y, 0xFFCCCCCC);
        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.subtitle_color"), rightX, y, 0xFFCCCCCC);
        int titleRgb = KillstreakConfig.parseHexColor(titleColorField.getText(), 0xFF3333);
        int subRgb = KillstreakConfig.parseHexColor(subtitleColorField.getText(), 0xFFFFFF);
        context.fill(leftX + colW - 18, y + 9, leftX + colW, y + 25, 0xFF000000 | titleRgb);
        context.fill(rightX + colW - 18, y + 9, rightX + colW, y + 25, 0xFF000000 | subRgb);
        y += 30;
        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.streak_color"), leftX, y, 0xFFCCCCCC);
        int streakRgb = KillstreakConfig.parseHexColor(streakColorField.getText(), 0xD0D0D0);
        context.fill(leftX + colW - 18, y + 9, leftX + colW, y + 25, 0xFF000000 | streakRgb);
        y += 30;
        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.title_scale"), leftX, y, 0xFFCCCCCC);
        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.subtitle_scale"), rightX, y, 0xFFCCCCCC);
        y += 30;
        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.y_offset"), leftX, y, 0xFFCCCCCC);
        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.duration"), rightX, y, 0xFFCCCCCC);
        y += 30;
        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.sound_volume"), rightX, y, 0xFFCCCCCC);
        y += 30;
        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.sound_source"), leftX, y, 0xFFCCCCCC);
        y += 30;
        context.drawTextWithShadow(this.textRenderer, Text.translatable("killstreak.reset_timeout"), leftX, y, 0xFFCCCCCC);

        if (previewStartMs > 0L) {
            long elapsed = System.currentTimeMillis() - previewStartMs;
            String titlePreview = cfg.titleFormat.replace("{streak}", "3").replace("{kills}", "3").replace("{name}", "FranCeskoKits");
            String subPreview = cfg.subtitleFormat.replace("{streak}", "3").replace("{kills}", "3").replace("{name}", "FranCeskoKits");
            String streakPreview = cfg.showStreakLine
                    ? cfg.streakFormat.replace("{streak}", "3").replace("{kills}", "3").replace("{name}", "FranCeskoKits")
                    : "";
            KillstreakHud.renderOverlay(context, cfg, elapsed, titlePreview, subPreview, streakPreview);
            if (elapsed > (long) cfg.fadeInMs + cfg.stayMs + cfg.fadeOutMs) {
                previewStartMs = 0L;
            }
        }
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }
}
