package dev.lilac.fabric.mixin;
import dev.lilac.fabric.PotionPresentation;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.DrawContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(InGameHud.class)
public abstract class PotionHudMixin {
    @Inject(method="renderStatusEffectOverlay",at=@At("HEAD"),cancellable=true)
    private void lilacEffects(DrawContext draw,CallbackInfo ci){if(PotionPresentation.hideVanilla())ci.cancel();}
}
