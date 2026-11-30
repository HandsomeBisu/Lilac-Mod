package dev.lilac.fabric;

import dev.lilac.core.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.util.Util;

/** Regression checks with isolated settings and render snapshots, without game input. */
final class HudPreviewSmokeTest {
    static void run(MinecraftClient client,ClientConfig config,Path file,DrawContext draw)throws Exception {
        byte[] stored=Files.exists(file)?Files.readAllBytes(file):null;
        var values=new EnumMap<HudModule,HudSettings>(HudModule.class);
        HudContent empty=HudContent.text("");
        require(!HudPreviewContent.editing(null) && !HudPreviewContent.editing(new ChatScreen("")),"No previews in gameplay or chat");
        require(HudPreviewContent.editing(new HudMenu(config,Zoom.binding(),false)),"HUD editor preview scope");
        require(HudPreviewContent.editing(new SettingsScreen(config,Zoom.binding(),false)),"Module list preview scope");
        for(HudModule module:HudModule.values()) {
            HudSettings settings=config.hud(module);values.put(module,settings);
            HudContent original=RichHudValues.content(module);
            require(HudPreviewContent.resolve(module,settings,empty,false)==empty || !module.rendersHud(),"Normal empty snapshot remains empty");
            HudContent preview=HudPreviewContent.resolve(module,settings,empty,true);
            HudBox box=new HudBox(client,settings,preview);
            if(module.rendersHud()) {
                require(!preview.isEmpty() && !box.empty && box.width>0 && box.height>0,"Editor sample has visible, draggable bounds: "+module);
                require(!HudBox.editor(client,module,settings).empty,"Editor factory fallback: "+module);
                box.drawAt(draw,-10000,-10000,1);
                require(!box.placed(settings.placed(new HudPlacement(20,30,150))).empty,"Sample remains present during placement/size changes");
                HudScreen details=new HudScreen(null,config,module);
                require(HudPreviewContent.visible(details,module,false),"Editing a disabled module previews without activation");
                require(!HudPreviewContent.visible(null,module,false),"Disabled module stays hidden in normal gameplay");
            } else require(box.empty,"World effects do not acquire fake movable HUDs");
            HudContent after=RichHudValues.content(module);
            require(original==after || original.isEmpty() && after.isEmpty(),"Preview cannot populate the live tick cache");
        }
        long now=Util.getMeasuringTimeMs();
        HudContent fading=HudContent.text("SH 5 UNB 3").fading(now-3000,15,true);
        require(fading.opacity(now)==0,"Normal metadata fade fixture");
        require(HudPreviewContent.resolve(HudModule.ITEM_INFO,HudModule.ITEM_INFO.defaults(),fading,false)==fading,"Normal fade preserved");
        var edited=HudPreviewContent.resolve(HudModule.ITEM_INFO,HudModule.ITEM_INFO.defaults(),fading,true);
        require(edited.opacity(now)==1 && edited.text().equals(fading.text()),"Editor restores actual expired content without replacing it");
        HudContent live=HudContent.text("real target");
        require(HudPreviewContent.resolve(HudModule.BLOCK_INDICATOR,HudModule.BLOCK_INDICATOR.defaults(),live,true).text().equals("real target"),"Actual content preferred to sample");
        var potion=HudPreviewContent.resolve(HudModule.POTION_EFFECTS,HudModule.POTION_EFFECTS.defaults().option(HudOption.POTION_NAME,false),empty,true);
        require(potion.rows.get(0).lines().size()==1 && potion.rows.get(0).effect()!=null,"Potion preview uses real option formatter and icon");
        var block=HudPreviewContent.resolve(HudModule.BLOCK_INDICATOR,HudModule.BLOCK_INDICATOR.defaults().option(HudOption.BLOCK_ID,false),empty,true);
        require(!block.rows.get(0).lines().contains("minecraft:grass_block") && block.rows.get(0).icon(),"Block preview respects identifier toggle independently of progress");
        for(HudModule module:HudModule.values())require(config.hud(module)==values.get(module),"Preview leaves all module settings unchanged");
        require(stored==null?!Files.exists(file):Arrays.equals(stored,Files.readAllBytes(file)),"Preview writes no sample data or enable flags");
        LilacClient.LOG.info("Lilac conditional HUD preview checks passed: all HUD sample bounds, placement snapshots, real content preference, gameplay/chat isolation, fade restoration and no config/cache mutation");
    }
    private static void require(boolean valid,String message){if(!valid)throw new IllegalStateException(message);}
}
