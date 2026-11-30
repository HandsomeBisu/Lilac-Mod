package dev.lilac.fabric.mixin;

import dev.lilac.fabric.LilacWorldFeatures;
import net.minecraft.client.Mouse;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Mouse.class)
abstract class LilacLookMixin {
    @Redirect(method="updateMouse",at=@At(value="INVOKE",target="Lnet/minecraft/client/network/ClientPlayerEntity;changeLookDirection(DD)V"))
    private void lilacLook(ClientPlayerEntity player,double x,double y){if(!LilacWorldFeatures.turn(x,y))player.changeLookDirection(x,y);}
}
