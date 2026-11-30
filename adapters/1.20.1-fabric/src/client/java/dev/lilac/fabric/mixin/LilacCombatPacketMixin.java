package dev.lilac.fabric.mixin;

import dev.lilac.fabric.LilacCombatFeatures;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket;
import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
abstract class LilacCombatPacketMixin {
    @Inject(method="onEntityDamage",at=@At("TAIL"))
    private void lilacDamage(EntityDamageS2CPacket packet,CallbackInfo ci){LilacCombatFeatures.hurt(packet.entityId());}
    @Inject(method="onWorldTimeUpdate",at=@At("TAIL"))
    private void lilacTps(WorldTimeUpdateS2CPacket packet,CallbackInfo ci){LilacCombatFeatures.timeUpdate();}
}
