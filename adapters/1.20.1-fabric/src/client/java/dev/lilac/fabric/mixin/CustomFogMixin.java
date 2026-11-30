package dev.lilac.fabric.mixin;

import dev.lilac.fabric.LilacFog;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BackgroundRenderer.class)
abstract class CustomFogMixin {
    @Shadow private static float red;
    @Shadow private static float green;
    @Shadow private static float blue;
    @Inject(method="applyFog",at=@At("TAIL"))
    private static void lilacFog(Camera camera,BackgroundRenderer.FogType type,float viewDistance,boolean thickFog,float delta,CallbackInfo ci){LilacFog.apply(camera,viewDistance);}
    @Inject(method="render",at=@At("TAIL"))
    private static void lilacFogColor(Camera camera,float delta,ClientWorld world,int chunks,float skyDarkness,CallbackInfo ci){
        int color=LilacFog.overrideColor();if(color<0)return;red=(color>>16&255)/255f;green=(color>>8&255)/255f;blue=(color&255)/255f;RenderSystem.clearColor(red,green,blue,0);
    }
}
