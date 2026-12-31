package ru.vasyulka;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Помощники для серверов. Одно нажатие = одно действие, за игрока ничего не делается. */
public final class Helpers {
    public record Timer(long start, long end) {
    }

    static final Map<String, Timer> TIMERS = new LinkedHashMap<>();
    static int traps;
    static int plasts;

    private static final Pattern PRICE = Pattern.compile(
            "(?iu)(?:цена|стоимость|price)\\D{0,8}?(\\d[\\d ,.\\u00a0]*)");
    private static final Pattern EVENT = Pattern.compile(
            "(?iu)(ивент|аирдроп|air ?drop|мистическ\\p{L}*|маяк|вулкан|метеорит)");
    private static final Pattern MINUTES = Pattern.compile("(?iu)(\\d{1,3})\\s*мин\\p{L}*");
    private static final Pattern SECONDS = Pattern.compile("(?iu)(\\d{1,3})\\s*сек\\p{L}*");
    private static final Pattern SHORT = Pattern.compile("(?iu)(\\d{1,3})\\s*м\\s*(\\d{1,2})\\s*с(?!\\p{L})");

    private static long lastCommand;
    private static int ticks;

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

    static String commandName(Minecraft client, int index) {
        Config.Profile profile = profile(client);
        if (profile.commands == null || index >= profile.commands.size()) return "не задана";
        return "/" + profile.commands.get(index);
    }

    static void command(Minecraft client, int index) {
        Config.Profile profile = profile(client);
        if (profile.commands == null || index >= profile.commands.size()) return;
        send(client, profile.commands.get(index));
    }

    static void price(Minecraft client) {
        if (client.player == null) return;
        ItemStack stack = client.player.getMainHandItem();
        String template = profile(client).priceCommand;
        if (stack.isEmpty() || template == null) return;
        send(client, template.replace("{item}", stack.getHoverName().getString()));
    }

    private static void send(Minecraft client, String command) {
        long now = System.currentTimeMillis();
        if (client.player == null || command == null || command.isBlank() || now - lastCommand < 1000) return;
        lastCommand = now;
        client.player.connection.sendCommand(command.startsWith("/") ? command.substring(1) : command);
    }

    static void toggleTimer(String name, int seconds) {
        if (TIMERS.remove(name) == null) start(name, seconds);
    }

    private static void start(String name, int seconds) {
        long now = System.currentTimeMillis();
        TIMERS.put(name, new Timer(now, now + seconds * 1000L));
    }

    static void tick(Minecraft client) {
        long now = System.currentTimeMillis();
        TIMERS.values().removeIf(timer -> timer.end() <= now);
        if (++ticks % 10 != 0) return;
        int trapCount = 0;
        int plastCount = 0;
        var inventory = client.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
            if (name.contains("трапк")) trapCount += stack.getCount();
            else if (name.startsWith("пласт") || name.contains(" пласт")) plastCount += stack.getCount();
        }
        traps = trapCount;
        plasts = plastCount;
    }

    /** Дописывает в подсказку предмета цену за одну штуку, если в ней есть общая цена. */
    static void tooltip(ItemStack stack, List<Component> lines) {
        if (!VasyulkaClient.config.auctionPrice || stack.getCount() < 2) return;
        for (Component line : lines) {
            String text = line.getString();
            String lower = text.toLowerCase(Locale.ROOT);
            if (lower.contains("за шт") || lower.contains("за 1 ")) return;
            Matcher matcher = PRICE.matcher(text);
            if (!matcher.find()) continue;
            double total = number(matcher.group(1));
            if (total <= 0) return;
            double one = total / stack.getCount();
            String formatted = String.format(Locale.US, one < 100 ? "%,.2f" : "%,.0f", one);
            lines.add(Component.literal("§bЗа штуку: $" + formatted));
            return;
        }
    }

    private static double number(String raw) {
        String text = raw.replace(" ", "").replace("\u00a0", "").replace(",", "");
        while (text.endsWith(".")) text = text.substring(0, text.length() - 1);
        int first = text.indexOf('.');
        // "1.500.000" и "1.500" — разделители тысяч, "12.5" — дробная часть.
        if (first >= 0 && (first != text.lastIndexOf('.') || text.length() - first == 4)) {
            text = text.replace(".", "");
        }
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static void chat(String message) {
        if (!VasyulkaClient.config.chatTimers) return;
        Matcher event = EVENT.matcher(message);
        if (!event.find()) return;
        Matcher minutes = MINUTES.matcher(message);
        Matcher seconds = SECONDS.matcher(message);
        int total = 0;
        Matcher shortForm = SHORT.matcher(message);
        if (shortForm.find()) {
            total = Integer.parseInt(shortForm.group(1)) * 60 + Integer.parseInt(shortForm.group(2));
        } else {
            if (minutes.find()) total += Integer.parseInt(minutes.group(1)) * 60;
            if (seconds.find()) total += Integer.parseInt(seconds.group(1));
        }
        if (total < 5 || total > 7200) return;
        String word = event.group(1).toLowerCase(Locale.ROOT);
        start(Character.toUpperCase(word.charAt(0)) + word.substring(1), total);
    }
}
