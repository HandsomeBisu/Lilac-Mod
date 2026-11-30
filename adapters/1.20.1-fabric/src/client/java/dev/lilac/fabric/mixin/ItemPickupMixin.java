package dev.lilac.fabric.mixin;

import dev.lilac.fabric.InventoryEnhancements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.ItemEntity;
import net.minecraft.network.packet.s2c.play.ItemPickupAnimationS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ItemPickupMixin {
    @Inject(method="onItemPickupAnimation",at=@At("HEAD"))
    private void lilacPickup(ItemPickupAnimationS2CPacket packet,CallbackInfo ci){
        var client=MinecraftClient.getInstance();
        if(!client.isOnThread() || client.player==null || client.world==null || packet.getCollectorEntityId()!=client.player.getId())return;
        if(client.world.getEntityById(packet.getEntityId()) instanceof ItemEntity item)InventoryEnhancements.pickedUp(item.getStack(),packet.getStackAmount());
    }
}
