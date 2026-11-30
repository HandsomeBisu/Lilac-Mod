package dev.lilac.fabric.mixin;
import dev.lilac.fabric.PotionPresentation;
import net.minecraft.client.gui.screen.ingame.AbstractInventoryScreen;
import net.minecraft.client.gui.DrawContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(AbstractInventoryScreen.class)
public abstract class PotionInventoryMixin {
    @Inject(method="drawStatusEffects",at=@At("HEAD"),cancellable=true)
    private void lilacEffects(DrawContext draw,int mx,int my,CallbackInfo ci){if(PotionPresentation.hideInventory())ci.cancel();}
}
