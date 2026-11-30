package dev.lilac.fabric;

import dev.lilac.core.*;
import java.util.EnumMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

/** Version adapter for reference camera controls, local world presentation and stopwatch. */
public final class LilacWorldFeatures {
    private static ClientConfig config;
    private static final LilacStopwatch WATCH=new LilacStopwatch();
    private static final EnumMap<ModuleValue,Boolean> PRESSED=new EnumMap<>(ModuleValue.class);
    private static Object world;
    private static Object connection;
    private static Perspective autoSaved,snapSaved,freeSaved;
    private static int autoKind;
    private static final boolean[] snaps=new boolean[2];
    private static boolean free,watchEnabled;
    private static float yaw,pitch;
    static void register(ClientConfig c){config=c;}
    private static boolean down(MinecraftClient c,ModuleValue key){int code=config.hud(key.module).value(key);return code>=0 && GLFW.glfwGetKey(c.getWindow().getHandle(),code)==GLFW.GLFW_PRESS;}
    private static boolean edge(MinecraftClient c,ModuleValue key,boolean usable){boolean next=down(c,key),last=PRESSED.getOrDefault(key,false);PRESSED.put(key,next);return usable&&next&&!last;}
    private static Perspective view(int value){return Perspective.values()[value];}
    private static void perspective(MinecraftClient c,Perspective p){if(p!=null && p!=c.options.getPerspective()){c.options.setPerspective(p);c.worldRenderer.scheduleTerrainUpdate();c.gameRenderer.onCameraEntitySet(c.options.getPerspective().isFirstPerson()?c.getCameraEntity():null);}}
    private static void restore(MinecraftClient c){if(free){perspective(c,freeSaved);free=false;}if(snapSaved!=null){perspective(c,snapSaved);snapSaved=null;}snaps[0]=snaps[1]=false;if(autoSaved!=null){perspective(c,autoSaved);autoSaved=null;}autoKind=0;}
    static void tick(MinecraftClient c){
        if(world!=c.world){restore(c);PRESSED.clear();world=c.world;}
        if(connection!=c.getNetworkHandler()){connection=c.getNetworkHandler();WATCH.disconnect();}
        if(c.player==null || c.world==null)return;
        long now=Util.getMeasuringTimeMs();boolean usable=c.currentScreen==null && c.getOverlay()==null && c.isWindowFocused();
        HudSettings auto=config.hud(HudModule.AUTO_PERSPECTIVE),snap=config.hud(HudModule.SNAPLOOK),freelook=config.hud(HudModule.PERSPECTIVE),watch=config.hud(HudModule.STOPWATCH);
        if(!watch.enabled && watchEnabled)WATCH.disconnect();watchEnabled=watch.enabled;
        if(watch.enabled){WATCH.tick(now);if(edge(c,ModuleValue.WATCH_START,usable))WATCH.startEnd(now);if(edge(c,ModuleValue.WATCH_PAUSE,usable))WATCH.pause(now);if(edge(c,ModuleValue.WATCH_RESET,usable))WATCH.reset(now);}
        else {edge(c,ModuleValue.WATCH_START,false);edge(c,ModuleValue.WATCH_PAUSE,false);edge(c,ModuleValue.WATCH_RESET,false);}
        boolean freeEdge=edge(c,ModuleValue.FREE_KEY,usable&&freelook.enabled);
        if(freeEdge){if(free)endFree(c,freelook);else{restore(c);freeSaved=c.options.getPerspective();yaw=c.player.getYaw();pitch=c.player.getPitch();if(freelook.value(ModuleValue.FREE_VIEW)==1){yaw+=180;pitch=-pitch;}free=true;perspective(c,freelook.value(ModuleValue.FREE_VIEW)==0?Perspective.THIRD_PERSON_BACK:Perspective.THIRD_PERSON_FRONT);}}
        if(free && (!usable || !freelook.enabled || freelook.option(HudOption.FREE_HOLD)&&!down(c,ModuleValue.FREE_KEY)))endFree(c,freelook);
        if(free && c.options.togglePerspectiveKey.isPressed())free=false;
        if(free)return;
        ModuleValue[] keys={ModuleValue.SNAP_KEY,ModuleValue.SNAP_SECOND_KEY},views={ModuleValue.SNAP_VIEW,ModuleValue.SNAP_SECOND_VIEW};
        for(int i=0;i<2;i++){
            boolean pressed=edge(c,keys[i],usable&&snap.enabled);
            if(pressed){if(snapSaved==null){if(autoSaved!=null){perspective(c,autoSaved);autoSaved=null;autoKind=0;}snapSaved=c.options.getPerspective();}if(snap.option(HudOption.SNAP_HOLD))snaps[i]=true;else {snaps[i]=!snaps[i];snaps[1-i]=false;}if(snaps[i])perspective(c,snap.value(views[i])==0?Perspective.THIRD_PERSON_BACK:Perspective.THIRD_PERSON_FRONT);}
            if(snap.option(HudOption.SNAP_HOLD)&&(!usable || !snap.enabled || !down(c,keys[i])))snaps[i]=false;
        }
        if(!snap.enabled || !usable)snaps[0]=snaps[1]=false;
        if(snapSaved!=null){if(!snaps[0]&&!snaps[1]){perspective(c,snapSaved);snapSaved=null;}else return;}
        int kind=0,target=0;
        if(auto.enabled){if(auto.option(HudOption.AUTO_ELYTRA)&&c.player.isFallFlying()){kind=1;target=auto.value(ModuleValue.AUTO_ELYTRA_VIEW);}if(auto.option(HudOption.AUTO_VEHICLE)&&c.player.hasVehicle()){kind=2;target=auto.value(ModuleValue.AUTO_VEHICLE_VIEW);}if(auto.option(HudOption.AUTO_SWIMMING)&&c.player.isSwimming()){kind=3;target=auto.value(ModuleValue.AUTO_SWIM_VIEW);}}
        if(kind==0){if(autoSaved!=null){perspective(c,autoSaved);autoSaved=null;}autoKind=0;}else if(kind!=autoKind){if(autoSaved==null)autoSaved=c.options.getPerspective();perspective(c,view(target));autoKind=kind;}
    }
    private static void endFree(MinecraftClient c,HudSettings s){free=false;perspective(c,freeSaved);if(c.player!=null&&s.option(HudOption.FREE_RETAIN)){c.player.setYaw(yaw);c.player.setPitch(pitch);}}
    public static boolean free(){return free && config!=null && config.hud(HudModule.PERSPECTIVE).enabled;}
    public static float yaw(){return yaw;}
    public static float pitch(){return pitch;}
    public static boolean turn(double x,double y){if(!free())return false;HudSettings s=config.hud(HudModule.PERSPECTIVE);yaw+=(float)x*(s.option(HudOption.FREE_INVERT_YAW)?-.15f:.15f);pitch=Math.max(-90,Math.min(90,pitch+(float)y*(s.option(HudOption.FREE_INVERT_PITCH)?-.15f:.15f)));return true;}
    public static long time(long original){if(config==null)return original;HudSettings s=config.hud(HudModule.TIME_CHANGER);return s.enabled?LilacWorldRules.time(s.value(ModuleValue.TIME_PERCENT),s.option(HudOption.TIME_REAL),java.time.LocalTime.now().toSecondOfDay(),21600,64800):original;}
    public static float rain(float original,boolean thunder){if(config==null)return original;HudSettings s=config.hud(HudModule.WEATHER_CHANGER);if(!s.enabled || s.value(ModuleValue.WEATHER_MODE)==0)return original;int mode=s.value(ModuleValue.WEATHER_MODE);return thunder?(mode==3?1:0):(mode>=2?1:0);}
    public static int precipitationColor(){return config!=null&&config.hud(HudModule.WEATHER_CHANGER).enabled?config.hud(HudModule.WEATHER_CHANGER).value(ModuleValue.WEATHER_COLOR):0xFFFFFF;}
    public static boolean flash(ItemEntity item){if(config==null)return false;HudSettings s=config.hud(HudModule.ITEM_DESPAWN);return s.enabled&&LilacWorldRules.flash(item.getItemAge(),s.value(ModuleValue.DESPAWN_LIFETIME),s.value(ModuleValue.DESPAWN_THRESHOLD),s.value(ModuleValue.DESPAWN_RATE),s.option(HudOption.DESPAWN_DYNAMIC),s.value(ModuleValue.DESPAWN_MIN_RATE),Util.getMeasuringTimeMs()/50);}
    static String stopwatch(){return config==null?"":WATCH.text(Util.getMeasuringTimeMs(),config.hud(HudModule.STOPWATCH).option(HudOption.STOPWATCH_MILLI));}
}
