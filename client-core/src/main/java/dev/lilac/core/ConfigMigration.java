package dev.lilac.core;

import java.util.Properties;

/** One-time semantic migration from the 0.1.20 custom module interpretations. */
public final class ConfigMigration {
    public static final String REVISION="lilac-config-v1";
    private ConfigMigration(){}
    static boolean apply(Properties p){
        if(p.containsKey("referenceRevision"))return false;
        boolean legacy=p.containsKey("inventory.skipEmptySlots") || p.containsKey("shield_status.showCooldown") || p.containsKey("light_level.showBlockLight") || p.containsKey("system_resources.showAllocatedHeap");
        if(!legacy)return false;
        p.setProperty("referenceRevision",REVISION);
        p.setProperty("inventory.inventoryHudEnabled",p.getProperty("inventory.enabled","false"));
        p.setProperty("inventory.mode","0");p.setProperty("pack_display.mode","0");p.setProperty("direction.mode","0");
        boolean decimals=p.getProperty("coordinates.mode","0").equals("1");p.setProperty("coordinates.showCoordDecimals",Boolean.toString(decimals));p.setProperty("coordinates.mode","0");
        String time=p.getProperty("time.mode","0");p.setProperty("time.mode",time.equals("1")?"0":"1");
        if(time.equals("2")){p.setProperty("time.showTime","false");p.setProperty("time.showWorldTime","true");}
        p.setProperty("system_resources.showRAM",p.getProperty("system_resources.showHeap","true"));
        p.setProperty("system_resources.ramPercent",p.getProperty("system_resources.heapPercent","false"));
        if(!p.containsKey("item_counter.selectedItems")){
            String[] ids={"golden_apple","ender_pearl","arrow","totem_of_undying","end_crystal"};String[] keys={"goldenApple","enderPearl","arrows","totems","endCrystal"};StringBuilder selected=new StringBuilder();
            for(int i=0;i<ids.length;i++)if(Boolean.parseBoolean(p.getProperty("item_counter."+keys[i],"true"))){if(selected.length()>0)selected.append(',');selected.append("minecraft:").append(ids[i]);}
            p.setProperty("item_counter.selectedItems",selected.toString());
        }
        return true;
    }
}
