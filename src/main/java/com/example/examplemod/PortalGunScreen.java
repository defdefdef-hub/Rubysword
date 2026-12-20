package com.example.examplemod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Locale;
import java.util.Random;

@OnlyIn(Dist.CLIENT)
public class PortalGunScreen extends Screen {

    private static final int PANEL_W = 300;
    private static final int PANEL_H = 216;
    private static final Random RANDOM = new Random();

    private record Preset(String code, String label, int accentColor) {}

    private static final List<Preset> PRESETS = List.of(
            new Preset("c-137", "C-137", 0xFF39FF14),
            new Preset("c-727", "C-727", 0xFF2EE6A6),
            new Preset("citadel", "Цитадель", 0xFF4CC9F0),
            new Preset("cronenberg", "Кроненберг", 0xFFFF9F1C),
            new Preset("birdperson", "Птичья", 0xFFA29BFE),
            new Preset("purge", "Судная ночь", 0xFFFF4D6D),
            new Preset("diamond", "Алмазы", 0xFF00F5D4),
            new Preset("pizza", "Пицца", 0xFFFFBE0B),
            new Preset("redstone", "Редстоун", 0xFFFF3B30),
            new Preset("overworld", "Обычный", 0xFF7AE582),
            new Preset("nether", "Незер", 0xFFE63946),
            new Preset("end", "Энд", 0xFFC77DFF)
    );

    private EditBox dimensionField;
    private String selectedPreview = "C-137";
    private String statusText = "ГОТОВО К ПРЫЖКУ";
    private long openTimeMs;

    public PortalGunScreen() {
        super(Component.literal("PORTAL GUN v2.6"));
    }

    @Override
    protected void init() {
        this.openTimeMs = System.currentTimeMillis();

        int left = (this.width - PANEL_W) / 2;
        int top = (this.height - PANEL_H) / 2;

        // Поле ввода кода вселенной внутри LCD-экрана
        this.dimensionField = new EditBox(
                this.font,
                left + 20,
                top + 52,
                PANEL_W - 108,
                20,
                Component.literal("Код измерения")
        );
        this.dimensionField.setMaxLength(32);
        this.dimensionField.setValue("c-137");
        this.dimensionField.setTextColor(0xFF39FF14);
        this.dimensionField.setTextColorUneditable(0xFF228822);
        this.dimensionField.setResponder(val -> {
            String trimmed = val.trim().toUpperCase(Locale.ROOT);
            this.selectedPreview = trimmed.isEmpty() ? "---" : trimmed;
        });
        this.addRenderableWidget(this.dimensionField);

        // Кнопка случайной вселенной C-1..C-9999
        this.addRenderableWidget(Button.builder(Component.literal("RNG"), b -> {
            int num = 1 + RANDOM.nextInt(9999);
            String code = "c-" + num;
            this.dimensionField.setValue(code);
            this.selectedPreview = code.toUpperCase(Locale.ROOT);
            this.statusText = "ВЫБРАНА СЛУЧАЙНАЯ ВСЕЛЕННАЯ";
        }).bounds(left + PANEL_W - 82, top + 52, 62, 20).build());

        // Сетка пресетов 3x4
        int cols = 3;
        int btnW = 86;
        int btnH = 18;
        int gapX = 6;
        int gapY = 5;
        int gridLeft = left + (PANEL_W - (cols * btnW + (cols - 1) * gapX)) / 2;
        int gridTop = top + 84;

        for (int i = 0; i < PRESETS.size(); i++) {
            Preset preset = PRESETS.get(i);
            int col = i % cols;
            int row = i / cols;
            int bx = gridLeft + col * (btnW + gapX);
            int by = gridTop + row * (btnH + gapY);

            this.addRenderableWidget(Button.builder(Component.literal(preset.label()), b -> {
                this.dimensionField.setValue(preset.code());
                this.selectedPreview = preset.code().toUpperCase(Locale.ROOT);
                this.statusText = "ЦЕЛЬ: " + preset.label().toUpperCase(Locale.ROOT);
            }).bounds(bx, by, btnW, btnH).build());
        }

        // Главная кнопка запуска портала
        this.addRenderableWidget(Button.builder(Component.literal("▶ ОТКРЫТЬ ПОРТАЛ"), b -> submitTeleport())
                .bounds(left + 20, top + PANEL_H - 32, PANEL_W - 40, 22)
                .build());

        this.setInitialFocus(this.dimensionField);
    }

    private void submitTeleport() {
        String text = this.dimensionField.getValue().trim().toLowerCase(Locale.ROOT);
        if (text.isEmpty()) {
            this.statusText = "ОШИБКА: ВВЕДИТЕ КОД";
            return;
        }
        PacketDistributor.sendToServer(new ExampleMod.PortalRequestPayload(text));
        this.onClose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Enter сразу открывает портал
        if (keyCode == 257 || keyCode == 335) {
            submitTeleport();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);

        int left = (this.width - PANEL_W) / 2;
        int top = (this.height - PANEL_H) / 2;
        int right = left + PANEL_W;
        int bottom = top + PANEL_H;

        float elapsed = (System.currentTimeMillis() - this.openTimeMs) / 1000.0f;
        int pulse = (int) (170 + 85 * Math.sin(elapsed * 4.5));
        int neonBorder = (pulse << 24) | 0x39FF14;

        // Внешнее свечение и корпус
        g.fill(left - 3, top - 3, right + 3, bottom + 3, 0x5539FF14);
        g.fill(left, top, right, bottom, 0xF0101614);
        drawBorder(g, left, top, right, bottom, neonBorder);

        // Верхняя полоса заголовка
        g.fill(left + 1, top + 1, right - 1, top + 20, 0xFF19241E);
        g.drawString(this.font, "● " + this.title.getString(), left + 10, top + 6, 0xFF39FF14, false);
        g.drawString(this.font, "C-1..C-9999", right - 68, top + 6, 0xFF88AA88, false);

        // LCD-дисплей
        int lcdLeft = left + 16;
        int lcdTop = top + 26;
        int lcdRight = right - 16;
        int lcdBottom = top + 77;
        g.fill(lcdLeft, lcdTop, lcdRight, lcdBottom, 0xFF071A0A);
        drawBorder(g, lcdLeft, lcdTop, lcdRight, lcdBottom, 0xFF28B828);

        // Бегущая скан-линия по LCD
        int scanY = lcdTop + 1 + (int) ((elapsed * 32) % (lcdBottom - lcdTop - 2));
        g.fill(lcdLeft + 1, scanY, lcdRight - 1, scanY + 1, 0x3339FF14);

        // Крупный код выбранного измерения + статус
        g.drawString(this.font, "ЦЕЛЬ: " + this.selectedPreview, lcdLeft + 6, lcdTop + 6, 0xFF55FF55, false);
        g.drawString(this.font, this.statusText, lcdRight - this.font.width(this.statusText) - 6, lcdTop + 6, 0xFF99CC99, false);

        // Рендер кнопок и поля ввода поверх корпуса
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawBorder(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        g.fill(x1, y1, x2, y1 + 1, color);
        g.fill(x1, y2 - 1, x2, y2, color);
        g.fill(x1, y1, x1 + 1, y2, color);
        g.fill(x2 - 1, y1, x2, y2, color);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}