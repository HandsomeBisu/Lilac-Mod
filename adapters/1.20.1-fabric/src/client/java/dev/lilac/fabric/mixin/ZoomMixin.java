package dev.lilac.fabric.mixin;

import dev.lilac.fabric.Zoom;

import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
abstract class ZoomMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void lilacZoom(Camera camera, float delta, boolean changingFov, CallbackInfoReturnable<Double> result) {
        if (changingFov) result.setReturnValue(Zoom.fov(result.getReturnValueD()));
    }
}

