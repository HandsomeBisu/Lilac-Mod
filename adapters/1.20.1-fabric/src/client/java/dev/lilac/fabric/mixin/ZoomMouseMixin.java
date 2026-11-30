package dev.lilac.fabric.mixin;

import dev.lilac.fabric.Zoom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.SimpleOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
abstract class ZoomMouseMixin {
    @Redirect(method="updateMouse",at=@At(value="INVOKE",target="Lnet/minecraft/client/option/SimpleOption;getValue()Ljava/lang/Object;"))
    private Object lilacSensitivity(SimpleOption<?> option){
        Object value=option.getValue();
        return option==MinecraftClient.getInstance().options.getMouseSensitivity()?Zoom.sensitivity((Double)value):value;
    }
    @Redirect(method="updateMouse",at=@At(value="FIELD",target="Lnet/minecraft/client/option/GameOptions;smoothCameraEnabled:Z"))
    private boolean lilacSmoothMovement(GameOptions options){return Zoom.smoothMovement(options.smoothCameraEnabled);}
    @Inject(method="onMouseScroll",at=@At("HEAD"),cancellable=true)
    private void lilacZoomWheel(long window,double horizontal,double vertical,CallbackInfo ci){
        if(window==MinecraftClient.getInstance().getWindow().getHandle() && Zoom.scroll(vertical))ci.cancel();
    }
}
