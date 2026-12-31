package ru.vasyulka;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Настройки. Три слота: config/vasyulka-1.json ... vasyulka-3.json. */
public final class Config {
    public static final class Profile {
        public String serverContains;
        public List<String> commands;
        public String priceCommand;

        public Profile(String serverContains) {
            this.serverContains = serverContains;
            this.commands = new ArrayList<>(List.of("spawn", "home", "ah", "balance"));
            this.priceCommand = "ah search {item}";
        }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public transient int slot = 1;

    // небо и атмосфера
    public int sky;
    public boolean aurora;
    public boolean nebula;
    public boolean shimmer;
    public boolean stars;
    public int time;
    public int weather;
    public int fogColor;
    public int fogDistance;

    // визуал
    public int particles;
    public int hands;
    public boolean jumpCircles;
    public boolean freelook = true;

    // HUD
    public int style;
    public boolean hudWatermark = true;
    public boolean hudTarget = true;
    public boolean hudEffects = true;
    public boolean hudArmor = true;
    public boolean hudBinds = true;
    public boolean hudCooldowns = true;

    // помощники
    public boolean auctionPrice = true;
    public boolean chatTimers = true;
    public boolean itemCounter = true;
    public int trapSeconds = 15;
    public int plastSeconds = 20;

    public List<String> friends = new ArrayList<>();
    public List<Profile> profiles = new ArrayList<>(List.of(
            new Profile("funtime"),
            new Profile("reallyworld"),
            new Profile("hollyworld"),
            new Profile("")));

    private static Path dir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    private static Path file(int slot) {
        return dir().resolve("vasyulka-" + slot + ".json");
    }

    public static int lastSlot() {
        try {
            int slot = Integer.parseInt(Files.readString(dir().resolve("vasyulka-slot.txt")).trim());
            return slot >= 1 && slot <= 3 ? slot : 1;
        } catch (IOException | NumberFormatException e) {
            return 1;
        }
    }

    public static Config load(int slot) {
        Config config = null;
        boolean broken = false;
        if (Files.exists(file(slot))) {
            try {
                config = GSON.fromJson(Files.readString(file(slot)), Config.class);
            } catch (IOException | RuntimeException e) {
                broken = true;
                System.err.println("[Vasyulka] Не удалось прочитать конфиг: " + e.getMessage());
            }
        }
        if (config == null) config = new Config();
        if (config.friends == null) config.friends = new ArrayList<>();
        if (config.profiles == null) config.profiles = new Config().profiles;
        config.slot = slot;
        // Сломанный файл не перезаписываем, чтобы его можно было исправить руками.
        if (!broken) config.save();
        return config;
    }

    public void save() {
        write(slot);
        try {
            Files.writeString(dir().resolve("vasyulka-slot.txt"), Integer.toString(slot));
        } catch (IOException e) {
            System.err.println("[Vasyulka] Не удалось сохранить конфиг: " + e.getMessage());
        }
    }

    /** Записывает текущие настройки в другой слот, не переключаясь на него. */
    public void write(int target) {
        try {
            Files.writeString(file(target), GSON.toJson(this));
        } catch (IOException e) {
            System.err.println("[Vasyulka] Не удалось сохранить конфиг: " + e.getMessage());
        }
    }

    public boolean isFriend(String name) {
        return friends.stream().anyMatch(friend -> friend.equalsIgnoreCase(name));
    }

    public void toggleFriend(String name) {
        if (name.isBlank()) return;
        if (!friends.removeIf(f -> f.equalsIgnoreCase(name))) friends.add(name);
        save();
    }
}
