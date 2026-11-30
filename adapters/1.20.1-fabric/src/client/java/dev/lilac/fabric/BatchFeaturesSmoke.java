package dev.lilac.fabric;
import dev.lilac.core.*;import java.util.*;
import net.minecraft.client.MinecraftClient;import net.minecraft.client.gui.DrawContext;import net.minecraft.text.Text;import net.minecraft.util.Formatting;import net.minecraft.scoreboard.*;import net.minecraft.item.*;import net.minecraft.enchantment.Enchantments;
final class BatchFeaturesSmoke {
 static void run(MinecraftClient client,DrawContext draw,ClientConfig isolated)throws Exception{
  Class.forName(net.minecraft.client.gui.hud.InGameHud.class.getName());
  Scoreboard board=new Scoreboard();var objective=board.addObjective("lilac-test",ScoreboardCriterion.DUMMY,Text.literal("Demo").formatted(Formatting.GOLD),ScoreboardCriterion.RenderType.INTEGER);
  for(int i=0;i<20;i++)board.getPlayerScore("Player"+i,objective).setScore(i);board.getPlayerScore("#hidden",objective).setScore(99);
  HudSettings settings=HudModule.SCOREBOARD.defaults();var content=ScoreboardHud.content(board,objective,settings);
  require(content.rows.size()==16 && !content.text().contains("#hidden"),"15 visible scores and hidden entries excluded");
  require(content.rows.get(0).formatted().getStyle().getColor().getRgb()==0xFFAA00,"Server text style preserved");
  require(ScoreboardHud.content(board,objective,settings.option(HudOption.SCORE_FORMAT,false)).rows.get(0).formatted()==null,"Custom text color override");
  new HudBox(client,settings,content).drawAt(draw,-10000,-10000,1);
  ItemStack sword=new ItemStack(Items.DIAMOND_SWORD);sword.setDamage(100);sword.addEnchantment(Enchantments.SHARPNESS,5);
  List<Text> lines=new ArrayList<>();lines.add(sword.getName());lines.add(Enchantments.SHARPNESS.getName(5));
  TooltipFeatures.decorate(sword,lines,HudModule.TOOLTIPS.defaults().enabled(true).option(HudOption.TIP_ID,true));
  require(lines.stream().anyMatch(t->t.getString().equals("minecraft:diamond_sword")) && lines.stream().anyMatch(t->t.getString().contains("%")),"Durability percentage and registry ID");
  require(lines.get(1).getStyle().getColor()!=null,"Enchantment color");
  int count=lines.size();TooltipFeatures.decorate(sword,lines,HudModule.TOOLTIPS.defaults());require(lines.size()==count,"Disabled tooltips leave content intact");
  PresetScreen screen=new PresetScreen(null,isolated);screen.init(client,480,320);screen.render(draw,-10000,-10000,0);screen.removed();
  LilacClient.LOG.info("Lilac new feature checks passed: scoreboard limit/filter/style, tooltip durability/enchantment/ID and preset UI render");
 }
 private static void require(boolean b,String message){if(!b)throw new IllegalStateException(message);}
}
