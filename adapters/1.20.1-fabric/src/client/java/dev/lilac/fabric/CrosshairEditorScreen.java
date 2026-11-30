package dev.lilac.fabric;

import dev.lilac.core.*;
import dev.lilac.ui.SettingsLayout;
import java.io.IOException;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

/** Shared live ModuleEdit preserves the two independent original 15x15 designs. */
final class CrosshairEditorScreen extends Screen implements HudStylePreviewScreen {
    private final Screen parent;
    private final ModuleEdit edit;
    private boolean reachable,painting,paintValue,failed;
    private int left,top,w,h,cell,gx,gy,lastX,lastY;
    CrosshairEditorScreen(Screen parent,ModuleEdit edit,boolean reachable){super(Text.translatable("lilac.crosshair.draw"));this.parent=parent;this.edit=edit;this.reachable=reachable;}
    @Override protected void init(){
        textRenderer=LilacFonts.renderer();w=Math.min(360,width-20);cell=Math.max(4,Math.min(12,(height-96)/15));h=cell*15+82;left=(width-w)/2;top=Math.max(4,(height-h)/2);gx=left+12;gy=top+38;
        button(left+8,top+6,22,Text.literal("‹"),this::close);
        button(left+w-82,top+6,74,Text.translatable("lilac.crosshair.clear"),()->change(CrosshairPattern.EMPTY));
        int side=gx+cell*15+12,cw=left+w-12-side;
        button(side,gy,cw,Text.translatable(reachable?"lilac.crosshair.target":"lilac.crosshair.normal"),()->{reachable=!reachable;clearAndInit();});
        button(left+12,top+h-31,w-24,Text.translatable("gui.done"),this::close);
    }
    private void button(int x,int y,int width,Text label,Runnable action){addDrawableChild(new LilacWidgets.Button(x,y,width,20,label,false,b->action.run()));}
    private void change(CrosshairPattern pattern){edit.change(edit.target().pattern(reachable,pattern).value(reachable?ModuleValue.CROSS_TARGET_TYPE:ModuleValue.CROSS_TYPE,5),Util.getMeasuringTimeMs());failed=false;}
    private void save(){try{edit.save();failed=false;}catch(IOException e){failed=true;LilacClient.LOG.error("Could not save crosshair design",e);}}
    private boolean inside(double x,double y){return x>=gx&&x<gx+15*cell&&y>=gy&&y<gy+15*cell;}
    private void paint(double x,double y){int px=Math.max(0,Math.min(14,(int)((x-gx)/cell))),py=Math.max(0,Math.min(14,(int)((y-gy)/cell)));change(edit.target().pattern(reachable).line(lastX,lastY,px,py,paintValue));lastX=px;lastY=py;}
    @Override public boolean mouseClicked(double x,double y,int button){
        if(inside(x,y)&&(button==0||button==1)){lastX=(int)((x-gx)/cell);lastY=(int)((y-gy)/cell);paintValue=button==0&&!edit.target().pattern(reachable).pixel(lastX,lastY);painting=true;paint(x,y);return true;}
        return super.mouseClicked(x,y,button);
    }
    @Override public boolean mouseDragged(double x,double y,int b,double dx,double dy){if(painting){if(inside(x,y))paint(x,y);return true;}return super.mouseDragged(x,y,b,dx,dy);}
    @Override public boolean mouseReleased(double x,double y,int b){if(painting){painting=false;save();return true;}return super.mouseReleased(x,y,b);}
    @Override public boolean shouldPause(){return false;}
    @Override public HudModule previewModule(){return HudModule.CROSSHAIR;}
    @Override public void updateHudPreview(){edit.preview();}
    @Override public void finishHudPreview(){save();edit.clear();}
    @Override public void removed(){finishHudPreview();}
    @Override public void close(){save();client.setScreen(parent);}
    @Override public void tick(){if(!failed&&edit.ready(Util.getMeasuringTimeMs()))save();}
    @Override public void render(DrawContext draw,int mx,int my,float delta){
        edit.preview();draw.fill(0,0,width,height,0x99100D17);LilacWidgets.surface(draw,left,top,w,h,0xF015121B);draw.drawText(textRenderer,title,left+37,top+13,SettingsLayout.TEXT,false);
        CrosshairPattern pattern=edit.target().pattern(reachable);int rgb=0xFF000000|edit.target().value(ModuleValue.CROSS_COLOR);
        for(int y=0;y<15;y++)for(int x=0;x<15;x++){int color=pattern.pixel(x,y)?rgb:(x+y)%2==0?0xFF332D3D:0xFF25212E;draw.fill(gx+x*cell,gy+y*cell,gx+(x+1)*cell-1,gy+(y+1)*cell-1,color);}
        int side=gx+15*cell+12,cw=left+w-12-side,sy=gy+36,sh=Math.max(36,Math.min(cw,15*cell-42));LilacWidgets.surface(draw,side,sy,cw,sh,0xFF27232D);
        HudSettings preview=edit.target().value(reachable?ModuleValue.CROSS_TARGET_TYPE:ModuleValue.CROSS_TYPE,5).option(HudOption.CROSS_TARGET_SHAPE,reachable);
        float scale=Math.min(3,Math.max(4,sh-8)/(float)Math.max(15,preview.value(ModuleValue.CROSS_SIZE)*3+preview.value(ModuleValue.CROSS_BORDER)*2));
        draw.draw();draw.enableScissor(side,sy,side+cw,sy+sh);LilacCrosshair.preview(draw,preview,side+cw/2f,sy+sh/2f,scale,reachable);draw.disableScissor();
        if(failed)draw.drawText(textRenderer,Text.translatable("lilac.save_failed"),left+12,top+h-43,0xFFFFB6B6,false);
        super.render(draw,mx,my,delta);
    }
}
