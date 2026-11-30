package dev.lilac.fabric;

import dev.lilac.core.ClientConfig;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;

public final class Brightness {
    private static ClientConfig config;private static KeyBinding night;private static StatusEffectInstance owned;private static net.minecraft.client.network.ClientPlayerEntity owner;
    static void register(ClientConfig settings){
        config=settings;night=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.lilac.night_vision",InputUtil.Type.KEYSYM,settings.brightness().nightKey,"Lilac Client"));
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(!config.brightness().enabled || owner!=null && owner!=client.player)removeOwned();
            while(night.wasPressed())if(config.brightness().enabled && client.player!=null && client.currentScreen==null && client.isWindowFocused()){
                if(owned!=null)removeOwned();
                else if(!client.player.hasStatusEffect(StatusEffects.NIGHT_VISION)){
                    owned=new StatusEffectInstance(StatusEffects.NIGHT_VISION,999999);owner=client.player;owner.addStatusEffect(owned);
                }
            }
        });
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(client->removeOwned());
    }
    private static void removeOwned(){if(owner!=null && owner.getStatusEffect(StatusEffects.NIGHT_VISION)==owned)owner.removeStatusEffect(StatusEffects.NIGHT_VISION);owned=null;owner=null;}
    static KeyBinding binding(){return night;}
    public static float apply(float original){return config==null?original:config.brightness().apply(original);}
    public static double gamma(double original){return config==null?original:config.brightness().gamma(original);}
}
