package dev.lilac.fabric.mixin;
import dev.lilac.fabric.TooltipFeatures;
import java.util.List;
import net.minecraft.text.OrderedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(net.minecraft.client.gui.DrawContext.class)
abstract class TooltipViewportMixin {
 @ModifyVariable(method="drawTooltip(Lnet/minecraft/client/font/TextRenderer;Ljava/util/List;Lnet/minecraft/client/gui/tooltip/TooltipPositioner;II)V",at=@At("HEAD"),argsOnly=true)
 private List<OrderedText> lilacTooltipLines(List<OrderedText> lines){return TooltipFeatures.viewport(lines);}
}
