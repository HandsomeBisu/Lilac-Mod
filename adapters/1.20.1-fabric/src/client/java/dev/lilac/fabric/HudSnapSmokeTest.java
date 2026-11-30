package dev.lilac.fabric;

import dev.lilac.core.*;
import dev.lilac.ui.HudSnapLayout;
import java.nio.file.*;
import java.util.Arrays;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Mouse callbacks target an isolated, undisplayed editor; never the actual game screen. */
final class HudSnapSmokeTest {
    static void run(MinecraftClient client,ClientConfig config,Path file,DrawContext draw)throws Exception {
        int sw=client.getWindow().getScaledWidth(),sh=client.getWindow().getScaledHeight();
        config.setHud(HudModule.FPS,HudModule.FPS.defaults().placed(new HudPlacement(40,60,100)));
        config.setHud(HudModule.PING,HudModule.PING.defaults().enabled(true).placed(new HudPlacement(160,60,100)));
        HudBox first=HudBox.editor(client,HudModule.FPS,config.hud(HudModule.FPS)),other=HudBox.editor(client,HudModule.PING,config.hud(HudModule.PING));
        HudPlacement fixed=config.hud(HudModule.PING).placement;
        HudPlacement initial=config.hud(HudModule.FPS).placement;byte[] before=Files.readAllBytes(file);
        HudMenu editor=new HudMenu(config,Zoom.binding(),false);editor.init(client,sw,sh);
        double grabX=first.width/2.0,grabY=first.height/2.0;
        require(editor.mouseClicked(first.x+grabX,first.y+grabY,0),"Select isolated HUD");
        double targetX=other.x-first.width-HudSnapLayout.GAP+3+grabX,targetY=other.y+2+grabY;
        editor.mouseDragged(targetX,targetY,0,0,0);editor.render(draw,-10000,-10000,0);
        require(config.hud(HudModule.FPS).placement==initial && Arrays.equals(before,Files.readAllBytes(file)),"Drag does not save intermediate placement");
        editor.mouseReleased(targetX,targetY,0);
        ClientConfig restored=ClientConfig.load(file);HudBox snapped=HudBox.editor(client,HudModule.FPS,restored.hud(HudModule.FPS));
        require(snapped.x+snapped.width+HudSnapLayout.GAP==other.x && snapped.y==other.y,"Editor move saves snapped adjacency and alignment");
        require(config.hud(HudModule.PING).placement==fixed,"Stationary HUD is not displaced");
        require(editor.mouseClicked(snapped.x+snapped.width-1,snapped.y+snapped.height-1,0),"Select isolated resize handle");
        editor.mouseDragged(snapped.x+snapped.width+60,snapped.y+snapped.height+60,0,60,60);
        editor.mouseReleased(snapped.x+snapped.width+60,snapped.y+snapped.height+60,0);
        restored=ClientConfig.load(file);HudBox limited=HudBox.editor(client,HudModule.FPS,restored.hud(HudModule.FPS));
        require(limited.x+limited.width+HudSnapLayout.GAP<=other.x && restored.hud(HudModule.FPS).placement.percent<=100,"Editor resize cannot grow into adjacent HUD");
        require(limited.x==snapped.x && limited.y==snapped.y,"Opposite resize corner remains stationary");
        editor.removed();
        LilacClient.LOG.info("Lilac HUD snap editor checks passed: isolated drag/resize callbacks, snapped placement persistence, no intermediate writes and stationary neighbor preservation");
    }
    private static void require(boolean valid,String message){if(!valid)throw new IllegalStateException(message);}
}
