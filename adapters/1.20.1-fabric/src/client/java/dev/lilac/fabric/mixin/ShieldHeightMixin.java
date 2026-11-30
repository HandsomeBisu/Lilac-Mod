package dev.lilac.fabric.mixin;

import dev.lilac.fabric.ShieldViewModel;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(HeldItemRenderer.class)
public abstract class ShieldHeightMixin {
    @ModifyVariable(method="renderFirstPersonItem",at=@At("HEAD"),argsOnly=true)
    private MatrixStack lilacShieldHeight(MatrixStack matrices,AbstractClientPlayerEntity player,float tickDelta,float pitch,Hand hand,float swing,ItemStack stack,float equip,MatrixStack original,VertexConsumerProvider consumers,int light){
        // Apply vertical movement before the block/use pose rotates the shield's local axes.
        return ShieldViewModel.transform(matrices,player,stack,hand);
    }
}
