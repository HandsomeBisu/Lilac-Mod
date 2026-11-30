package dev.lilac.fabric;

import dev.lilac.core.*;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.*;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.nbt.*;
import net.minecraft.potion.PotionUtil;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

/** Main-hand metadata and timing corresponding to reference ebx/hzg, using 1.20.1 NBT APIs. */
final class ItemInfoHud {
    private static final ItemInfoVisibility VISIBILITY=new ItemInfoVisibility();
    private static ItemStack previous=ItemStack.EMPTY,reference=ItemStack.EMPTY;
    private static boolean wasAlert;
    private static final Map<String,String> ENCHANT_NAMES=Map.ofEntries(
        Map.entry("protection","P"),Map.entry("fire_protection","FP"),Map.entry("feather_falling","FF"),Map.entry("blast_protection","BP"),
        Map.entry("projectile_protection","PP"),Map.entry("respiration","R"),Map.entry("aqua_affinity","AA"),Map.entry("thorns","T"),
        Map.entry("depth_strider","DS"),Map.entry("frost_walker","FW"),Map.entry("binding_curse","CoB"),Map.entry("soul_speed","SS"),Map.entry("swift_sneak","SwS"),
        Map.entry("sharpness","SH"),Map.entry("smite","SM"),Map.entry("bane_of_arthropods","BoA"),Map.entry("knockback","KB"),Map.entry("fire_aspect","FA"),
        Map.entry("looting","L"),Map.entry("sweeping","SE"),Map.entry("efficiency","EFF"),Map.entry("silk_touch","ST"),Map.entry("unbreaking","UNB"),Map.entry("fortune","F"),
        Map.entry("power","POW"),Map.entry("punch","PUN"),Map.entry("flame","FLA"),Map.entry("infinity","INF"),Map.entry("luck_of_the_sea","LoS"),Map.entry("lure","LU"),
        Map.entry("loyalty","LOY"),Map.entry("impaling","IMP"),Map.entry("riptide","RIP"),Map.entry("channeling","CHA"),Map.entry("multishot","MS"),
        Map.entry("quick_charge","QC"),Map.entry("piercing","PRC"),Map.entry("mending","MEN"),Map.entry("vanishing_curse","CoV"));

    static void clear(){previous=reference=ItemStack.EMPTY;wasAlert=false;VISIBILITY.reset();}
    static HudContent tick(MinecraftClient client,HudSettings settings){
        ItemStack held=client.player.getMainHandStack();long now=Util.getMeasuringTimeMs();
        if(held!=reference || !ItemStack.areEqual(previous,held)){VISIBILITY.changed(now);previous=held.copy();reference=held;}
        boolean alert=alert(held,settings);
        if(alert && !wasAlert && settings.enabled && settings.option(HudOption.ITEM_ALERT_SOUND))
            client.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP,settings.value(ModuleValue.ITEM_ALERT_VOLUME)/100f,1);
        wasAlert=alert;
        return content(held,client.player.getInventory().main,settings,alert).fading(VISIBILITY.changedAt(),settings.value(ModuleValue.ITEM_FADE_DELAY),settings.option(HudOption.ITEM_FADE)&&!alert);
    }
    static boolean alert(ItemStack held,HudSettings s){return s.option(HudOption.ITEM_DURABILITY) && s.option(HudOption.ITEM_ALERT) && held.isDamageable() && !held.isEmpty() && (held.getMaxDamage()-held.getDamage())/(double)held.getMaxDamage()<=s.value(ModuleValue.ITEM_ALERT_PERCENT)/100.0;}
    static int count(List<ItemStack> inventory,ItemStack held){
        boolean bow=held.getItem() instanceof BowItem || held.getItem() instanceof CrossbowItem;
        int total=0;for(ItemStack stack:inventory)if(!stack.isEmpty() && (bow?(stack.isOf(Items.ARROW)||stack.isOf(Items.TIPPED_ARROW)):ItemStack.canCombine(stack,held)))total+=stack.getCount();return total;
    }
    static HudContent content(ItemStack held,List<ItemStack> inventory,HudSettings s,boolean alert){
        List<HudContent.Row> rows=new ArrayList<>();if(held.isEmpty())return new HudContent(rows,false,false);
        if(alert)add(rows,Text.translatable("lilac.item.low_durability",String.format(Locale.ROOT,"%.1f",(held.getMaxDamage()-held.getDamage())*100.0/held.getMaxDamage())).getString(),s,ModuleValue.ITEM_ALERT_COLOR);
        int total=count(inventory,held);
        if(s.option(HudOption.ITEM_COUNT) && total>=s.value(ModuleValue.ITEM_MIN_COUNT))add(rows,(s.option(HudOption.ITEM_PREFIXLESS)?"":Text.translatable("lilac.item.total").getString()+": ")+total,s,ModuleValue.ITEM_COUNT_COLOR);
        if(s.option(HudOption.ENCHANTS))add(rows,enchants(held),s,ModuleValue.ITEM_ENCHANT_COLOR);
        if(s.option(HudOption.ITEM_DURABILITY) && held.getMaxDamage()>0){
            String value=held.getNbt()!=null && held.getNbt().getBoolean("Unbreakable")?Text.translatable("item.unbreakable").getString():Integer.toString(held.getMaxDamage()-held.getDamage());
            add(rows,Text.translatable("lilac.item.durability").getString()+": "+value,s,ModuleValue.ITEM_DAMAGE_COLOR);
        }
        if(s.option(HudOption.ITEM_CONTAINER))add(rows,container(held),s,ModuleValue.ITEM_CONTAINER_COLOR);
        if(s.option(HudOption.ITEM_TEXT))add(rows,detailText(held),s,ModuleValue.ITEM_TEXT_COLOR);
        return new HudContent(rows,false,false);
    }
    private static void add(List<HudContent.Row> rows,String text,HudSettings s,ModuleValue color){
        if(text.isBlank())return;List<String> lines=List.of(text.split("\n"));int rgb=s.value(color);boolean shadow=s.option(HudOption.ITEM_SHADOW);
        rows.add(new HudContent.Row(ItemStack.EMPTY,null,null,lines,0,new HudContent.Decoration(null,false,rgb,shadow,shadow,0,lines.get(0).length(),rgb)));
    }
    static String enchants(ItemStack stack){
        var effects=PotionUtil.getPotionEffects(stack);
        if(!effects.isEmpty())return effects.stream().map(effect->{int seconds=effect.getDuration()/20;return Text.translatable(effect.getEffectType().getTranslationKey()).getString()+" "+(effect.getAmplifier()+1)+" ("+seconds/60+String.format(Locale.ROOT,":%02d)",seconds%60);}).collect(java.util.stream.Collectors.joining(" "));
        List<String> list=new ArrayList<>();EnchantmentHelper.get(stack).forEach((enchantment,level)->{
            var id=Registries.ENCHANTMENT.getId(enchantment);String shortName=id==null?null:ENCHANT_NAMES.get(id.getPath());
            if(shortName!=null)list.add(shortName+" "+level);
        });Collections.sort(list);return String.join(" ",list);
    }
    static String container(ItemStack stack){
        NbtCompound tag=stack.getSubNbt("BlockEntityTag");if(tag==null)return "";
        if(tag.contains("LootTable",NbtElement.STRING_TYPE))return "???";
        NbtList data=tag.getList("Items",NbtElement.COMPOUND_TYPE);List<String> items=new ArrayList<>();int nonempty=0;
        for(int i=0;i<data.size();i++){ItemStack item=ItemStack.fromNbt(data.getCompound(i));if(item.isEmpty())continue;
            nonempty++;if(nonempty>4)break;
            items.add(item.getName().getString()+(item.getCount()>1?" x"+item.getCount():""));
        }
        StringBuilder result=new StringBuilder();for(int i=0;i<items.size();i++){if(i>0)result.append(i%2==0?",\n":", ");result.append(items.get(i));}
        if(nonempty>4)result.append(" . . .");return result.toString();
    }
    static String detailText(ItemStack stack){
        NbtCompound block=stack.getSubNbt("BlockEntityTag"),tag=stack.getNbt();String value=block==null?"":block.getString("Command");
        if(value.isBlank() && tag!=null && !tag.getString("title").isBlank() && !tag.getString("author").isBlank())value=tag.getString("title")+" - "+tag.getString("author");
        if(value.isBlank()){
            NbtCompound display=stack.getSubNbt("display");NbtList lore=display==null?new NbtList():display.getList("Lore",NbtElement.STRING_TYPE);
            if(!lore.isEmpty())try{Text text=Text.Serializer.fromJson(lore.getString(0));if(text!=null)value=text.getString();}catch(RuntimeException ignored){} // Malformed server lore must not break HUD rendering.
        }
        value=value.strip();return value.substring(0,Math.min(20,value.length()));
    }
}
