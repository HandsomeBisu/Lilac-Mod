package dev.lilac.fabric;

import dev.lilac.core.*;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.sound.SoundEvents;

public final class PotionPresentation {
    private static ClientConfig config;
    private static Object world;
    private static Set<StatusEffect> previous=Set.of();
    static void register(ClientConfig settings){config=settings;}
    public static boolean hideVanilla(){return config!=null && config.hud(HudModule.POTION_EFFECTS).enabled && config.hud(HudModule.POTION_EFFECTS).option(HudOption.POTION_HIDE_VANILLA);}
    public static boolean hideInventory(){return config!=null && config.hud(HudModule.POTION_EFFECTS).enabled && config.hud(HudModule.POTION_EFFECTS).option(HudOption.POTION_HIDE_INVENTORY);}
    static void tick(MinecraftClient client){
        if(client.player==null || client.world!=world){world=client.world;previous=Set.of();return;}
        Set<StatusEffect> now=new HashSet<>();for(var effect:client.player.getStatusEffects())now.add(effect.getEffectType());
        HudSettings s=config.hud(HudModule.POTION_EFFECTS);
        if(s.enabled && s.option(HudOption.POTION_LOSS_SOUND) && previous.stream().anyMatch(effect->!now.contains(effect)))
            client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(),1,s.value(ModuleValue.POTION_LOSS_VOLUME)/100f));
        previous=now;
    }
}
