package ru.vasyulka;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Все функции мода: что написано на карточке, что делает клик и какая клавиша назначена. */
public final class Modules {
    public enum Category { VISUAL, SKY, HUD, HELP }

    /**
     * enabled == null — это не переключатель (выбор из списка или действие).
     * value == null — дополнительной подписи нет.
     */
    public record Module(String id, String name, Category category, KeyMapping key,
                         BooleanSupplier enabled, Supplier<String> value, Runnable action) {
    }

    public static final List<Module> ALL = new ArrayList<>();
    private static final int[] SECONDS = {10, 15, 20, 30, 45, 60};

    private static KeyMapping.Category category;

    private Modules() {
    }

    private static Config config() {
        return VasyulkaClient.config;
    }

    static void init(KeyMapping.Category keys) {
        category = keys;

        particle("snow", "Снег", 1);
        particle("sakura", "Сакура", 2);
        particle("autumn", "Осенние листья", 3);
        cycle("hands", "Свои руки", Category.VISUAL, MenuScreen.HANDS, () -> config().hands, v -> config().hands = v);
        toggle("circles", "Круги от прыжка", Category.VISUAL, () -> config().jumpCircles, v -> config().jumpCircles = v);

        toggle("aurora", "Aurora", Category.SKY, () -> config().aurora, v -> config().aurora = v);
        toggle("nebula", "Nebula", Category.SKY, () -> config().nebula, v -> config().nebula = v);
        toggle("shimmer", "Переливы", Category.SKY, () -> config().shimmer, v -> config().shimmer = v);
        toggle("stars", "Звёзды", Category.SKY, () -> config().stars, v -> config().stars = v);
        cycle("sky", "Цвет неба", Category.SKY, Ambience.SKIES, () -> config().sky, v -> config().sky = v);
        cycle("fog", "Цвет тумана", Category.SKY, Ambience.FOG_COLORS, () -> config().fogColor, v -> config().fogColor = v);
        cycle("fogdistance", "Дальность тумана", Category.SKY, Ambience.FOG_DISTANCES,
                () -> config().fogDistance, v -> config().fogDistance = v);
        cycle("time", "Время суток", Category.SKY, Ambience.TIMES, () -> config().time, v -> config().time = v);
        cycle("weather", "Погода", Category.SKY, Ambience.WEATHERS, () -> config().weather, v -> config().weather = v);

        toggle("watermark", "Верхняя плашка", Category.HUD, () -> config().hudWatermark, v -> config().hudWatermark = v);
        toggle("target", "HP цели", Category.HUD, () -> config().hudTarget, v -> config().hudTarget = v);
        toggle("effects", "Эффекты", Category.HUD, () -> config().hudEffects, v -> config().hudEffects = v);
        toggle("armor", "Броня", Category.HUD, () -> config().hudArmor, v -> config().hudArmor = v);
        toggle("binds", "Бинды", Category.HUD, () -> config().hudBinds, v -> config().hudBinds = v);
        toggle("cooldowns", "Кулдауны", Category.HUD, () -> config().hudCooldowns, v -> config().hudCooldowns = v);

        toggle("auction", "Цена за штуку", Category.HELP, () -> config().auctionPrice, v -> config().auctionPrice = v);
        toggle("chattimers", "Таймеры из чата", Category.HELP, () -> config().chatTimers, v -> config().chatTimers = v);
        toggle("counter", "Трапки и пласты", Category.HELP, () -> config().itemCounter, v -> config().itemCounter = v);
        timer("timer1", "Таймер трапки", () -> config().trapSeconds, v -> config().trapSeconds = v);
        timer("timer2", "Таймер пласта", () -> config().plastSeconds, v -> config().plastSeconds = v);
        add("price", "Поиск на аукционе", Category.HELP, null, () -> "предмет в руке",
                () -> Helpers.price(Minecraft.getInstance()));
        for (int i = 0; i < 4; i++) {
            int index = i;
            add("command" + (i + 1), "Команда " + (i + 1), Category.HELP, null,
                    () -> Helpers.commandName(Minecraft.getInstance(), index),
                    () -> Helpers.command(Minecraft.getInstance(), index));
        }
    }

    private static KeyMapping key(String id) {
        return KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.vasyulka." + id, InputConstants.UNKNOWN.getValue(), category));
    }

    private static void add(String id, String name, Category group, BooleanSupplier enabled,
                            Supplier<String> value, Runnable action) {
        ALL.add(new Module(id, name, group, key(id), enabled, value, action));
    }

    private static void toggle(String id, String name, Category group, BooleanSupplier get, Consumer<Boolean> set) {
        add(id, name, group, get, null, () -> set.accept(!get.getAsBoolean()));
    }

    private static void particle(String id, String name, int mode) {
        add(id, name, Category.VISUAL, () -> config().particles == mode, null,
                () -> config().particles = config().particles == mode ? 0 : mode);
    }

    private static void cycle(String id, String name, Category group, String[] names,
                              Supplier<Integer> get, Consumer<Integer> set) {
        add(id, name, group, null, () -> names[Math.floorMod(get.get(), names.length)],
                () -> set.accept(Math.floorMod(get.get() + 1, names.length)));
    }

    private static void timer(String id, String name, Supplier<Integer> get, Consumer<Integer> set) {
        // Клик в меню меняет длительность, клавиша запускает и останавливает отсчёт.
        ALL.add(new Module(id, name, Category.HELP, key(id), null, () -> get.get() + " сек", () -> {
            int next = SECONDS[0];
            for (int seconds : SECONDS) {
                if (seconds > get.get()) {
                    next = seconds;
                    break;
                }
            }
            set.accept(next);
        }));
    }

    /** Действие по нажатию назначенной клавиши в игре. */
    static void press(Module module) {
        switch (module.id()) {
            case "timer1" -> Helpers.toggleTimer("Трапка", config().trapSeconds);
            case "timer2" -> Helpers.toggleTimer("Пласт", config().plastSeconds);
            default -> {
                module.action().run();
                config().save();
            }
        }
    }
}
