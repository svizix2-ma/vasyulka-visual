package ru.vasyulka.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.vasyulka.Freelook;

@Mixin(Entity.class)
public class EntityTurnMixin {
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void vasyulka$freelook(double x, double y, CallbackInfo ci) {
        if (Freelook.isActive() && (Object) this == Minecraft.getInstance().player) {
            Freelook.turn(x, y);
            ci.cancel();
        }
    }
}
