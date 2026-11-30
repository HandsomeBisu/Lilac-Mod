package dev.lilac.fabric;

import dev.lilac.core.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

final class CanonicalHudValues {
    private static boolean copyDown;
    static void tick(MinecraftClient client,ClientConfig config,Map<HudModule,String> values){
        var player=client.player;HudSettings coords=config.hud(HudModule.COORDINATES);List<String> lines=new ArrayList<>();
        String format=coords.option(HudOption.COORD_SHOW_DECIMALS)?"%."+coords.value(ModuleValue.COORD_DECIMALS)+"f":"%.0f";
        String x=number(player.getX(),format,coords.option(HudOption.COORD_SHOW_DECIMALS)),y=number(player.getY(),format,coords.option(HudOption.COORD_SHOW_DECIMALS)),z=number(player.getZ(),format,coords.option(HudOption.COORD_SHOW_DECIMALS));
        boolean prefix=coords.option(HudOption.COORD_PREFIX);
        if(coords.option(HudOption.COORD_XZ))lines.add((prefix?"X ":"")+x);
        if(coords.option(HudOption.COORD_Y))lines.add((prefix?"Y ":"")+y);
        if(coords.option(HudOption.COORD_XZ))lines.add((prefix?"Z ":"")+z);
        if(coords.option(HudOption.COORD_BLOCKS))lines.add("Block "+player.getBlockX()+" "+player.getBlockY()+" "+player.getBlockZ());
        if(coords.option(HudOption.COORD_CHUNKS))lines.add("Chunk "+player.getChunkPos().x+" "+(player.getBlockY()>>4)+" "+player.getChunkPos().z);
        if(coords.option(HudOption.COORD_BIOME))client.world.getBiome(player.getBlockPos()).getKey().ifPresent(key->{var id=key.getValue();String translation="biome."+id.getNamespace()+"."+id.getPath().replace('/','.');lines.add(I18n.hasTranslation(translation)?Text.translatable(translation).getString():id.toString());});
        float yaw=net.minecraft.util.math.MathHelper.wrapDegrees(player.getYaw());String[] dirs={"S","SW","W","NW","N","NE","E","SE"};String direction=dirs[Math.floorMod(Math.round(player.getYaw()/45),8)];
        if(coords.option(HudOption.COORD_DIRECTION))lines.add(direction);
        if(coords.option(HudOption.COORD_ANGLE))lines.add(String.format(Locale.ROOT,"%.1f°",yaw));
        values.put(HudModule.COORDINATES,String.join(coords.mode==0?"\n":"  ",lines));
        int key=coords.value(ModuleValue.COORD_COPY_KEY);boolean down=key>=0 && client.isWindowFocused() && GLFW.glfwGetKey(client.getWindow().getHandle(),key)==GLFW.GLFW_PRESS;
        if(coords.enabled && client.currentScreen==null && down && !copyDown)client.keyboard.setClipboard("X "+x+" Y "+y+" Z "+z);copyDown=down;
        values.put(HudModule.FPS,config.hud(HudModule.FPS).option(HudOption.FPS_REVERSED)?"FPS "+client.getCurrentFps():client.getCurrentFps()+" FPS");
        var entry=client.getNetworkHandler()==null?null:client.getNetworkHandler().getPlayerListEntry(player.getUuid());int ping=entry==null?0:entry.getLatency();
        values.put(HudModule.PING,ping>0?ping+" ms":"");
        HudSettings time=config.hud(HudModule.TIME);lines.clear();LocalDateTime now=LocalDateTime.now();
        if(time.option(HudOption.TIME_SYSTEM)){
            int date=time.value(ModuleValue.TIME_DATE_FORMAT);if(date>0)lines.add(now.format(DateTimeFormatter.ofPattern(date==1?"MMMM dd, yyyy":"MMM-dd-yy",Locale.getDefault())));
            lines.add(now.format(DateTimeFormatter.ofPattern(time.mode==0?"hh:mm a":"HH:mm",Locale.getDefault())));
        }
        if(time.option(HudOption.TIME_WORLD)){
            long ticks=Math.max(0,client.world.getTimeOfDay()),clock=Math.floorMod(ticks+6000,24000);int kind=time.value(ModuleValue.TIME_WORLD_FORMAT);
            String day="Day "+ticks/24000,clockText=String.format(Locale.ROOT,"%02d:%02d",clock/1000,clock%1000*60/1000);
            lines.add(kind==0?day:kind==1?clockText:day+" "+clockText);
        }
        values.put(HudModule.TIME,String.join(time.value(ModuleValue.TIME_ORIENTATION)==0?"\n":"  ",lines));
    }
    private static String number(double value,String format,boolean decimals){return decimals?String.format(Locale.ROOT,format,value):Long.toString((long)Math.floor(value));}
    static int pingColor(MinecraftClient client,HudSettings s){
        if(!s.option(HudOption.PING_DYNAMIC) || client.player==null || client.getNetworkHandler()==null)return s.style.textColor;
        var entry=client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());int ping=entry==null?0:entry.getLatency();
        return new HsvColor(Math.max((125-ping*10f/s.value(ModuleValue.PING_RATE))/360,0),1,1).rgb();
    }
}
