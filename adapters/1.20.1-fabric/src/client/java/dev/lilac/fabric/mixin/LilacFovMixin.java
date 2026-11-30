package dev.lilac.fabric.mixin;

import dev.lilac.fabric.LilacCombatFeatures;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayerEntity.class)
abstract class LilacFovMixin {
    @Inject(method="getFovMultiplier",at=@At("RETURN"),cancellable=true)
    private void lilacFov(CallbackInfoReturnable<Float> ci){if((Object)this==net.minecraft.client.MinecraftClient.getInstance().player)ci.setReturnValue(LilacCombatFeatures.fov(ci.getReturnValue()));}
}
