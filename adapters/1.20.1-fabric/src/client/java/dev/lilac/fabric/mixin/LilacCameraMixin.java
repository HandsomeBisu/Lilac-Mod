package dev.lilac.fabric.mixin;

import dev.lilac.fabric.LilacWorldFeatures;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Camera.class)
abstract class LilacCameraMixin {
    @ModifyArgs(method="update",at=@At(value="INVOKE",target="Lnet/minecraft/client/render/Camera;setRotation(FF)V",ordinal=0))
    private void lilacFreeCamera(Args args){if(LilacWorldFeatures.free()){args.set(0,LilacWorldFeatures.yaw());args.set(1,LilacWorldFeatures.pitch());}}
}
