package dev.lilac.fabric;

import dev.lilac.core.*;
import java.nio.file.*;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.VertexSorter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.render.*;
import net.minecraft.client.texture.NativeImage;
import org.joml.Matrix4f;

/** Isolated screens only; never selects a game screen or sends game input. */
final class DetailScreenSmokeTest {
    static void run(MinecraftClient client,ClientConfig isolated,DrawContext draw)throws Exception {
        SettingsScreen moduleMenu=new SettingsScreen(isolated,Zoom.binding(),false);
        for(int[] size:new int[][]{{320,240},{480,320},{854,480}}) {
            for(HudModule module:HudModule.values()) {
                inspect(new ModuleOptionsScreen(null,isolated,module),client,draw,size);
                if(module.rendersHud()) {
                    HudScreen hud=new HudScreen(null,isolated,module);
                    inspect(hud,client,draw,size);hud.page(true);inspect(hud,client,draw,size);
                }
            }
            inspect(new ZoomScreen(null,isolated),client,draw,size);
            inspect(new BrightnessScreen(null,isolated),client,draw,size);
        }
        draw.draw();
        capture(new ZoomScreen(null,isolated),client,"lilac-detail-zoom.png");
        HudScreen appearance=new HudScreen(null,isolated,HudModule.FPS);appearance.init(client,854,480);appearance.page(true);
        capture(appearance,client,"lilac-detail-appearance.png");
        HudScreen potions=new HudScreen(null,isolated,HudModule.POTION_EFFECTS);potions.init(client,854,480);potions.page(true);
        capture(potions,client,"lilac-detail-potion-preview.png");
        capture(moduleMenu,client,"lilac-module-menu.png");
        capture(new HudColorScreen(null,isolated,HudModule.FPS,new HudStyleEdit(isolated,HudModule.FPS,net.minecraft.util.Util.getMeasuringTimeMs()),true),client,"lilac-color-picker.png");
        LilacClient.LOG.info("Lilac detail screen checks passed: all modules, HUD tabs, zoom and brightness at 320x240/480x320/854x480; two-column bounds and final scroll rows; offscreen PNGs saved");
    }
    private static void inspect(DetailScreen screen,MinecraftClient client,DrawContext draw,int[] size) {
        screen.init(client,size[0],size[1]);
        for(int row=0;row<=screen.detail.maximumRow;row++) {
            int expected=screen.detail.firstEntry(row);
            require(screen.firstEntry()==expected,"Complete row scrolling");
            for(var child:screen.children())if(child instanceof ClickableWidget w) {
                require(w.getX()>=screen.detail.panel.x && w.getX()+w.getWidth()<=screen.detail.panel.x+screen.detail.panel.width,"Widget horizontal bounds");
                require(w.getY()>=screen.detail.panel.y && w.getY()+w.getHeight()<=screen.detail.panel.bottom,"Widget vertical bounds");
            }
            screen.render(draw,-10000,-10000,0);
            screen.mouseScrolled(screen.detail.panel.x+20,screen.detail.contentTop+10,-1);
        }
        require(screen.firstEntry()==screen.detail.maximumRow*2,"Last row reachable");
        screen.removed();
    }
    private static void capture(Screen screen,MinecraftClient client,String name)throws Exception {
        int physicalWidth=client.getWindow().getFramebufferWidth(),physicalHeight=client.getWindow().getFramebufferHeight();
        int guiWidth=client.getWindow().getScaledWidth(),guiHeight=client.getWindow().getScaledHeight();
        var output=new SimpleFramebuffer(physicalWidth,physicalHeight,true,MinecraftClient.IS_SYSTEM_MAC);
        var consumers=VertexConsumerProvider.immediate(new BufferBuilder(4096));var draw=new DrawContext(client,consumers);
        float[] color=RenderSystem.getShaderColor().clone();RenderSystem.backupProjectionMatrix();RenderSystem.getModelViewStack().push();RenderSystem.getModelViewStack().loadIdentity();RenderSystem.applyModelViewMatrix();
        try {
            output.setClearColor(.04f,.04f,.04f,1);output.clear(MinecraftClient.IS_SYSTEM_MAC);output.beginWrite(true);
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0,guiWidth,guiHeight,0,-1000,1000),VertexSorter.BY_Z);RenderSystem.setShaderColor(1,1,1,1);
            screen.init(client,guiWidth,guiHeight);screen.render(draw,-10000,-10000,0);draw.draw();
            try(NativeImage pixels=new NativeImage(physicalWidth,physicalHeight,false)) {
                RenderSystem.bindTexture(output.getColorAttachment());pixels.loadFromTextureImage(0,false);pixels.mirrorVertically();
                Path path=Path.of("..","build","reports",name).toAbsolutePath().normalize();Files.createDirectories(path.getParent());pixels.writeTo(path);
            }
        } finally {
            screen.removed();output.endWrite();output.delete();RenderSystem.getModelViewStack().pop();RenderSystem.applyModelViewMatrix();RenderSystem.restoreProjectionMatrix();RenderSystem.setShaderColor(color[0],color[1],color[2],color[3]);client.getFramebuffer().beginWrite(true);
        }
    }
    private static void require(boolean valid,String message){if(!valid)throw new IllegalStateException(message);}
}
