package dev.lilac.fabric;

import dev.lilac.core.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.entity.*;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.BowItem;
import net.minecraft.util.Util;
import net.minecraft.util.hit.EntityHitResult;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import java.util.Locale;

public final class LilacCombatFeatures {
    private static ClientConfig config;
    private static final LilacCombatState COMBAT=new LilacCombatState();
    private static final LilacTpsState TPS=new LilacTpsState();
    private static Object world;
    private static Object connection;
    static void register(ClientConfig c){config=c;TPS.reset(Util.getMeasuringTimeMs());WorldRenderEvents.AFTER_ENTITIES.register(context->{
        var client=MinecraftClient.getInstance();HudSettings s=config.hud(HudModule.TNT_TIMER);
        if(!s.enabled || client.world==null || context.matrixStack()==null || client.options.hudHidden)return;
        var matrices=context.matrixStack();var camera=context.camera().getPos();var consumers=client.getBufferBuilders().getEntityVertexConsumers();
        for(Entity entity:client.world.getEntities())if(entity instanceof TntEntity tnt && entity.squaredDistanceTo(camera)<=4096){
            var box=entity.getBoundingBox();if(context.frustum()!=null && !context.frustum().isVisible(box.expand(0,1,0)))continue;
            float delta=context.tickDelta();double x=net.minecraft.util.math.MathHelper.lerp(delta,entity.prevX,entity.getX()),y=net.minecraft.util.math.MathHelper.lerp(delta,entity.prevY,entity.getY()),z=net.minecraft.util.math.MathHelper.lerp(delta,entity.prevZ,entity.getZ());
            String label=String.format(Locale.ROOT,"%."+s.value(ModuleValue.TNT_DECIMALS)+"f",Math.max(0,tnt.getFuse()-delta)/20.0);
            float green=Math.max(0,Math.min(1,tnt.getFuse()/80f));int rgb=s.option(HudOption.TNT_STATIC)?s.value(ModuleValue.TNT_COLOR):(int)((1-green)*255)<<16|(int)(green*255)<<8;
            matrices.push();matrices.translate(x-camera.x,y-camera.y+entity.getHeight()+.5,z-camera.z);matrices.multiply(context.camera().getRotation());matrices.scale(-.025f,-.025f,.025f);
            LilacFonts.renderer().draw(label,-LilacFonts.renderer().getWidth(label)/2f,0,0xFF000000|rgb,s.option(HudOption.TNT_SHADOW),matrices.peek().getPositionMatrix(),consumers,TextRenderer.TextLayerType.NORMAL,0,0xF000F0);matrices.pop();
        }consumers.draw();
    });}
    static void tick(MinecraftClient client){if(world!=client.world){world=client.world;COMBAT.reset();}if(connection!=client.getNetworkHandler()){connection=client.getNetworkHandler();TPS.reset(Util.getMeasuringTimeMs());}}
    public static void timeUpdate(){TPS.update(Util.getMeasuringTimeMs());}
    public static void hurt(int entityId){var c=MinecraftClient.getInstance();if(c.player!=null)COMBAT.hurt(entityId,c.player.getId(),Util.getMeasuringTimeMs());}
    public static void attack(Entity target){
        var c=MinecraftClient.getInstance();if(c.player==null || !(c.crosshairTarget instanceof EntityHitResult hit) || hit.getEntity().getId()!=target.getId())return;
        Entity camera=c.getCameraEntity();if(camera==null)return;
        COMBAT.attack(target.getId(),hit.getPos().distanceTo(camera.getCameraPosVec(1)),!(target instanceof LivingEntity living)||living.timeUntilRegen<=10,Util.getMeasuringTimeMs());
    }
    static boolean handles(HudModule module){return module==HudModule.TPS || module==HudModule.REACH_DISPLAY || module==HudModule.COMBO_DISPLAY;}
    static String text(HudModule module){
        HudSettings s=config.hud(module);long now=Util.getMeasuringTimeMs();
        if(module==HudModule.TPS){String number=String.format(Locale.ROOT,"%.1f",TPS.value(now));return s.option(HudOption.TPS_REVERSED)?number+" TPS":"TPS: "+number;}
        if(module==HudModule.REACH_DISPLAY){double distance=COMBAT.reach(now);if(distance==0)return s.option(HudOption.REACH_NO_HIT)?"No hit":"";return label(String.format(Locale.ROOT,"%."+s.value(ModuleValue.REACH_DIGITS)+"f",distance),"Blocks",s.value(ModuleValue.REACH_LABEL));}
        int combo=COMBAT.combo(now);return combo==0?s.option(HudOption.COMBO_EMPTY)?"No Combo":"":label(Integer.toString(combo),"Combo",s.value(ModuleValue.COMBO_LABEL));
    }
    private static String label(String value,String label,int mode){return mode==0?label+": "+value:mode==1?value+" "+label:value;}
    static int tpsColor(){return java.awt.Color.HSBtoRGB((float)Math.max((125-(20-TPS.value(Util.getMeasuringTimeMs()))*25)/360,0),1,1)&0xFFFFFF;}
    public static float fov(float original){
        var c=MinecraftClient.getInstance();if(config==null || c.player==null)return original;HudSettings s=config.hud(HudModule.FOV_CHANGER);if(!s.enabled)return original;
        var p=c.player;float value=100;if(p.isSprinting())value+=s.value(ModuleValue.FOV_SPRINT);if(p.getAbilities().flying)value+=s.value(ModuleValue.FOV_FLY);if(p.hasStatusEffect(StatusEffects.SPEED))value+=s.value(ModuleValue.FOV_SPEED);if(p.hasStatusEffect(StatusEffects.SLOWNESS))value-=s.value(ModuleValue.FOV_SLOW);
        if(p.isUsingItem() && p.getMainHandStack().getItem() instanceof BowItem && s.value(ModuleValue.FOV_BOW)>0)value-=Math.min(1,Math.pow(p.getItemUseTime()/20f,2))*s.value(ModuleValue.FOV_BOW);
        return value/100f;
    }
}
