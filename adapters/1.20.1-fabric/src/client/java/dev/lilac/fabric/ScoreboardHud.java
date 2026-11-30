package dev.lilac.fabric;
import dev.lilac.core.*;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.scoreboard.*;
import net.minecraft.text.Text;
final class ScoreboardHud {
 static ClientConfig config;
 static boolean enabled(){return config!=null&&config.hud(HudModule.SCOREBOARD).enabled;}
 static HudContent content(){var c=MinecraftClient.getInstance();if(c.world==null||c.player==null)return HudContent.text("");var board=c.world.getScoreboard();ScoreboardObjective objective=null;var team=board.getPlayerTeam(c.player.getEntityName());if(team!=null&&team.getColor().getColorIndex()>=0)objective=board.getObjectiveForSlot(3+team.getColor().getColorIndex());if(objective==null)objective=board.getObjectiveForSlot(1);return objective==null?HudContent.text(""):content(board,objective,config.hud(HudModule.SCOREBOARD));}
 static HudContent content(Scoreboard board,ScoreboardObjective objective,HudSettings s){List<HudContent.Row> rows=new ArrayList<>();add(rows,objective.getDisplayName(),s);var scores=new ArrayList<>(board.getAllPlayerScores(objective));scores.removeIf(score->score.getPlayerName().startsWith("#"));scores.sort(ScoreboardPlayerScore.COMPARATOR);if(scores.size()>15)scores=new ArrayList<>(scores.subList(scores.size()-15,scores.size()));for(var score:scores){Text label=Team.decorateName(board.getPlayerTeam(score.getPlayerName()),Text.literal(score.getPlayerName()));if(s.option(HudOption.SCORE_NUMBERS))label=label.copy().append(Text.literal("  "+score.getScore()).formatted(net.minecraft.util.Formatting.RED));add(rows,label,s);}return new HudContent(rows,false,false);}
 static void add(List<HudContent.Row> rows,Text text,HudSettings s){rows.add(new HudContent.Row(net.minecraft.item.ItemStack.EMPTY,null,null,List.of(text.getString()),0,null,s.option(HudOption.SCORE_FORMAT)?text.copy():null));}
}
