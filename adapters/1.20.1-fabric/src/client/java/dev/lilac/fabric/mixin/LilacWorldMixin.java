package dev.lilac.fabric.mixin;

import dev.lilac.fabric.LilacWorldFeatures;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(World.class)
abstract class LilacWorldMixin {
    @Inject(method="getTimeOfDay",at=@At("RETURN"),cancellable=true)
    private void lilacLocalTime(CallbackInfoReturnable<Long> ci){if(((World)(Object)this).isClient)ci.setReturnValue(LilacWorldFeatures.time(ci.getReturnValue()));}
    @Inject(method="getRainGradient",at=@At("RETURN"),cancellable=true)
    private void lilacLocalRain(float delta,CallbackInfoReturnable<Float> ci){if(((World)(Object)this).isClient)ci.setReturnValue(LilacWorldFeatures.rain(ci.getReturnValue(),false));}
    @Inject(method="getThunderGradient",at=@At("RETURN"),cancellable=true)
    private void lilacLocalThunder(float delta,CallbackInfoReturnable<Float> ci){if(((World)(Object)this).isClient)ci.setReturnValue(LilacWorldFeatures.rain(ci.getReturnValue(),true));}
}
