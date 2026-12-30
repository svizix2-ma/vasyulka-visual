package ru.vasyulka;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public final class MenuScreen extends Screen {
    private static final String[] ON_OFF = {"выкл", "вкл"};
    private static final String[] SLOTS = {"1", "2", "3"};
    public static final String[] HANDS = {"обычные", "ниже", "компактные", "дальше"};

    public MenuScreen() {
        super(Component.literal("Vasyulka Visuals"));
    }

    @Override
    protected void init() {
        cycle(0, 0, "Небо", Ambience.SKIES, () -> config().sky, v -> config().sky = v);
        cycle(1, 0, "Сияние", ON_OFF, () -> config().aurora ? 1 : 0, v -> config().aurora = v == 1);
        cycle(0, 1, "Время", Ambience.TIMES, () -> config().time, v -> config().time = v);
        cycle(1, 1, "Погода", Ambience.WEATHERS, () -> config().weather, v -> config().weather = v);
        cycle(0, 2, "Туман", Ambience.FOG_COLORS, () -> config().fogColor, v -> config().fogColor = v);
        cycle(1, 2, "Дальность", Ambience.FOG_DISTANCES, () -> config().fogDistance, v -> config().fogDistance = v);
        cycle(0, 3, "Частицы", Ambience.PARTICLES, () -> config().particles, v -> config().particles = v);
        cycle(1, 3, "Руки", HANDS, () -> config().hands, v -> config().hands = v);
        cycle(0, 4, "HUD эффекты", ON_OFF, () -> config().hudEffects ? 1 : 0, v -> config().hudEffects = v == 1);
        cycle(1, 4, "HUD броня", ON_OFF, () -> config().hudArmor ? 1 : 0, v -> config().hudArmor = v == 1);
        cycle(0, 5, "HUD кулдауны", ON_OFF, () -> config().hudCooldowns ? 1 : 0, v -> config().hudCooldowns = v == 1);

        addRenderableWidget(Button.builder(Component.literal("Конфиг: " + SLOTS[config().slot - 1]), b -> {
            config().save();
            VasyulkaClient.config = Config.load(config().slot % 3 + 1);
            rebuildWidgets();
        }).bounds(x(1), y(5), 150, 20).build());

        EditBox nick = new EditBox(font, x(0), y(6), 150, 20, Component.literal("Ник друга"));
        nick.setMaxLength(16);
        addRenderableWidget(nick);
        addRenderableWidget(Button.builder(Component.literal("Добавить / убрать друга"), b -> {
            config().toggleFriend(nick.getValue().trim());
            nick.setValue("");
        }).bounds(x(1), y(6), 150, 20).build());
    }

    private static Config config() {
        return VasyulkaClient.config;
    }

    private int x(int column) {
        return width / 2 - 154 + column * 158;
    }

    private int y(int row) {
        return height / 2 - 82 + row * 24;
    }

    private void cycle(int column, int row, String label, String[] names, IntSupplier get, IntConsumer set) {
        addRenderableWidget(Button.builder(label(label, names, get), b -> {
            set.accept(Math.floorMod(get.getAsInt() + 1, names.length));
            config().save();
            b.setMessage(label(label, names, get));
        }).bounds(x(column), y(row), 150, 20).build());
    }

    private static Component label(String label, String[] names, IntSupplier get) {
        return Component.literal(label + ": " + names[Math.floorMod(get.getAsInt(), names.length)]);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
