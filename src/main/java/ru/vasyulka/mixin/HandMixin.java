package ru.vasyulka.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.vasyulka.VasyulkaClient;

/** Положение и размер рук. require = 0: если метод переименован, игра не упадёт. */
@Mixin(targets = "net.minecraft.client.renderer.ItemInHandRenderer")
public class HandMixin {
    @Inject(method = {"renderArmWithItem", "submitArmWithItem"}, at = @At("HEAD"), require = 0)
    private void vasyulka$begin(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose) {
        pose.pushPose();
        switch (Math.floorMod(VasyulkaClient.config.hands, 4)) {
            case 1 -> pose.translate(0f, -0.15f, 0f);
            case 2 -> {
                pose.translate(0f, -0.05f, -0.1f);
                pose.scale(0.8f, 0.8f, 0.8f);
            }
            case 3 -> pose.translate(0f, 0f, -0.3f);
            default -> {
            }
        }
    }

    @Inject(method = {"renderArmWithItem", "submitArmWithItem"}, at = @At("RETURN"), require = 0)
    private void vasyulka$end(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose) {
        pose.popPose();
    }
}
