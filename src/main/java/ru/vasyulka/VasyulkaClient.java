package ru.vasyulka;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public final class VasyulkaClient implements ClientModInitializer {
    public static Config config = new Config();

    static KeyMapping menuKey;
    static KeyMapping freelookKey;
    static KeyMapping friendKey;

    @Override
    public void onInitializeClient() {
        config = Config.load(Config.lastSlot());

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("vasyulka", "main"));

        menuKey = key("menu", InputConstants.KEY_RSHIFT, category);
        freelookKey = key("freelook", InputConstants.KEY_LALT, category);
        friendKey = key("friend", InputConstants.UNKNOWN.getValue(), category);
        Modules.init(category);

        // Рисуем под чатом, чтобы панели его не закрывали.
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("vasyulka", "hud"),
                (graphics, delta) -> VisualHud.draw(graphics));

        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> Helpers.tooltip(stack, lines));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) Helpers.chat(message.getString());
        });
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category category) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vasyulka." + name, code, category));
    }

    private void tick(Minecraft client) {
        Freelook.tick(client, config.freelook && freelookKey.isDown());
        if (client.player == null || client.level == null) return;

        while (menuKey.consumeClick()) client.gui.setScreen(new MenuScreen());
        while (friendKey.consumeClick()) {
            if (client.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Player target) {
                config.toggleFriend(target.getScoreboardName());
            }
        }
        for (Modules.Module module : Modules.ALL) {
            while (module.key().consumeClick()) Modules.press(module);
        }

        Helpers.tick(client);
        Ambience.tick(client);
        if (client.isPaused()) return;
        if (config.aurora) Aurora.aurora(client);
        if (config.nebula) Aurora.nebula(client);
        JumpCircles.tick(client);
    }
}
