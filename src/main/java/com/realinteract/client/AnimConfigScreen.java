package com.realinteract.client;

import com.realinteract.AnimConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class AnimConfigScreen extends Screen {
    public AnimConfigScreen() { super(Component.literal("Настройки анимаций")); }
    @Override public boolean isPauseScreen() { return false; }

    private void addToggle(int x, int y, String name, BooleanSupplier get, Consumer<Boolean> set) {
        boolean on = get.getAsBoolean();
        addRenderableWidget(Button.builder(Component.literal(name + ": " + (on ? "§aВКЛ" : "§cВЫКЛ")), b -> {
            set.accept(!on); AnimConfig.save(); init();
        }).bounds(x, y, 152, 20).build());
    }

    @Override
    protected void init() {
        clearWidgets();
        AnimConfig c = AnimConfig.INSTANCE;
        int lx = width / 2 - 158, rx = width / 2 + 6, y = height / 2 - 68;
        addToggle(lx, y,       "Ходьба",          () -> c.walk,     v -> c.walk = v);
        addToggle(rx, y,       "Бег",             () -> c.run,      v -> c.run = v);
        addToggle(lx, y + 24,  "Приседание",      () -> c.crouch,   v -> c.crouch = v);
        addToggle(rx, y + 24,  "Прыжки/Посадка",  () -> c.jump,     v -> c.jump = v);
        addToggle(lx, y + 48,  "Падение",         () -> c.fall,     v -> c.fall = v);
        addToggle(rx, y + 48,  "Плавание",        () -> c.swim,     v -> c.swim = v);
        addToggle(lx, y + 72,  "Лестница",        () -> c.climb,    v -> c.climb = v);
        addToggle(rx, y + 72,  "Повороты",        () -> c.turn,     v -> c.turn = v);
        addToggle(lx, y + 96,  "Дыхание",         () -> c.idle,     v -> c.idle = v);
        addToggle(rx, y + 96,  "Взаимодействия",  () -> c.interact, v -> c.interact = v);

        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose())
                .bounds(width / 2 - 48, y + 128, 96, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.fill(width / 2 - 168, height / 2 - 92, width / 2 + 168, height / 2 + 86, 0xEE14161A);
        g.renderOutline(width / 2 - 168, height / 2 - 92, 336, 178, 0xFFA5844C);
        g.drawCenteredString(font, "§6Real Interact — Настройки анимаций (клавиша O)", width / 2, height / 2 - 83, 0xFFEAE0CE);
        super.render(g, mx, my, pt);
    }
}
