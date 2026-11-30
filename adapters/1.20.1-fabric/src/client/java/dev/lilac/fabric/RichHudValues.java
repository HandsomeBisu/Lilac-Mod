package dev.lilac.fabric;

import dev.lilac.core.ClientConfig;
import dev.lilac.core.HudModule;
import dev.lilac.core.HudOption;
import dev.lilac.core.HudReadouts;
import dev.lilac.core.HudSettings;
import dev.lilac.core.ModuleValue;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

final class RichHudValues {
    private static final Map<HudModule, HudContent> CONTENT = new EnumMap<>(HudModule.class);

    static boolean rich(HudModule module) {
        return module == HudModule.SCOREBOARD || module == HudModule.MOUSE_STROKES || module == HudModule.ARMOR_STATUS || module == HudModule.POTION_EFFECTS
                || module == HudModule.ITEM_INFO || module == HudModule.BLOCK_INDICATOR
                || module == HudModule.ITEM_COUNTER || module == HudModule.KEYSTROKES || module==HudModule.DIRECTION || ExtendedHudValues.rich(module);
    }

    static HudContent content(HudModule module) {
        if(module==HudModule.SCOREBOARD)return ScoreboardHud.content();
        if (ExtendedHudValues.rich(module)) return ExtendedHudValues.content(module);
        return CONTENT.getOrDefault(module, HudContent.text(""));
    }

    static void clear() { CONTENT.clear(); ExtendedHudValues.clear(); ItemInfoHud.clear(); }

    static void tick(MinecraftClient client, ClientConfig config) {
        ExtendedHudValues.tick(client, config);
        var player = client.player;
        CONTENT.put(HudModule.MOUSE_STROKES,MouseStrokes.content(config.hud(HudModule.MOUSE_STROKES)));
        HudSettings compass=config.hud(HudModule.DIRECTION);
        CONTENT.put(HudModule.DIRECTION,HudContent.compass(new HudContent.Compass(compass.value(ModuleValue.DIRECTION_WIDTH),compass.value(ModuleValue.DIRECTION_DEGREES),compass.mode,compass.value(ModuleValue.DIRECTION_MARKER),compass.value(ModuleValue.DIRECTION_MARKER_COLOR))));
        CONTENT.put(HudModule.KEYSTROKES, InputModules.keys(client));
        List<HudContent.Row> counters = new ArrayList<>();
        var counterSettings = config.hud(HudModule.ITEM_COUNTER);
        for (String selected:counterSettings.selectedItems()) {
            ItemStack sample=ItemSelectScreen.stack(selected);if(sample.isEmpty())continue;
            boolean variant=selected.contains("$");var potion=variant?net.minecraft.potion.PotionUtil.getPotion(sample):null;
            int total=0;for(int slot=0;slot<player.getInventory().size();slot++){var stack=player.getInventory().getStack(slot);if(stack.isOf(sample.getItem()) && (!variant || net.minecraft.potion.PotionUtil.getPotion(stack)==potion))total+=stack.getCount();}
            if (total == 0 && counterSettings.option(HudOption.COUNT_SKIP_ZERO)) continue;
            int alignment=counterSettings.value(ModuleValue.COUNTER_ALIGN);
            counters.add(new HudContent.Row(sample, null, null, List.of(Integer.toString(total)), 16,new HudContent.Decoration(null,alignment==1,counterSettings.style.textColor,counterSettings.shadow,counterSettings.shadow,0,0,0,alignment)));
        }
        CONTENT.put(HudModule.ITEM_COUNTER, new HudContent(counters, counterSettings.mode == 0, false));
        HudSettings settings = config.hud(HudModule.ITEM_INFO);
        CONTENT.put(HudModule.ITEM_INFO,ItemInfoHud.tick(client,settings));

        settings = config.hud(HudModule.ARMOR_STATUS);
        List<HudContent.Row> armor = new ArrayList<>();
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            armor(armor, player.getEquippedStack(slot), settings);
        }
        if (settings.option(HudOption.ARMOR_HAND) && (!settings.option(HudOption.ARMOR_REQUIRE_DAMAGEABLE) || player.getMainHandStack().isDamageable())) armor(armor, player.getMainHandStack(), settings);
        if (settings.option(HudOption.ARMOR_OFFHAND) && (!settings.option(HudOption.ARMOR_REQUIRE_DAMAGEABLE) || player.getOffHandStack().isDamageable())) armor(armor, player.getOffHandStack(), settings);
        CONTENT.put(HudModule.ARMOR_STATUS, new HudContent(armor, settings.value(ModuleValue.ARMOR_LIST)==1, false));

        settings = config.hud(HudModule.POTION_EFFECTS);
        CONTENT.put(HudModule.POTION_EFFECTS,potions(player.getStatusEffects(),settings));

        List<HudContent.Row> blocks = new ArrayList<>();
        if (player.raycast(config.hud(HudModule.BLOCK_INDICATOR).value(ModuleValue.BLOCK_RANGE),1,false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            var state = client.world.getBlockState(hit.getBlockPos());
            if (!state.isAir()) {
                List<String> lines = new ArrayList<>();
                lines.add(state.getBlock().getName().getString());
                if (config.hud(HudModule.BLOCK_INDICATOR).option(HudOption.BLOCK_ID)) lines.add(Registries.BLOCK.getId(state.getBlock()).toString());
                if(config.hud(HudModule.BLOCK_INDICATOR).option(HudOption.BLOCK_PROGRESS) && client.interactionManager!=null && client.interactionManager.isBreakingBlock()){
                    var breaking=(dev.lilac.fabric.mixin.BlockBreakingAccessor)client.interactionManager;
                    if(hit.getBlockPos().equals(breaking.lilacBreakingPos()))lines.add(Math.round(breaking.lilacBreakingProgress()*100)+"%");
                }
                blocks.add(new HudContent.Row(new ItemStack(state.getBlock().asItem()), null, state, lines, 24));
            }
        }
        CONTENT.put(HudModule.BLOCK_INDICATOR, new HudContent(blocks, false, false));
    }

    static HudContent potions(java.util.Collection<StatusEffectInstance> active,HudSettings settings) {
        List<StatusEffectInstance> effects = new ArrayList<>(active);
        effects.sort(Comparator.comparing(effect -> effect.getEffectType().getTranslationKey()));
        List<HudContent.Row> potions = new ArrayList<>();
        for (StatusEffectInstance effect : effects) {
            String name = Text.translatable(effect.getEffectType().getTranslationKey()).getString();
            if (settings.option(HudOption.EFFECT_LEVEL)) name += " " + level(effect.getAmplifier() + 1);
            List<String> lines = new ArrayList<>();
            if(settings.option(HudOption.POTION_NAME))lines.add(name);
            if (settings.option(HudOption.EFFECT_DURATION)) {
                long seconds = (effect.getDuration() + 19L) / 20;
                lines.add(effect.isInfinite() ? "∞" : settings.option(HudOption.SHORT_DURATION)
                        ? HudReadouts.playtime(seconds, false, true, true) : HudReadouts.duration(seconds, false));
            }
            boolean blink=settings.option(HudOption.POTION_BLINK) && !effect.isInfinite() && effect.getDuration()<=settings.value(ModuleValue.POTION_BLINK_SECONDS)*20 && effect.getDuration()/5%2==0;
            boolean durationOnly=!settings.option(HudOption.POTION_NAME) && !lines.isEmpty();
            potions.add(new HudContent.Row(ItemStack.EMPTY, blink?null:effect.getEffectType(), null, lines, 18,new HudContent.Decoration(null,false,settings.value(ModuleValue.POTION_DURATION_COLOR),settings.shadow,settings.shadow,0,durationOnly?lines.get(0).length():0,settings.value(ModuleValue.POTION_DURATION_COLOR))));
        }
        return new HudContent(potions, settings.mode == 1, true);
    }

    private static String level(int value) {
        String[] roman = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return value > 0 && value <= roman.length ? roman[value - 1] : Integer.toString(value);
    }

    static void armor(List<HudContent.Row> rows, ItemStack stack, HudSettings settings) {
        if (stack.isEmpty()) return;
        List<String> lines = new ArrayList<>();
        if (settings.option(HudOption.ARMOR_NAME)) lines.add(stack.getName().getString().replace('\n', ' '));
        if (settings.option(HudOption.ARMOR_DAMAGE) && stack.isDamageable()) {
            String value = HudReadouts.durability(stack.getMaxDamage(), stack.getDamage(), settings.mode == 1);
            if (settings.mode == 0 && !settings.option(HudOption.ARMOR_MAX)) value = value.substring(0, value.indexOf('/'));
            lines.add(value);
        }
        rows.add(new HudContent.Row(stack, null, null, lines, 16));
    }
}



