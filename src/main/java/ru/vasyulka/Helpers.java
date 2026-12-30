package ru.vasyulka;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Помощники для серверов: команды и таймеры. Одно нажатие = одно действие. */
public final class Helpers {
    static final Map<String, Long> TIMERS = new LinkedHashMap<>();
    private static long lastCommand;

    private Helpers() {
    }

    private static Config.Profile profile(Minecraft client) {
        ServerData server = client.getCurrentServer();
        String address = server == null ? "" : server.ip.toLowerCase(Locale.ROOT);
        for (Config.Profile profile : VasyulkaClient.config.profiles) {
            if (profile.serverContains != null && address.contains(profile.serverContains)) return profile;
        }
        return new Config.Profile("");
    }

    static void command(Minecraft client, int index) {
        Config.Profile profile = profile(client);
        if (profile.commands == null || index >= profile.commands.size()) return;
        send(client, profile.commands.get(index));
    }

    static void price(Minecraft client) {
        ItemStack stack = client.player.getMainHandItem();
        String template = profile(client).priceCommand;
        if (stack.isEmpty() || template == null) return;
        send(client, template.replace("{item}", stack.getHoverName().getString()));
    }

    private static void send(Minecraft client, String command) {
        long now = System.currentTimeMillis();
        if (command == null || command.isBlank() || now - lastCommand < 1000) return;
        lastCommand = now;
        client.player.connection.sendCommand(command.startsWith("/") ? command.substring(1) : command);
    }

    static void toggleTimer(Minecraft client, int index) {
        Config.Profile profile = profile(client);
        if (profile.timers == null || index >= profile.timers.size()) return;
        Config.TimerPreset preset = profile.timers.get(index);
        if (TIMERS.remove(preset.name) == null) {
            TIMERS.put(preset.name, System.currentTimeMillis() + preset.seconds * 1000L);
        }
    }
}
