package ru.vasyulka.mixin;

import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.vasyulka.Ambience;

@Mixin(EnvironmentAttributeProbe.class)
public class AttributeProbeMixin {
    @Inject(method = "getValue", at = @At("RETURN"), cancellable = true)
    private void vasyulka$ambience(EnvironmentAttribute<?> attribute, float partialTick,
                                   CallbackInfoReturnable<Object> cir) {
        Object original = cir.getReturnValue();
        Object replaced = Ambience.override(attribute, original);
        if (replaced != original) cir.setReturnValue(replaced);
    }
}
