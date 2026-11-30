package dev.lilac.fabric.mixin;

import dev.lilac.fabric.Zoom;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(InGameHud.class)
abstract class ZoomOverlayMixin {
    @Redirect(method="render",at=@At(value="INVOKE",target="Lnet/minecraft/client/network/ClientPlayerEntity;isUsingSpyglass()Z"))
    private boolean lilacScopeTexture(ClientPlayerEntity player){return Zoom.scopeOverlay(player.isUsingSpyglass());}
}
