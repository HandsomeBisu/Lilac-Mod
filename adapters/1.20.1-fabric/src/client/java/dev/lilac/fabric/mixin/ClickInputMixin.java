package dev.lilac.fabric.mixin;

import dev.lilac.fabric.InputModules;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
abstract class ClickInputMixin {
    @Inject(method = "onMouseButton", at = @At("HEAD"))
    private void lilacClick(long window, int button, int action, int modifiers, CallbackInfo ci) {
        InputModules.click(window, button, action);
    }
}
