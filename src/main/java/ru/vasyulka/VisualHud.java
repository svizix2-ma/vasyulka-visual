package ru.vasyulka;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** HUD в стиле макета: плашка, цель, эффекты, броня, бинды, кулдауны и таймеры. */
public final class VisualHud {
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] ROMAN = {"", " II", " III", " IV", " V", " VI", " VII", " VIII", " IX", " X"};
    private static final int WHITE = 0xFFFFFFFF;

    private static final Map<Item, float[]> COOLDOWN_START = new HashMap<>();
    private static LivingEntity target;
    private static long targetSeen;
    private static int frames;
    private static int fps;
    private static long frameWindow;

    private VisualHud() {
    }

    static void draw(GuiGraphicsExtractor graphics) {
        Minecraft client = Minecraft.getInstance();
        Player player = client.player;
        if (player == null) return;
        countFrame();
        Config config = VasyulkaClient.config;
        Theme theme = Theme.current();

        Draw d = new Draw(graphics);
        d.begin();

        if (config.hudWatermark) watermark(d, theme, client, player);
        if (config.hudTarget) target(d, theme, client);

        float left = 176;
        if (config.hudEffects) left = effects(d, theme, player, left);
        if (config.hudArmor) armor(d, theme, player, left);

        float right = 176;
        if (config.hudBinds) right = binds(d, theme, right);
        if (config.hudCooldowns) cooldowns(d, theme, player, right);

        timers(d, theme);
        if (config.itemCounter) counter(d, theme);

        d.end();
    }

    private static void countFrame() {
        long now = System.currentTimeMillis();
        frames++;
        if (now - frameWindow >= 1000) {
            fps = frames;
            frames = 0;
            frameWindow = now;
        }
    }

    private static void watermark(Draw d, Theme theme, Minecraft client, Player player) {
        String name = player.getScoreboardName();
        PlayerInfo info = client.getConnection() == null ? null : client.getConnection().getPlayerInfo(player.getUUID());
        String ping = Integer.toString(info == null ? 0 : info.getLatency());
        String frameRate = Integer.toString(fps);
        int online = 0;
        for (String friend : VasyulkaClient.config.friends) {
            if (client.getConnection() != null && client.getConnection().getPlayerInfo(friend) != null) online++;
        }

        float gap = 16;
        float total = 18 + 18 + gap + d.textWidth("VASYULKA", 13, true) + gap
                + 24 + d.textWidth(name, 13, false) + gap
                + d.textWidth(ping, 13, true) + d.textWidth(" ms", 13, false) + gap
                + d.textWidth(frameRate, 13, true) + d.textWidth(" FPS", 13, false) + 18;
        if (online > 0) total += gap + 14 + d.textWidth(Integer.toString(online), 13, true);

        float x = (d.width - total) / 2f;
        float cy = 36;
        d.panel(x, 16, total, 40, Math.min(20, theme.radius() + 8));
        x += 18;
        d.logo(x, cy - 7, theme.accent());
        x += 18 + gap;
        d.text("VASYULKA", x, cy, 13, WHITE, true);
        x += d.textWidth("VASYULKA", 13, true) + gap;
        if (player instanceof AbstractClientPlayer self) {
            d.face(self.getSkin().body().texturePath(), x, cy - 9, 18);
        }
        x += 24;
        d.text(name, x, cy, 13, WHITE, false);
        x += d.textWidth(name, 13, false) + gap;
        d.text(ping, x, cy, 13, WHITE, true);
        x += d.textWidth(ping, 13, true);
        d.text(" ms", x, cy, 13, theme.muted(), false);
        x += d.textWidth(" ms", 13, false) + gap;
        d.text(frameRate, x, cy, 13, WHITE, true);
        x += d.textWidth(frameRate, 13, true);
        d.text(" FPS", x, cy, 13, theme.muted(), false);
        if (online > 0) {
            x += d.textWidth(" FPS", 13, false) + gap;
            d.round(x, cy - 4, 8, 8, 4, 0xFF7CF29C);
            d.text(Integer.toString(online), x + 14, cy, 13, WHITE, true);
        }
    }

    private static void target(Draw d, Theme theme, Minecraft client) {
        long now = System.currentTimeMillis();
        if (client.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living
                && (living instanceof Player || living instanceof Mob) && !living.isInvisible()) {
            target = living;
            targetSeen = now;
        }
        if (target == null || now - targetSeen > 2000 || !target.isAlive() || target.isInvisible()
                || target.level() != client.level) {
            target = null;
            return;
        }

        float w = 260;
        float x = (d.width - w) / 2f;
        d.panel(x, 70, w, 66, theme.radius());
        String name = target.getScoreboardName();
        if (!(target instanceof Player)) name = target.getName().getString();
        boolean friend = VasyulkaClient.config.isFriend(name);

        if (target instanceof AbstractClientPlayer other) {
            d.face(other.getSkin().body().texturePath(), x + 12, 80, 26);
        } else {
            d.round(x + 12, 80, 26, 26, 6, theme.inset());
            d.textCentered(name.substring(0, Math.min(1, name.length())), x + 25, 93, 13, theme.accent(), true);
        }
        d.text(d.fit(name, friend ? 140 : 200, 13, true), x + 46, 93, 13, WHITE, true);
        if (friend) d.textRight("друг", x + w - 12, 93, 11, theme.accent(), true);

        float health = target.getHealth() + target.getAbsorptionAmount();
        float part = Math.max(0f, Math.min(1f, health / Math.max(1f, target.getMaxHealth())));
        String hp = String.format(Locale.US, "%.1f HP", health);
        float barWidth = w - 24 - 58;
        d.round(x + 12, 117, barWidth, 7, 4, theme.inset());
        if (part > 0) d.round(x + 12, 117, Math.max(7, barWidth * part), 7, 4, theme.accent2(), theme.accent());
        d.textRight(hp, x + w - 12, 120.5f, 11, theme.accent(), true);

        List<ItemStack> items = new ArrayList<>();
        if (!target.getMainHandItem().isEmpty()) items.add(target.getMainHandItem());
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = target.getItemBySlot(slot);
            if (!stack.isEmpty()) items.add(stack);
        }
        if (items.isEmpty()) return;
        float rowWidth = items.size() * 26 + 6;
        float rowX = (d.width - rowWidth) / 2f;
        d.panel(rowX, 140, rowWidth, 32, Math.min(9, theme.radius()));
        for (int i = 0; i < items.size(); i++) d.item(items.get(i), rowX + 5 + i * 26, 145, 22);
    }

    private static void header(Draw d, Theme theme, String title, float x, float y) {
        d.round(x + 14, y + 14, 9, 9, 3, theme.accent());
        d.text(title, x + 30, y + 19, 13, WHITE, true);
    }

    private static float effects(Draw d, Theme theme, Player player, float y) {
        List<MobEffectInstance> effects = new ArrayList<>(player.getActiveEffects());
        if (effects.isEmpty()) return y;
        int shown = Math.min(6, effects.size());
        float h = 40 + shown * 24;
        d.panel(24, y, 232, h, theme.radius());
        header(d, theme, "Эффекты", 24, y);
        for (int i = 0; i < shown; i++) {
            MobEffectInstance effect = effects.get(i);
            float cy = y + 44 + i * 24;
            int amplifier = effect.getAmplifier();
            String name = effect.getEffect().value().getDisplayName().getString()
                    + (amplifier >= 0 && amplifier < ROMAN.length ? ROMAN[amplifier] : " " + (amplifier + 1));
            String time = effect.isInfiniteDuration() ? "∞" : duration(effect.getDuration() / 20);
            boolean good = effect.getEffect().value().isBeneficial();
            d.round(38, cy - 7, 2.5f, 14, 1, 0xFF000000 | effect.getEffect().value().getColor());
            d.text(d.fit(name, 150, 13, false), 48, cy, 13, good ? WHITE : 0xFFFFB0B0, false);
            d.textRight(time, 242, cy, 13, WHITE, true);
        }
        return y + h + 22;
    }

    private static void armor(Draw d, Theme theme, Player player, float y) {
        List<ItemStack> pieces = new ArrayList<>();
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty()) pieces.add(stack);
        }
        if (pieces.isEmpty()) return;
        float h = 40 + pieces.size() * 30;
        d.panel(24, y, 232, h, theme.radius());
        header(d, theme, "Броня", 24, y);
        for (int i = 0; i < pieces.size(); i++) {
            ItemStack stack = pieces.get(i);
            float cy = y + 48 + i * 30;
            d.item(stack, 36, cy - 11, 22);
            int percent = stack.isDamageableItem()
                    ? 100 * (stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage() : 100;
            int color = percent > 50 ? 0xFF7CF29C : percent > 20 ? 0xFFFFD166 : 0xFFFF6B6B;
            d.round(66, cy - 2.5f, 130, 5, 2.5f, theme.inset());
            if (percent > 0) d.round(66, cy - 2.5f, Math.max(5, 130 * percent / 100f), 5, 2.5f, color);
            d.textRight(percent + "%", 242, cy, 13, percent > 50 ? WHITE : color, true);
        }
    }

    private static float binds(Draw d, Theme theme, float y) {
        List<String[]> rows = new ArrayList<>();
        bind(rows, "Меню", VasyulkaClient.menuKey);
        if (VasyulkaClient.config.freelook) bind(rows, "Freelook", VasyulkaClient.freelookKey);
        bind(rows, "Друг по прицелу", VasyulkaClient.friendKey);
        for (Modules.Module module : Modules.ALL) bind(rows, module.name(), module.key());
        if (rows.isEmpty()) return y;

        int shown = Math.min(7, rows.size());
        float x = d.width - 24 - 232;
        float h = 40 + shown * 24;
        d.panel(x, y, 232, h, theme.radius());
        header(d, theme, "Бинды", x, y);
        for (int i = 0; i < shown; i++) {
            float cy = y + 44 + i * 24;
            String key = d.fit(rows.get(i)[1], 80, 11, false);
            float keyWidth = d.textWidth(key, 11, false) + 14;
            d.text(d.fit(rows.get(i)[0], 190 - keyWidth, 13, false), x + 14, cy, 13, WHITE, false);
            d.round(x + 218 - keyWidth, cy - 9, keyWidth, 18, 5, theme.inset());
            d.text(key, x + 225 - keyWidth, cy, 11, theme.muted(), false);
        }
        return y + h + 22;
    }

    private static void bind(List<String[]> rows, String name, KeyMapping key) {
        if (key != null && !key.isUnbound()) {
            rows.add(new String[]{name, key.getTranslatedKeyMessage().getString()});
        }
    }

    private static void cooldowns(Draw d, Theme theme, Player player, float y) {
        Set<Item> seen = new HashSet<>();
        List<ItemStack> items = new ArrayList<>();
        List<String> times = new ArrayList<>();
        long now = System.currentTimeMillis();
        for (int i = 0; i <= 9; i++) {
            ItemStack stack = i < 9 ? player.getInventory().getItem(i) : player.getOffhandItem();
            if (stack.isEmpty() || !seen.add(stack.getItem())) continue;
            float left = player.getCooldowns().getCooldownPercent(stack, 0f);
            if (left <= 0f) {
                COOLDOWN_START.remove(stack.getItem());
                continue;
            }
            items.add(stack);
            times.add(remaining(stack.getItem(), left, now));
        }
        if (items.isEmpty()) return;

        float x = d.width - 24 - 232;
        float h = 40 + items.size() * 28;
        d.panel(x, y, 232, h, theme.radius());
        header(d, theme, "Кулдауны", x, y);
        for (int i = 0; i < items.size(); i++) {
            float cy = y + 46 + i * 28;
            d.round(x + 14, cy - 7, 2.5f, 14, 1, theme.accent());
            d.item(items.get(i), x + 24, cy - 10, 20);
            float room = 156 - d.textWidth(times.get(i), 13, true);
            d.text(d.fit(items.get(i).getHoverName().getString(), room, 13, false), x + 52, cy, 13, WHITE, false);
            d.textRight(times.get(i), x + 218, cy, 13, WHITE, true);
        }
    }

    /** Секунды оцениваются по скорости убывания кулдауна; пока данных мало — показывается процент. */
    private static String remaining(Item item, float left, long now) {
        float[] first = COOLDOWN_START.get(item);
        if (first == null || left > first[0]) {
            COOLDOWN_START.put(item, new float[]{left, now % 10_000_000L});
            return (int) Math.ceil(left * 100) + "%";
        }
        float passed = (now % 10_000_000L - first[1]) / 1000f;
        float done = first[0] - left;
        if (passed < 0.3f || done <= 0.01f) return (int) Math.ceil(left * 100) + "%";
        return duration((int) Math.ceil(left / (done / passed)));
    }

    private static void timers(Draw d, Theme theme) {
        float y = 540;
        long now = System.currentTimeMillis();
        for (var entry : Helpers.TIMERS.entrySet()) {
            Helpers.Timer timer = entry.getValue();
            long left = timer.end() - now;
            if (left <= 0) continue;
            String time = duration((int) Math.ceil(left / 1000.0));
            float w = d.textWidth(entry.getKey(), 13, true) + d.textWidth(time, 13, true) + 58;
            float x = (d.width - w) / 2f;
            d.panel(x, y, w, 34, Math.min(10, theme.radius()));
            d.round(x + 14, y + 13, 8, 8, 4, 0xFFFF8A8A);
            d.text(entry.getKey(), x + 30, y + 17, 13, WHITE, true);
            d.textRight(time, x + w - 14, y + 17, 13, 0xFFFF9C9C, true);
            float part = left / (float) Math.max(1, timer.end() - timer.start());
            d.round(x + 12, y + 29, (w - 24) * part, 2, 1, theme.accent());
            y -= 42;
        }
    }

    private static void counter(Draw d, Theme theme) {
        if (Helpers.traps == 0 && Helpers.plasts == 0) return;
        String text = "Трапки ×" + Helpers.traps + "   Пласты ×" + Helpers.plasts;
        float w = d.textWidth(text, 12, true) + 28;
        float x = d.width / 2f + 260;
        if (x + w > d.width - 8) x = d.width - 8 - w;
        d.panel(x, 672, w, 32, Math.min(10, theme.radius()));
        d.text(text, x + 14, 688, 12, WHITE, true);
    }

    static String duration(int seconds) {
        return seconds >= 60 ? (seconds / 60) + "м" + (seconds % 60) + "с" : seconds + "с";
    }
}
