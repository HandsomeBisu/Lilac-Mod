package dev.lilac.fabric.mixin;

import dev.lilac.fabric.MouseStrokes;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
abstract class MouseStrokeMixin {
    @Shadow private double x;
    @Shadow private double y;
    @Inject(method="onCursorPos",at=@At(value="FIELD",target="Lnet/minecraft/client/Mouse;cursorDeltaX:D",opcode=Opcodes.GETFIELD,ordinal=0))
    private void lilacRawMovement(long window,double x,double y,CallbackInfo ci){if(window==MinecraftClient.getInstance().getWindow().getHandle())MouseStrokes.input(x-this.x,y-this.y);}
}
