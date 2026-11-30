package dev.lilac.fabric;

import dev.lilac.core.*;
import dev.lilac.ui.LilacInventoryLayout;
import java.util.*;
import net.minecraft.block.Blocks;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.*;
import net.minecraft.text.Text;

/** Editor-only fallback snapshots. Never changes tick caches, player state or persisted settings. */
final class HudPreviewContent {
    static boolean editing(Screen screen) {
        return screen instanceof HudMenu || screen instanceof SettingsScreen || screen instanceof DetailScreen || screen instanceof HudStylePreviewScreen;
    }
    static boolean visible(Screen screen,HudModule module,boolean enabled) {
        return module.rendersHud() && (enabled || screen instanceof HudStylePreviewScreen preview && preview.previewModule()==module);
    }
    static HudContent resolve(HudModule module,HudSettings settings,HudContent live,boolean editing) {
        if(!module.rendersHud())return HudContent.text("");
        if(!editing)return live;
        HudContent content=live.isEmpty()?sample(module,settings):live;
        if(content.isEmpty())content=HudContent.text(HudValues.label(module));
        return content.editing();
    }
    private static HudContent sample(HudModule module,HudSettings s) {
        switch(module) {
            case SCOREBOARD: return HudContent.text("Lilac Client\nPlayers: 12\nCoins: 240");
            case POTION_EFFECTS:
                return RichHudValues.potions(List.of(new StatusEffectInstance(StatusEffects.WEAKNESS,1640,0)),s);
            case ARMOR_STATUS: {
                List<HudContent.Row> rows=new ArrayList<>();
                for(Item item:new Item[]{Items.DIAMOND_HELMET,Items.DIAMOND_CHESTPLATE,Items.DIAMOND_LEGGINGS,Items.DIAMOND_BOOTS}) {
                    ItemStack stack=new ItemStack(item);stack.setDamage(stack.getMaxDamage()/4);RichHudValues.armor(rows,stack,s);
                }
                return new HudContent(rows,s.value(ModuleValue.ARMOR_LIST)==1,false);
            }
            case ITEM_INFO: {
                ItemStack sword=new ItemStack(Items.DIAMOND_SWORD);sword.setDamage(120);
                sword.addEnchantment(Enchantments.SHARPNESS,5);sword.addEnchantment(Enchantments.UNBREAKING,3);
                // Use the real, side-effect-free metadata formatter; do not advance fade timers or play alerts.
                return ItemInfoHud.content(sword,List.of(sword),s,false);
            }
            case BLOCK_INDICATOR: {
                List<String> lines=new ArrayList<>();lines.add(Blocks.GRASS_BLOCK.getName().getString());
                if(s.option(HudOption.BLOCK_ID))lines.add("minecraft:grass_block");
                if(s.option(HudOption.BLOCK_PROGRESS))lines.add("50%");
                return new HudContent(List.of(new HudContent.Row(new ItemStack(Items.GRASS_BLOCK),null,Blocks.GRASS_BLOCK.getDefaultState(),lines,24)),false,false);
            }
            case ITEM_COUNTER: {
                List<HudContent.Row> rows=new ArrayList<>();int alignment=s.value(ModuleValue.COUNTER_ALIGN);
                for(String id:s.selectedItems()) {
                    ItemStack stack=ItemSelectScreen.stack(id);if(stack.isEmpty())continue;
                    rows.add(new HudContent.Row(stack,null,null,List.of("16"),16,new HudContent.Decoration(null,alignment==1,s.style.textColor,s.shadow,s.shadow,0,0,0,alignment)));
                }
                return new HudContent(rows,s.mode==0,false);
            }
            case INVENTORY: {
                ItemStack diamonds=new ItemStack(Items.DIAMOND,16);
                if(!s.option(HudOption.INVENTORY_HUD)) {
                    String name=s.option(HudOption.INVENTORY_PICKUP_NAME)?diamonds.getName().getString()+" ":"";
                    return new HudContent(List.of(new HudContent.Row(diamonds,null,null,List.of(name+"+16"),16)),false,false);
                }
                LilacInventoryLayout grid=new LilacInventoryLayout(s.mode==0);List<HudContent.Slot> slots=new ArrayList<>();
                for(int i=0;i<27;i++)slots.add(new HudContent.Slot(i==0?diamonds:ItemStack.EMPTY,grid.x(i),grid.y(i),true,true,8,
                        s.option(HudOption.INVENTORY_SLOT_BACKGROUND)?Math.round(s.value(ModuleValue.INVENTORY_SLOT_OPACITY)*2.55f)<<24|s.value(ModuleValue.INVENTORY_SLOT_COLOR):0,
                        s.option(HudOption.INVENTORY_SLOT_BORDER)?0xFF000000|s.value(ModuleValue.INVENTORY_BORDER_COLOR):0));
                return HudContent.inventory(slots,grid.width,grid.height);
            }
            case REACH_DISPLAY: return HudContent.text(label(String.format(Locale.ROOT,"%."+s.value(ModuleValue.REACH_DIGITS)+"f",3.24),"Blocks",s.value(ModuleValue.REACH_LABEL)));
            case COMBO_DISPLAY: return HudContent.text(label("3","Combo",s.value(ModuleValue.COMBO_LABEL)));
            case PING: return HudContent.text("42 ms");
            case FPS: return HudContent.text(s.option(HudOption.FPS_REVERSED)?"FPS 144":"144 FPS");
            case MOUSE_STROKES: return MouseStrokes.content(s);
            case DIRECTION: return HudContent.compass(new HudContent.Compass(s.value(ModuleValue.DIRECTION_WIDTH),s.value(ModuleValue.DIRECTION_DEGREES),s.mode,s.value(ModuleValue.DIRECTION_MARKER),s.value(ModuleValue.DIRECTION_MARKER_COLOR)));
            default: return HudContent.text(Text.translatable("lilac."+module.id).getString());
        }
    }
    private static String label(String value,String label,int mode){return mode==0?label+": "+value:mode==1?value+" "+label:value;}
}

