package dev.lilac.fabric.mixin;

import dev.lilac.fabric.LilacWorldFeatures;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(WorldRenderer.class)
abstract class LilacWeatherMixin {
    @ModifyArgs(method="renderWeather",at=@At(value="INVOKE",target="Lnet/minecraft/client/render/VertexConsumer;color(FFFF)Lnet/minecraft/client/render/VertexConsumer;"))
    private void lilacPrecipitationColor(Args args){int rgb=LilacWorldFeatures.precipitationColor();args.set(0,args.<Float>get(0)*(rgb>>16&255)/255f);args.set(1,args.<Float>get(1)*(rgb>>8&255)/255f);args.set(2,args.<Float>get(2)*(rgb&255)/255f);}
}
