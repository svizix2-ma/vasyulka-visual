package ru.vasyulka;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public final class VasyulkaClient implements ClientModInitializer {
    public static Config config = new Config();

    private static KeyMapping menu;
    private static KeyMapping freelook;
    private static KeyMapping friend;
    private static KeyMapping price;
    private static final KeyMapping[] COMMANDS = new KeyMapping[4];
    private static final KeyMapping[] TIMERS = new KeyMapping[2];

    @Override
    public void onInitializeClient() {
        config = Config.load(Config.lastSlot());

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("vasyulka", "main"));
        int none = InputConstants.UNKNOWN.getValue();

        menu = key("menu", InputConstants.KEY_RSHIFT, category);
        freelook = key("freelook", InputConstants.KEY_LALT, category);
        friend = key("friend", none, category);
        price = key("price", none, category);
        for (int i = 0; i < COMMANDS.length; i++) COMMANDS[i] = key("command" + (i + 1), none, category);
        for (int i = 0; i < TIMERS.length; i++) TIMERS[i] = key("timer" + (i + 1), none, category);

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("vasyulka", "hud"),
                (graphics, delta) -> VisualHud.draw(graphics));

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category category) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vasyulka." + name, code, category));
    }

    private void tick(Minecraft client) {
        Freelook.tick(client, freelook.isDown());
        if (client.player == null || client.level == null) return;

        while (menu.consumeClick()) client.gui.setScreen(new MenuScreen());
        while (friend.consumeClick()) {
            if (client.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Player target) {
                config.toggleFriend(target.getScoreboardName());
            }
        }
        while (price.consumeClick()) Helpers.price(client);
        for (int i = 0; i < COMMANDS.length; i++) {
            while (COMMANDS[i].consumeClick()) Helpers.command(client, i);
        }
        for (int i = 0; i < TIMERS.length; i++) {
            while (TIMERS[i].consumeClick()) Helpers.toggleTimer(client, i);
        }

        Ambience.tick(client);
        if (config.aurora) Aurora.tick(client);
    }
}
