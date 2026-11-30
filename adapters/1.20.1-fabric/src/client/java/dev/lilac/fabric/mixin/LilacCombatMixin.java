package dev.lilac.fabric.mixin;

import dev.lilac.fabric.LilacCombatFeatures;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
abstract class LilacCombatMixin {
    @Inject(method="attackEntity",at=@At("HEAD"))
    private void lilacAttack(PlayerEntity player,Entity target,CallbackInfo ci){LilacCombatFeatures.attack(target);}
}
