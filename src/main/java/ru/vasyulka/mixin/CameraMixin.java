package ru.vasyulka.mixin;

import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import ru.vasyulka.Freelook;

@Mixin(Camera.class)
public class CameraMixin {
    @ModifyVariable(method = "setRotation", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float vasyulka$yaw(float yaw) {
        return Freelook.isActive() ? yaw + Freelook.yawOffset() : yaw;
    }

    @ModifyVariable(method = "setRotation", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float vasyulka$pitch(float pitch) {
        return Freelook.isActive() ? Mth.clamp(pitch + Freelook.pitchOffset(), -90f, 90f) : pitch;
    }
}
