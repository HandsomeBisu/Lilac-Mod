package dev.lilac.fabric.mixin;

import dev.lilac.fabric.Brightness;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightmapTextureManager.class)
abstract class BrightnessMixin {
    @Redirect(method="update",at=@At(value="INVOKE",target="Lnet/minecraft/client/option/SimpleOption;getValue()Ljava/lang/Object;"))
    private Object lilacGamma(SimpleOption<?> option){
        Object original=option.getValue();
        return option==MinecraftClient.getInstance().options.getGamma()?Brightness.gamma(((Number)original).doubleValue()):original;
    }
}
