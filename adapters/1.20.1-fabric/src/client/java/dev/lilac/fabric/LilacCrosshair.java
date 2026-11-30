package dev.lilac.fabric;

import dev.lilac.core.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.entity.*;
import net.minecraft.entity.mob.*;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.RotationAxis;

/** reference rqc/wzy presets and visibility. The vanilla attack indicator is left to Minecraft. */
public final class LilacCrosshair {
    private static ClientConfig config;
    static void register(ClientConfig c){config=c;}
    public static boolean replacesVanilla(){
        if(config==null || !config.hud(HudModule.CROSSHAIR).enabled)return false;
        var c=MinecraftClient.getInstance();
        if(c.options.debugEnabled)return false;
        Object customHud=FabricLoader.getInstance().getObjectShare().get("customhud:crosshair");
        return !(customHud instanceof String mode && !mode.equals("normal"));
    }
    public static void render(DrawContext draw){
        var c=MinecraftClient.getInstance();if(!replacesVanilla() || c.player==null || c.world==null || c.options.hudHidden)return;
        HudSettings s=config.hud(HudModule.CROSSHAIR);
        boolean editing=c.currentScreen instanceof HudStylePreviewScreen p && p.previewModule()==HudModule.CROSSHAIR;
        if(c.currentScreen!=null && !(c.currentScreen instanceof ChatScreen) && !editing)return;
        var hit=c.crosshairTarget;boolean missing=hit==null||hit.getType()==HitResult.Type.MISS;
        boolean menuTarget=hit instanceof EntityHitResult entity&&entity.getEntity() instanceof net.minecraft.screen.NamedScreenHandlerFactory || hit instanceof BlockHitResult block && c.world.getBlockState(block.getBlockPos()).createScreenHandlerFactory(c.world,block.getBlockPos())!=null;
        ItemStack held=c.player.getMainHandStack();boolean tool=!held.isEmpty()&&(held.getUseAction()!=net.minecraft.util.UseAction.NONE||held.getItem().isUsedOnRelease(held)||held.getMaxDamage()>0);
        if(!CrosshairGeometry.visible(s.option(HudOption.CROSS_RESTRICTED),c.player.isSpectator(),menuTarget,s.option(HudOption.CROSS_HIDE_THIRD),!c.options.getPerspective().isFirstPerson(),s.option(HudOption.CROSS_NO_TARGET),missing,s.option(HudOption.CROSS_KEEP_TOOL),tool))return;
        boolean target=c.targetedEntity!=null;
        boolean ranged=held.getItem() instanceof BowItem||held.getItem() instanceof CrossbowItem;
        boolean unsuitable=hit instanceof BlockHitResult block && held.getMiningSpeedMultiplier(c.world.getBlockState(block.getBlockPos()))<=1;
        boolean crit=c.player.fallDistance>0&&!c.player.isOnGround()&&!c.player.isClimbing()&&!c.player.isTouchingWater()&&!c.player.hasStatusEffect(StatusEffects.BLINDNESS)&&!c.player.hasVehicle();
        boolean dot=CrosshairGeometry.dot(s.option(HudOption.CROSS_DOT),c.player.isUsingItem(),ranged,tool,missing,unsuitable,crit,target,s.option(HudOption.CROSS_TOOL_DOT),s.option(HudOption.CROSS_CRIT_DOT));
        double gap=s.value(ModuleValue.CROSS_GAP);
        if(!s.option(HudOption.CROSS_BOW_STATIC) && held.isOf(Items.BOW) && c.player.isUsingItem())gap+=(1-Math.min(1,c.player.getItemUseTime()/20.0))*(gap+5)*2;
        int color=argb(s,ModuleValue.CROSS_COLOR,ModuleValue.CROSS_ALPHA);
        if(s.option(HudOption.CROSS_TEAM_COLOR)){
            Entity entity=c.targetedEntity;
            if(entity instanceof HostileEntity || entity instanceof MobEntity mob && mob.getTarget() instanceof PlayerEntity)color=argb(s,ModuleValue.CROSS_ENEMY,ModuleValue.CROSS_ENEMY_ALPHA);
            else if(entity instanceof TameableEntity pet && c.player.getUuid().equals(pet.getOwnerUuid()))color=argb(s,ModuleValue.CROSS_ALLY,ModuleValue.CROSS_ALLY_ALPHA);
            else if(entity instanceof PlayerEntity other && c.player.getScoreboardTeam()!=null && other.getScoreboardTeam()!=null)color=c.player.isTeammate(other)?argb(s,ModuleValue.CROSS_ALLY,ModuleValue.CROSS_ALLY_ALPHA):argb(s,ModuleValue.CROSS_ENEMY,ModuleValue.CROSS_ENEMY_ALPHA);
        }
        float scale=s.option(HudOption.CROSS_FIXED_SCALE)?(float)(2/c.getWindow().getScaleFactor()):1;
        drawAt(draw,s,c.getWindow().getScaledWidth()/2f,c.getWindow().getScaledHeight()/2f,scale,target,gap,dot,color,s.option(HudOption.CROSS_INVERT));
    }
    static void preview(DrawContext draw,HudSettings s,float x,float y,float scale,boolean target){drawAt(draw,s,x,y,scale,target,s.value(ModuleValue.CROSS_GAP),s.option(HudOption.CROSS_DOT),argb(s,ModuleValue.CROSS_COLOR,ModuleValue.CROSS_ALPHA),s.option(HudOption.CROSS_INVERT));}
    private static void drawAt(DrawContext draw,HudSettings s,float x,float y,float scale,boolean target,double gap,boolean dot,int color,boolean inverse){
        draw.draw();draw.getMatrices().push();draw.getMatrices().translate(x,y,5);draw.getMatrices().scale(scale,scale,1);
        try{
            boolean alternate=target&&s.option(HudOption.CROSS_TARGET_SHAPE);
            int type=s.value(alternate?ModuleValue.CROSS_TARGET_TYPE:ModuleValue.CROSS_TYPE),size=s.value(ModuleValue.CROSS_SIZE),thickness=s.value(ModuleValue.CROSS_THICK);
            if(type==6)draw.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45));
            if(type==4)sprite(draw,size*3f,color,inverse);
            else if(type==2){
                double radius=CrosshairGeometry.ringRadius(size,gap,thickness),inner=Math.max(0,radius-thickness);
                if(s.option(HudOption.CROSS_OUTLINE)){double border=s.value(ModuleValue.CROSS_BORDER);ring(draw,radius+border,Math.max(0,inner-border),argb(s,ModuleValue.CROSS_BORDER_COLOR,ModuleValue.CROSS_BORDER_ALPHA),inverse);}
                ring(draw,radius,inner,color,inverse);
            }else{
                var rectangles=CrosshairGeometry.rectangles(type,size,gap,thickness,s.pattern(alternate));
                if(s.option(HudOption.CROSS_OUTLINE)&&type!=5){double b=s.value(ModuleValue.CROSS_BORDER)*(type==3?1:.5);for(var r:rectangles)rect(draw,r.x-b,r.y-b,r.width+2*b,r.height+2*b,argb(s,ModuleValue.CROSS_BORDER_COLOR,ModuleValue.CROSS_BORDER_ALPHA),inverse);}
                for(var r:rectangles)rect(draw,r.x,r.y,r.width,r.height,color,inverse);
            }
            if(type==6)draw.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-45));
            if(dot){double w=thickness,b=s.value(ModuleValue.CROSS_BORDER);if(s.option(HudOption.CROSS_OUTLINE))rect(draw,-w/2-b,-w/2-b,w+2*b,w+2*b,argb(s,ModuleValue.CROSS_BORDER_COLOR,ModuleValue.CROSS_BORDER_ALPHA),inverse);rect(draw,-w/2,-w/2,w,w,argb(s,ModuleValue.CROSS_DOT_COLOR,ModuleValue.CROSS_DOT_ALPHA),inverse);}
            draw.draw();
        }finally{draw.getMatrices().pop();}
    }
    private static int argb(HudSettings s,ModuleValue color,ModuleValue alpha){return s.value(alpha)<<24|s.value(color);}
    private static void vertex(DrawContext draw,VertexConsumer v,double x,double y,int rgb){v.vertex(draw.getMatrices().peek().getPositionMatrix(),(float)x,(float)y,0).color(rgb>>16&255,rgb>>8&255,rgb&255,rgb>>>24).next();}
    private static void rect(DrawContext draw,double x,double y,double w,double h,int color,boolean inverse){
        if(w<=0||h<=0)return;color=inverseColor(color,inverse);var v=draw.getVertexConsumers().getBuffer(OverlayLayers.guiLayer(inverse,false));vertex(draw,v,x,y,color);vertex(draw,v,x,y+h,color);vertex(draw,v,x+w,y+h,color);vertex(draw,v,x+w,y,color);
    }
    private static void ring(DrawContext draw,double outer,double inner,int color,boolean inverse){
        color=inverseColor(color,inverse);
        var v=draw.getVertexConsumers().getBuffer(OverlayLayers.guiLayer(inverse,false));int steps=Math.max(32,Math.min(128,(int)Math.ceil(outer*5)));
        for(int i=0;i<steps;i++){double a=i*Math.PI*2/steps,b=(i+1)*Math.PI*2/steps;vertex(draw,v,Math.cos(a)*outer,Math.sin(a)*outer,color);vertex(draw,v,Math.cos(a)*inner,Math.sin(a)*inner,color);vertex(draw,v,Math.cos(b)*inner,Math.sin(b)*inner,color);vertex(draw,v,Math.cos(b)*outer,Math.sin(b)*outer,color);}
    }
    private static void sprite(DrawContext draw,float size,int color,boolean inverse){
        color=inverseColor(color,inverse);
        var v=draw.getVertexConsumers().getBuffer(OverlayLayers.guiLayer(inverse,true));float a=-size/2,b=size/2,u=15/256f;var matrix=draw.getMatrices().peek().getPositionMatrix();
        v.vertex(matrix,a,a,0).color(color>>16&255,color>>8&255,color&255,color>>>24).texture(0,0).next();v.vertex(matrix,a,b,0).color(color>>16&255,color>>8&255,color&255,color>>>24).texture(0,u).next();
        v.vertex(matrix,b,b,0).color(color>>16&255,color>>8&255,color&255,color>>>24).texture(u,u).next();v.vertex(matrix,b,a,0).color(color>>16&255,color>>8&255,color&255,color>>>24).texture(u,0).next();
    }
    private static int inverseColor(int color,boolean inverse){return inverse?CrosshairGeometry.invertedBlendColor(color):color;}
}

