package dev.lilac.fabric;

import dev.lilac.core.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import net.minecraft.client.util.math.MatrixStack;

import net.minecraft.util.Hand;

public final class ShieldViewModel {
    private static ClientConfig config;
    private static Object world;
    private static final double[] displayed=new double[2];
    private static final long[] frame=new long[2];
    static void register(ClientConfig settings){config=settings;}
    public static MatrixStack transform(MatrixStack original,LivingEntity entity,ItemStack stack,Hand hand){
        var client=MinecraftClient.getInstance();
        if(config==null || entity!=client.player || client.player==null || !stack.isOf(Items.SHIELD) || !client.options.getPerspective().isFirstPerson())return original;
        if(world!=client.world){world=client.world;displayed[0]=displayed[1]=0;frame[0]=frame[1]=0;}
        HudSettings settings=config.hud(HudModule.SHIELD_STATUS);int channel=hand==Hand.MAIN_HAND?0:1;
        if(!settings.enabled){displayed[channel]=0;frame[channel]=0;return original;}
        boolean using=client.player.isUsingItem() && client.player.getActiveItem().isOf(Items.SHIELD) && client.player.getActiveHand()==hand;
        double target=ShieldHeight.offset(settings,using);long now=net.minecraft.util.Util.getMeasuringTimeMs();
        double blend=frame[channel]==0?1:1-Math.exp(-Math.max(0,now-frame[channel])/40.0);
        displayed[channel]+=(target-displayed[channel])*blend;frame[channel]=now;
        if(Math.abs(displayed[channel])<0.00001)return original;
        // Copy the pose so no item or third-party renderer can inherit a changed caller stack.
        MatrixStack translated=new MatrixStack();translated.peek().getPositionMatrix().set(original.peek().getPositionMatrix());translated.peek().getNormalMatrix().set(original.peek().getNormalMatrix());
        translated.translate(0,displayed[channel],0);return translated;
    }
}

