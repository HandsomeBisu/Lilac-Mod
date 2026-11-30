package dev.lilac.fabric;
import dev.lilac.core.*;
import java.util.*;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.*;
import net.minecraft.registry.Registries;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.util.Util;
public final class TooltipFeatures {
 private static ClientConfig config;private static final TooltipWindow WINDOW=new TooltipWindow();private static long shown;private static boolean overflowing;private static String identity="";private static net.minecraft.client.gui.screen.Screen lastScreen;
 static void register(ClientConfig c){config=c;ScoreboardHud.config=c;ItemTooltipCallback.EVENT.register((stack,context,lines)->decorate(stack,lines,config.hud(HudModule.TOOLTIPS)));}
 static void decorate(net.minecraft.item.ItemStack stack,List<Text> lines,HudSettings s){if(!s.enabled)return;
 if(s.option(HudOption.TIP_ENCHANT)){Set<String> enchants=new HashSet<>();EnchantmentHelper.get(stack).forEach((enchantment,level)->enchants.add(enchantment.getName(level).getString()));for(int i=1;i<lines.size();i++)if(enchants.contains(lines.get(i).getString()))lines.set(i,lines.get(i).copy().styled(style->style.withColor(s.value(ModuleValue.TIP_ENCHANT_COLOR))));}
 if(s.option(HudOption.TIP_DAMAGE)&&stack.isDamageable()){int remaining=stack.getMaxDamage()-stack.getDamage();lines.add(Text.literal("내구도: "+remaining+" / "+stack.getMaxDamage()+" ("+Math.round(remaining*100f/stack.getMaxDamage())+"%)").styled(style->style.withColor(s.value(ModuleValue.TIP_COLOR))));}
 if(s.option(HudOption.TIP_COUNT))lines.add(Text.literal("개수: "+stack.getCount()));String id=Registries.ITEM.getId(stack.getItem()).toString();if(s.option(HudOption.TIP_ID)&&lines.stream().noneMatch(t->t.getString().equals(id)))lines.add(Text.literal(id).formatted(net.minecraft.util.Formatting.DARK_GRAY));
 }
 public static boolean scoreboardEnabled(){return ScoreboardHud.enabled();}
 public static List<OrderedText> viewport(List<OrderedText> lines){var c=MinecraftClient.getInstance();if(config==null||!config.hud(HudModule.TOOLTIPS).enabled||!config.hud(HudModule.TOOLTIPS).option(HudOption.TIP_SCROLL)||c.currentScreen==null)return lines;int limit=Math.max(2,(c.getWindow().getScaledHeight()-24)/10-1);overflowing=lines.size()>limit;shown=Util.getMeasuringTimeMs();if(lastScreen!=c.currentScreen){lastScreen=c.currentScreen;identity="";WINDOW.update("",0,1);}StringBuilder key=new StringBuilder();for(OrderedText line:lines){line.accept((i,style,cp)->{key.appendCodePoint(cp);return true;});key.append('\n');}if(!key.toString().equals(identity)){identity=key.toString();}WINDOW.update(identity,lines.size(),limit);if(!overflowing)return lines;var visible=new ArrayList<>(lines.subList(WINDOW.first(),WINDOW.end()));visible.add(Text.literal((WINDOW.first()+1)+"–"+WINDOW.end()+" / "+lines.size()+" ↕").formatted(net.minecraft.util.Formatting.GRAY).asOrderedText());return visible;}
 public static boolean scroll(double delta){if(config==null||!config.hud(HudModule.TOOLTIPS).enabled||!config.hud(HudModule.TOOLTIPS).option(HudOption.TIP_SCROLL)||!overflowing||Util.getMeasuringTimeMs()-shown>100||MinecraftClient.getInstance().currentScreen==null||MinecraftClient.getInstance().currentScreen!=lastScreen)return false;WINDOW.scroll(delta);return delta!=0;}
}



