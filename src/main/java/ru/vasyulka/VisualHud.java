package ru.vasyulka;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Set;

public final class VisualHud {
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private VisualHud() {
    }

    static void draw(GuiGraphicsExtractor graphics) {
        Minecraft client = Minecraft.getInstance();
        Player player = client.player;
        if (player == null) return;
        Config config = VasyulkaClient.config;

        int y = 6;
        if (config.hudEffects) {
            for (MobEffectInstance effect : player.getActiveEffects()) {
                String name = effect.getEffect().value().getDisplayName().getString();
                String time = effect.isInfiniteDuration() ? "∞" : clock(effect.getDuration() / 20);
                int color = effect.getEffect().value().isBeneficial() ? 0xFF7CFC9A : 0xFFFF6B6B;
                y = line(graphics, name + " " + (effect.getAmplifier() + 1) + "  " + time, y, color);
            }
        }

        long now = System.currentTimeMillis();
        Helpers.TIMERS.values().removeIf(end -> end <= now);
        for (var timer : Helpers.TIMERS.entrySet()) {
            y = line(graphics, timer.getKey() + "  " + clock((int) ((timer.getValue() - now) / 1000)), y, 0xFFFFD166);
        }

        for (String friend : config.friends) {
            if (client.getConnection() != null && client.getConnection().getPlayerInfo(friend) != null) {
                y = line(graphics, "★ " + friend, y, 0xFF66D9FF);
            }
        }

        if (config.hudArmor) {
            int armorY = graphics.guiHeight() - 92;
            for (EquipmentSlot slot : ARMOR) {
                ItemStack stack = player.getItemBySlot(slot);
                if (stack.isEmpty()) continue;
                graphics.item(stack, 6, armorY);
                if (stack.isDamageableItem()) {
                    int percent = 100 * (stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage();
                    int color = percent > 50 ? 0xFF7CFC9A : percent > 20 ? 0xFFFFD166 : 0xFFFF6B6B;
                    graphics.text(client.font, percent + "%", 26, armorY + 4, color, true);
                }
                armorY += 18;
            }
        }

        if (config.hudCooldowns) cooldowns(graphics, client, player);
    }

    private static void cooldowns(GuiGraphicsExtractor graphics, Minecraft client, Player player) {
        Set<Item> seen = new HashSet<>();
        int x = graphics.guiWidth() - 60;
        int y = graphics.guiHeight() / 2;
        for (int i = 0; i <= 9; i++) {
            ItemStack stack = i < 9 ? player.getInventory().getItem(i) : player.getOffhandItem();
            if (stack.isEmpty() || !seen.add(stack.getItem())) continue;
            float left = player.getCooldowns().getCooldownPercent(stack, 0f);
            if (left <= 0f) continue;
            graphics.item(stack, x, y);
            graphics.text(client.font, (int) Math.ceil(left * 100) + "%", x + 20, y + 4, 0xFFFFFFFF, true);
            y += 18;
        }
    }

    private static int line(GuiGraphicsExtractor graphics, String text, int y, int color) {
        Minecraft client = Minecraft.getInstance();
        graphics.fill(4, y - 2, 8 + client.font.width(text), y + 9, 0x80101018);
        graphics.text(client.font, text, 6, y, color, true);
        return y + 12;
    }

    private static String clock(int seconds) {
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}
