package dev.lilac.fabric.mixin;
import dev.lilac.fabric.TooltipFeatures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(net.minecraft.client.gui.hud.InGameHud.class)
abstract class ScoreboardMixin {
 @Inject(method="renderScoreboardSidebar",at=@At("HEAD"),cancellable=true)
 private void lilacSidebar(net.minecraft.client.gui.DrawContext draw,net.minecraft.scoreboard.ScoreboardObjective objective,CallbackInfo ci){if(TooltipFeatures.scoreboardEnabled())ci.cancel();}
}
