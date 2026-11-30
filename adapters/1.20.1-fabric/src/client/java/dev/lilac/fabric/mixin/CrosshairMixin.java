package dev.lilac.fabric.mixin;

import dev.lilac.fabric.LilacCrosshair;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
abstract class CrosshairMixin {
    @Inject(method="renderCrosshair",at=@At("HEAD"))
    private void lilacCrosshair(DrawContext draw,CallbackInfo ci){LilacCrosshair.render(draw);}
    @Redirect(method="renderCrosshair",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/DrawContext;drawTexture(Lnet/minecraft/util/Identifier;IIIIII)V"))
    private void lilacVanillaCrosshair(DrawContext draw,Identifier texture,int x,int y,int u,int v,int w,int h){
        if(LilacCrosshair.replacesVanilla() && u==0&&v==0&&w==15&&h==15)return;
        draw.drawTexture(texture,x,y,u,v,w,h);
    }
}
