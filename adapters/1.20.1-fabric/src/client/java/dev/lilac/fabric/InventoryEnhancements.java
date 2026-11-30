package dev.lilac.fabric;

import dev.lilac.core.*;
import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

public final class InventoryEnhancements {
    private record Pickup(ItemStack stack,int count,long at){}
    private static ClientConfig config;
    private static final boolean[] marked=new boolean[36];
    private static final ItemStack[] previous=new ItemStack[36];
    private static final List<Pickup> pickups=new ArrayList<>();
    private static Object world;
    private static boolean wasOpen;
    private static String query="";
    static void register(ClientConfig settings){config=settings;ClientTickEvents.END_CLIENT_TICK.register(InventoryEnhancements::tick);HudRenderCallback.EVENT.register((draw,delta)->hotbar(draw));}
    public static HudSettings settings(){return config==null?HudModule.INVENTORY.defaults():config.hud(HudModule.INVENTORY);}
    public static boolean enabled(){return config!=null && settings().enabled;}
    public static String query(){return query;}
    public static void query(String next){query=next;}
    public static boolean searching(){return enabled() && settings().option(HudOption.INVENTORY_SEARCH);}
    private static void tick(MinecraftClient client){
        if(world!=client.world){world=client.world;Arrays.fill(previous,null);Arrays.fill(marked,false);pickups.clear();query="";}
        if(client.player==null || !enabled())return;
        HudSettings s=settings();boolean open=client.currentScreen instanceof HandledScreen<?>;
        for(int i=0;i<36;i++){
            ItemStack now=client.player.getInventory().getStack(i),before=previous[i];
            if(before==null){marked[i]=s.option(HudOption.INVENTORY_MARK_EXISTING) && !now.isEmpty();}
            else if(!now.isEmpty() && (!ItemStack.canCombine(before,now) || now.getCount()>before.getCount()))marked[i]=true;
            if(now.isEmpty())marked[i]=false;
            previous[i]=now.copy();
        }
        if(wasOpen && !open && s.option(HudOption.INVENTORY_MARK_CLOSED))Arrays.fill(marked,false);
        wasOpen=open;
        pickups.removeIf(p->Util.getMeasuringTimeMs()-p.at>s.value(ModuleValue.INVENTORY_PICKUP_DELAY)*100L);
    }
    public static void pickedUp(ItemStack stack,int count){
        if(!enabled() || stack.isEmpty() || count<=0)return;
        long now=Util.getMeasuringTimeMs();
        for(int i=0;i<pickups.size();i++){Pickup p=pickups.get(i);if(ItemStack.canCombine(p.stack,stack)){pickups.remove(i);pickups.add(0,new Pickup(stack.copy(),p.count+count,now));return;}}
        pickups.add(0,new Pickup(stack.copy(),count,now));
        while(pickups.size()>settings().value(ModuleValue.INVENTORY_PICKUP_LIMIT))pickups.remove(pickups.size()-1);
    }
    static List<HudContent.Row> pickups(HudSettings s){
        if(!s.option(HudOption.INVENTORY_PICKUP))return List.of();
        List<HudContent.Row> rows=new ArrayList<>();long now=Util.getMeasuringTimeMs();
        for(Pickup p:pickups){if(now-p.at>s.value(ModuleValue.INVENTORY_PICKUP_DELAY)*100L)continue;
            String name=s.option(HudOption.INVENTORY_PICKUP_NAME)?p.stack.getName().getString()+" ":"";
            rows.add(new HudContent.Row(p.stack,null,null,List.of(name+"+"+p.count),16));if(rows.size()>=s.value(ModuleValue.INVENTORY_PICKUP_LIMIT))break;}
        return rows;
    }
    public static void decorate(DrawContext draw,Slot slot,Slot focused){
        var client=MinecraftClient.getInstance();if(!enabled() || client.player==null)return;
        HudSettings s=settings();ItemStack stack=slot.getStack();int index=slot.inventory==client.player.getInventory()?slot.getIndex():-1;
        if(index>=0 && index<36 && slot==focused && s.option(HudOption.INVENTORY_MARK_HOVER))marked[index]=false;
        if(stack.isEmpty())return;
        draw.getMatrices().push();draw.getMatrices().translate(0,0,250);
        if(s.option(HudOption.INVENTORY_HIGHLIGHT) && index>=0 && index<36 && marked[index])draw.drawBorder(slot.x,slot.y,16,16,0xFF000000|s.value(ModuleValue.INVENTORY_HIGHLIGHT_COLOR));
        if(s.option(HudOption.INVENTORY_RARITY)){
            Integer color=stack.getRarity().formatting.getColorValue();if(color!=null)draw.drawBorder(slot.x-1,slot.y-1,18,18,0xFF000000|color);
        }
        if(s.option(HudOption.INVENTORY_DAMAGE_TEXT) && stack.isDamageable()){
            String text=Integer.toString(Math.max(0,stack.getMaxDamage()-stack.getDamage()));draw.getMatrices().push();draw.getMatrices().translate(slot.x+16,slot.y+11,0);draw.getMatrices().scale(0.5f,0.5f,1);
            draw.drawText(LilacFonts.renderer(),text,-LilacFonts.renderer().getWidth(text),0,s.style.textArgb(),true);draw.getMatrices().pop();
        }
        if(searching() && !query.isBlank()){
            boolean match=stack.getName().getString().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)) || net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).toString().contains(query.toLowerCase(Locale.ROOT));
            if(match)draw.drawBorder(slot.x-1,slot.y-1,18,18,0xFF000000|s.value(ModuleValue.INVENTORY_SEARCH_COLOR));else draw.fill(slot.x,slot.y,slot.x+16,slot.y+16,0x99000000);
        }
        draw.getMatrices().pop();
    }
    private static void hotbar(DrawContext draw){
        var client=MinecraftClient.getInstance();if(!enabled() || client.player==null || client.options.hudHidden || client.currentScreen!=null)return;
        HudSettings s=settings();int start=client.getWindow().getScaledWidth()/2-90,y=client.getWindow().getScaledHeight()-19;
        for(int i=0;i<9;i++){
            int x=start+i*20;ItemStack stack=client.player.getInventory().getStack(i);
            draw.getMatrices().push();draw.getMatrices().translate(0,0,250);
            if(s.option(HudOption.INVENTORY_HIGHLIGHT) && s.option(HudOption.INVENTORY_MARK_HOTBAR) && marked[i])draw.drawBorder(x+2,y,16,16,0xFF000000|s.value(ModuleValue.INVENTORY_HIGHLIGHT_COLOR));
            if(!stack.isEmpty() && s.option(HudOption.INVENTORY_RARITY) && s.option(HudOption.INVENTORY_RARITY_HOTBAR)){
                Integer color=stack.getRarity().formatting.getColorValue();if(color!=null)draw.drawBorder(x+2,y,16,16,0xFF000000|color);}
            if(s.option(HudOption.INVENTORY_HOTBAR_KEYS)){
                String key=client.options.hotbarKeys[i].getBoundKeyLocalizedText().getString();draw.getMatrices().push();draw.getMatrices().translate(x+2,y,0);draw.getMatrices().scale(0.6f,0.6f,1);draw.drawText(LilacFonts.renderer(),key,0,0,s.style.textArgb(),true);draw.getMatrices().pop();}
            if(!stack.isEmpty() && stack.isDamageable() && s.option(HudOption.INVENTORY_DAMAGE_TEXT) && s.option(HudOption.INVENTORY_DAMAGE_HOTBAR)){
                String value=Integer.toString(stack.getMaxDamage()-stack.getDamage());draw.getMatrices().push();draw.getMatrices().translate(x+18,y+11,0);draw.getMatrices().scale(0.5f,0.5f,1);draw.drawText(LilacFonts.renderer(),value,-LilacFonts.renderer().getWidth(value),0,s.style.textArgb(),true);draw.getMatrices().pop();}
            draw.getMatrices().pop();
        }
    }
}
