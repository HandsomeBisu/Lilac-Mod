package dev.lilac.fabric;

import dev.lilac.core.*;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;

public final class LilacFog {
    private static ClientConfig config;
    static void register(ClientConfig c){config=c;}
    public static void apply(Camera camera,float viewDistance){
        if(config==null)return;HudSettings s=config.hud(HudModule.CUSTOM_FOG);if(!s.enabled)return;
        int fluid=switch(camera.getSubmersionType()){case WATER->1;case LAVA->2;case POWDER_SNOW->3;default->0;};
        boolean impaired=camera.getFocusedEntity() instanceof LivingEntity living && (living.hasStatusEffect(StatusEffects.BLINDNESS)||living.hasStatusEffect(StatusEffects.DARKNESS));
        if(!(camera.getFocusedEntity() instanceof LivingEntity))s=s.option(HudOption.FOG_NONE,false);
        FogRules.Range range=FogRules.range(s,RenderSystem.getShaderFogStart(),RenderSystem.getShaderFogEnd(),viewDistance,fluid,impaired);
        RenderSystem.setShaderFogStart(range.start);RenderSystem.setShaderFogEnd(range.end);
    }
    public static int overrideColor(){if(config==null)return -1;HudSettings s=config.hud(HudModule.CUSTOM_FOG);return s.enabled&&s.option(HudOption.FOG_COLOR_OVERRIDE)?s.value(ModuleValue.FOG_COLOR):-1;}
}
