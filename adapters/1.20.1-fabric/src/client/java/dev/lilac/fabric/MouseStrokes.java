package dev.lilac.fabric;

import dev.lilac.core.*;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.Util;

public final class MouseStrokes {
    private static ClientConfig config;
    private static Object world;
    private static final MouseStrokeState STATE=new MouseStrokeState();
    static void register(ClientConfig c){config=c;}
    public static void input(double dx,double dy){
        var c=MinecraftClient.getInstance();if(config==null||c.player==null||c.currentScreen!=null||!c.isWindowFocused())return;
        HudSettings s=config.hud(HudModule.MOUSE_STROKES);if(!s.enabled)return;
        STATE.input(dx,dy,s.value(ModuleValue.MOUSE_SENSITIVITY)/100.0,s.value(ModuleValue.MOUSE_WIDTH),s.value(ModuleValue.MOUSE_HEIGHT),Util.getMeasuringTimeMs());
    }
    static void tick(MinecraftClient c){if(config==null)return;if(world!=c.world||!config.hud(HudModule.MOUSE_STROKES).enabled){world=c.world;STATE.reset();}STATE.tick(Util.getMeasuringTimeMs());}
    static HudContent content(HudSettings s){return HudContent.keys(List.of(new HudContent.Cell("mouse_strokes","",0,0,s.value(ModuleValue.MOUSE_WIDTH),s.value(ModuleValue.MOUSE_HEIGHT))));}
    static void draw(DrawContext draw,HudSettings s,int x,int y,int width,int height){
        int color=s.style.textArgb(),top=height*2/3;draw.getMatrices().push();draw.getMatrices().translate(x,y,0);
        try{
            if(s.background)for(int row=0;row<height;row++){
                int start=row<top?0:(int)Math.floor((row-top)*width/4.0/(height-top));draw.fill(start,row,width,row+1,s.style.backgroundArgb());
            }
            line(draw,0,0,width,0,color);line(draw,width,0,width,height,color);line(draw,width,height,width/4f,height,color);line(draw,width/4f,height,0,top,color);line(draw,0,top,0,0,color);
            double cx=width/2.0,cy=height/2.0;quad(draw,cx-.5,cy-.5,cx+.5,cy+.5,color);
            long now=Util.getMeasuringTimeMs();double dx=Math.max(-cx+7,Math.min(cx-7,STATE.x(now))),dy=Math.max(-cy+7,Math.min(cy-7,STATE.y(now)));
            for(int i=0;i<40;i++){double a=i*Math.PI/20,b=(i+1)*Math.PI/20;var v=draw.getVertexConsumers().getBuffer(OverlayLayers.guiLayer(false,false));
                vertex(draw,v,cx+dx+Math.cos(a)*2.5,cy+dy+Math.sin(a)*2.5,color);vertex(draw,v,cx+dx+Math.cos(a),cy+dy+Math.sin(a),color);
                vertex(draw,v,cx+dx+Math.cos(b),cy+dy+Math.sin(b),color);vertex(draw,v,cx+dx+Math.cos(b)*2.5,cy+dy+Math.sin(b)*2.5,color);
            }
        }finally{draw.getMatrices().pop();}
    }
    private static void line(DrawContext d,double x,double y,double X,double Y,int color){
        double length=Math.hypot(X-x,Y-y),nx=-(Y-y)/length*.5,ny=(X-x)/length*.5;var v=d.getVertexConsumers().getBuffer(OverlayLayers.guiLayer(false,false));
        vertex(d,v,x+nx,y+ny,color);vertex(d,v,X+nx,Y+ny,color);vertex(d,v,X-nx,Y-ny,color);vertex(d,v,x-nx,y-ny,color);
    }
    private static void quad(DrawContext d,double x,double y,double X,double Y,int color){var v=d.getVertexConsumers().getBuffer(OverlayLayers.guiLayer(false,false));vertex(d,v,x,y,color);vertex(d,v,x,Y,color);vertex(d,v,X,Y,color);vertex(d,v,X,y,color);}
    private static void vertex(DrawContext d,VertexConsumer v,double x,double y,int color){v.vertex(d.getMatrices().peek().getPositionMatrix(),(float)x,(float)y,0).color(color>>16&255,color>>8&255,color&255,color>>>24).next();}
}
