package dev.lilac.fabric;

import dev.lilac.core.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

public final class Zoom {
    private static final LilacZoomState STATE=new LilacZoomState();
    private static ClientConfig config;
    private static KeyBinding key,in,out;
    private static boolean latched;
    static void register(ClientConfig settings){
        config=settings;
        key=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.lilac.zoom",InputUtil.Type.KEYSYM,GLFW.GLFW_KEY_C,"Lilac Client"));
        in=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.lilac.zoom_in",InputUtil.Type.KEYSYM,GLFW.GLFW_KEY_UNKNOWN,"Lilac Client"));
        out=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.lilac.zoom_out",InputUtil.Type.KEYSYM,GLFW.GLFW_KEY_UNKNOWN,"Lilac Client"));
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            ZoomSettings z=config.zoom();boolean allowed=usable();
            while(key.wasPressed())if(allowed && z.toggle)latched=!latched;
            if(!allowed){reset();while(in.wasPressed()){}while(out.wasPressed()){}return;}
            update(z.toggle?latched:key.isPressed());
            long now=Util.getMeasuringTimeMs();
            while(in.wasPressed())STATE.key(1,z,now);
            while(out.wasPressed())STATE.key(-1,z,now);
        });
    }
    private static boolean requirement(){
        var c=MinecraftClient.getInstance();int mode=config.zoom().value(ZoomValue.REQUIREMENT);
        if(mode==0)return true;
        if(c.player.getMainHandStack().isOf(Items.SPYGLASS)||c.player.getOffHandStack().isOf(Items.SPYGLASS))return true;
        if(mode==3)return false;
        int end=mode==2?9:36;
        for(int i=0;i<end;i++)if(c.player.getInventory().getStack(i).isOf(Items.SPYGLASS))return true;
        return false;
    }
    private static boolean usable(){
        var c=MinecraftClient.getInstance();
        return config!=null && config.zoom().enabled && c.player!=null && c.world!=null && c.currentScreen==null && c.getOverlay()==null && c.isWindowFocused() && requirement();
    }
    private static void sound(boolean active){
        if(config!=null && config.zoom().option(ZoomOption.SOUNDS) && MinecraftClient.getInstance().player!=null)
            MinecraftClient.getInstance().player.playSound(active?SoundEvents.ITEM_SPYGLASS_USE:SoundEvents.ITEM_SPYGLASS_STOP_USING,config.zoom().value(ZoomValue.VOLUME)/100f,1);
    }
    private static void update(boolean pressed){boolean old=STATE.active();STATE.update(pressed,config.zoom(),Util.getMeasuringTimeMs());if(old!=pressed)sound(pressed);}
    private static void reset(){if(STATE.active())sound(false);STATE.reset();latched=false;}
    static KeyBinding binding(){return key;}
    static KeyBinding inBinding(){return in;}
    static KeyBinding outBinding(){return out;}
    public static double magnification(){
        if(!usable()){reset();return 1;}
        update(config.zoom().toggle?latched:key.isPressed());
        long now=Util.getMeasuringTimeMs();STATE.frame(config.zoom(),now);return STATE.factor(now);
    }
    public static boolean active(){magnification();return STATE.active();}
    public static double sensitivity(double original){
        double factor=magnification();if(factor<=1.001)return original;
        var z=config.zoom();double ratio=z.value(ZoomValue.SENSITIVITY_MODE)==1?1:1/factor;
        ratio=Math.min(1,ratio*(z.option(ZoomOption.SMOOTH_MOVEMENT)?4:1));
        return original*ratio*z.value(ZoomValue.SENSITIVITY)/100.0;
    }
    public static boolean smoothMovement(boolean original){return magnification()>1.001?config.zoom().option(ZoomOption.SMOOTH_MOVEMENT):original;}
    public static boolean scopeOverlay(boolean vanilla){
        if(config==null || !config.zoom().enabled)return vanilla;
        return switch(config.zoom().value(ZoomValue.TEXTURE)){case 1->false;case 2->vanilla||active();default->vanilla;};
    }
    public static boolean scroll(double vertical){if(!usable())return false;update(config.zoom().toggle?latched:key.isPressed());return STATE.scroll(vertical,config.zoom(),Util.getMeasuringTimeMs());}
    public static double fov(double degrees){return degrees/magnification();}
}
