package dev.lilac.fabric.mixin;
import dev.lilac.fabric.TooltipFeatures;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(net.minecraft.client.Mouse.class)
abstract class TooltipScrollMixin {
 @Inject(method="onMouseScroll",at=@At("HEAD"),cancellable=true)
 private void lilacTooltipScroll(long window,double horizontal,double vertical,CallbackInfo ci){if(window==MinecraftClient.getInstance().getWindow().getHandle()&&TooltipFeatures.scroll(vertical))ci.cancel();}
}
