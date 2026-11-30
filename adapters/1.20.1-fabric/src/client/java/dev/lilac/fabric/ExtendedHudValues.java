package dev.lilac.fabric;

import dev.lilac.core.*;
import dev.lilac.ui.LilacInventoryLayout;
import java.lang.management.ManagementFactory;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

final class ExtendedHudValues {
    private static final Map<HudModule,HudContent> CONTENT=new EnumMap<>(HudModule.class);
    private static final HudContent EMPTY=HudContent.text("");
    private static final java.lang.management.OperatingSystemMXBean OS=ManagementFactory.getOperatingSystemMXBean();
    private static long packsAt=-1;
    private static int packGeneration=-1,window=0,sampleTick;
    private static HudSettings packSettings,resourceSettings;
    private static RollingSample cpu,gpu,ram;
    static boolean rich(HudModule module){return module==HudModule.INVENTORY || module==HudModule.PACK_DISPLAY || module==HudModule.SYSTEM_RESOURCES;}
    static HudContent content(HudModule module){return CONTENT.getOrDefault(module,EMPTY);}
    static void clear(){CONTENT.clear();packsAt=-1;window=0;packSettings=resourceSettings=null;}
    private static boolean needed(MinecraftClient client,ClientConfig config,HudModule module){
        boolean needed=config.hud(module).enabled || client.currentScreen instanceof HudStylePreviewScreen preview && preview.previewModule()==module;
        if(!needed)CONTENT.remove(module);return needed;
    }
    static void tick(MinecraftClient client,ClientConfig config){
        if(needed(client,config,HudModule.INVENTORY))inventory(client,config.hud(HudModule.INVENTORY));
        long now=net.minecraft.util.Util.getMeasuringTimeMs();
        if(needed(client,config,HudModule.PACK_DISPLAY)){
            HudSettings s=config.hud(HudModule.PACK_DISPLAY);
            if(packsAt<0 || now-packsAt>=1000 || packGeneration!=PackIcons.generation || !samePacks(s,packSettings)){
                CONTENT.put(HudModule.PACK_DISPLAY,packContent(client,s));packsAt=now;packGeneration=PackIcons.generation;packSettings=s;
            }
        }else packsAt=-1;
        if(needed(client,config,HudModule.SYSTEM_RESOURCES))resources(client,config.hud(HudModule.SYSTEM_RESOURCES));else window=0;
    }
    private static void inventory(MinecraftClient client,HudSettings s){
        List<HudContent.Slot> slots=new ArrayList<>();int width=0,height=0;
        if(s.option(HudOption.INVENTORY_HUD)){
            LilacInventoryLayout grid=new LilacInventoryLayout(s.mode==0);width=grid.width;height=grid.height;
            int alpha=Math.round(s.value(ModuleValue.INVENTORY_SLOT_OPACITY)*2.55f)<<24;
            for(int i=0;i<27;i++)slots.add(new HudContent.Slot(client.player.getInventory().getStack(grid.slot(i)),grid.x(i),grid.y(i),true,true,8,
                    s.option(HudOption.INVENTORY_SLOT_BACKGROUND)?alpha|s.value(ModuleValue.INVENTORY_SLOT_COLOR):0,
                    s.option(HudOption.INVENTORY_SLOT_BORDER)?0xFF000000|s.value(ModuleValue.INVENTORY_BORDER_COLOR):0));
        }
        CONTENT.put(HudModule.INVENTORY,HudContent.inventory(slots,width,height,InventoryEnhancements.pickups(s)));
    }
    static HudContent packContent(MinecraftClient client,HudSettings s){
        List<HudContent.Row> rows=new ArrayList<>();
        for(var pack:client.getResourcePackManager().getEnabledProfiles()){
            if(pack.getDisplayName().getString().startsWith("Fabric Mod"))continue;
            List<String> lines=new ArrayList<>();lines.add(clean(pack.getDisplayName().getString()));
            if(s.option(HudOption.PACK_DESCRIPTION)){
                var wrapped=LilacFonts.renderer().wrapLines(pack.getDescription(),157);
                for(var text:wrapped){StringBuilder str=new StringBuilder();text.accept((i,style,cp)->{str.appendCodePoint(cp);return true;});lines.add(str.toString());}
            }
            rows.add(new HudContent.Row(ItemStack.EMPTY,null,null,lines,s.option(HudOption.PACK_ICON)?22:0,new HudContent.Decoration(
                    s.option(HudOption.PACK_ICON)?PackIcons.icon(pack):null,s.option(HudOption.PACK_ALIGN_RIGHT),s.value(ModuleValue.PACK_DESCRIPTION_COLOR),
                    s.option(HudOption.PACK_TITLE_SHADOW),s.option(HudOption.PACK_DESCRIPTION_SHADOW),0,0,0)));
        }
        return new HudContent(rows,s.mode==1,false);
    }
    private static void resources(MinecraftClient client,HudSettings s){
        int desired=s.value(ModuleValue.SYSTEM_WINDOW);
        if(window!=desired){window=desired;cpu=new RollingSample(window);gpu=new RollingSample(window);ram=new RollingSample(window);sampleTick=window;}
        double cp=cpu.add(OS instanceof com.sun.management.OperatingSystemMXBean os?os.getCpuLoad():Double.NaN);
        double gp=gpu.add(client.getGpuUtilizationPercentage()/100.0);
        Runtime runtime=Runtime.getRuntime();double memory=ram.add((runtime.totalMemory()-runtime.freeMemory())/1048576.0);
        if(++sampleTick<window && sameResources(s,resourceSettings))return;sampleTick=0;resourceSettings=s;
        List<HudContent.Row> rows=new ArrayList<>();
        if(s.option(HudOption.SYSTEM_GPU))resourceRow(rows,"GPU",SystemReadouts.cpu(gp),s.option(HudOption.SYSTEM_GPU_KEY),s);
        if(s.option(HudOption.SYSTEM_CPU))resourceRow(rows,"CPU",SystemReadouts.cpu(cp),s.option(HudOption.SYSTEM_CPU_KEY),s);
        if(s.option(HudOption.SYSTEM_HEAP)){
            long max=runtime.maxMemory()/1048576;String value=s.option(HudOption.SYSTEM_PERCENT)?Math.round(memory/max*100)+"%":(int)memory+"/"+max+" MB";
            resourceRow(rows,"RAM",value,s.option(HudOption.SYSTEM_RAM_KEY),s);
        }
        CONTENT.put(HudModule.SYSTEM_RESOURCES,new HudContent(rows,s.mode==1,false));
    }
    private static void resourceRow(List<HudContent.Row> rows,String label,String value,boolean key,HudSettings s){
        if(value.isEmpty())return;
        boolean right=s.option(HudOption.SYSTEM_ALIGN_RIGHT);String text=key?right?value+" :"+label:label+": "+value:value;
        int start=key?(right?value.length()+2:0):0,end=key?start+label.length():0;
        rows.add(new HudContent.Row(ItemStack.EMPTY,null,null,List.of(text),0,new HudContent.Decoration(null,right,s.style.textColor,s.shadow,s.shadow,start,end,s.value(ModuleValue.SYSTEM_KEYS_COLOR))));
    }
    private static String clean(String value){return value.replace('\n',' ').replace('\r',' ').replace('\t',' ');}
    private static boolean samePacks(HudSettings a,HudSettings b){return b!=null && a.mode==b.mode && a.option(HudOption.PACK_ICON)==b.option(HudOption.PACK_ICON)
        && a.option(HudOption.PACK_DESCRIPTION)==b.option(HudOption.PACK_DESCRIPTION) && a.option(HudOption.PACK_ALIGN_RIGHT)==b.option(HudOption.PACK_ALIGN_RIGHT)
        && a.option(HudOption.PACK_TITLE_SHADOW)==b.option(HudOption.PACK_TITLE_SHADOW) && a.option(HudOption.PACK_DESCRIPTION_SHADOW)==b.option(HudOption.PACK_DESCRIPTION_SHADOW)
        && a.value(ModuleValue.PACK_DESCRIPTION_COLOR)==b.value(ModuleValue.PACK_DESCRIPTION_COLOR);}
    private static boolean sameResources(HudSettings a,HudSettings b){if(b==null || a.mode!=b.mode || a.shadow!=b.shadow)return false;
        for(HudOption o:new HudOption[]{HudOption.SYSTEM_CPU,HudOption.SYSTEM_GPU,HudOption.SYSTEM_HEAP,HudOption.SYSTEM_PERCENT,HudOption.SYSTEM_CPU_KEY,HudOption.SYSTEM_GPU_KEY,HudOption.SYSTEM_RAM_KEY,HudOption.SYSTEM_ALIGN_RIGHT})if(a.option(o)!=b.option(o))return false;
        return a.value(ModuleValue.SYSTEM_KEYS_COLOR)==b.value(ModuleValue.SYSTEM_KEYS_COLOR);}
}
