package dev.lilac.fabric.mixin;

import dev.lilac.fabric.LilacOverlays;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
abstract class HitboxMixin {
    @Inject(method="renderHitbox",at=@At("HEAD"),cancellable=true)
    private static void lilacOwnHitboxes(CallbackInfo ci){if(LilacOverlays.hitboxActive())ci.cancel();}
}
