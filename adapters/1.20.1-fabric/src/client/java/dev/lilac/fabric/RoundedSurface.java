package dev.lilac.fabric;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;

/** Batched rounded geometry with a one-physical-pixel alpha fringe; text is never blurred. */
final class RoundedSurface {
    private static final int STEPS=12, POINTS=(STEPS+1)*4;
    private static final float[] COS=new float[POINTS],SIN=new float[POINTS];
    static {
        for(int corner=0;corner<4;corner++)for(int step=0;step<=STEPS;step++) {
            double angle=Math.PI+corner*Math.PI/2+step*Math.PI/2/STEPS;
            int i=corner*(STEPS+1)+step;COS[i]=(float)Math.cos(angle);SIN[i]=(float)Math.sin(angle);
        }
    }
    private RoundedSurface(){}
    static void fill(DrawContext draw,float x,float y,float width,float height,float radius,int color) {
        if(width<=0 || height<=0 || color>>>24==0)return;
        float r=Math.max(0,Math.min(radius,Math.min(width,height)/2));
        if(r==0){draw.fill((int)x,(int)y,(int)(x+width),(int)(y+height),color);return;}
        Matrix4f matrix=draw.getMatrices().peek().getPositionMatrix();
        float sx=(float)Math.hypot(matrix.m00(),matrix.m01()),sy=(float)Math.hypot(matrix.m10(),matrix.m11());
        double density=MinecraftClient.getInstance().getWindow().getScaleFactor()*Math.max(.01,Math.min(sx,sy));
        float fringe=Math.min(r,(float)(1/density)),inner=r-fringe;
        VertexConsumer vertices=draw.getVertexConsumers().getBuffer(RenderLayer.getGui());
        float middleX=x+width/2,middleY=y+height/2;
        int transparent=color&0xFFFFFF;
        for(int i=0;i<POINTS;i++) {
            int next=(i+1)%POINTS,corner=i/(STEPS+1),nextCorner=next/(STEPS+1);
            float cx=x+(corner==0||corner==3?r:width-r),cy=y+(corner<2?r:height-r);
            float nx=x+(nextCorner==0||nextCorner==3?r:width-r),ny=y+(nextCorner<2?r:height-r);
            float ax=cx+COS[i]*inner,ay=cy+SIN[i]*inner,bx=nx+COS[next]*inner,by=ny+SIN[next]*inner;
            // Degenerate quad is a triangle; all geometry shares Minecraft's existing GUI batch.
            vertex(vertices,matrix,middleX,middleY,color);vertex(vertices,matrix,bx,by,color);
            vertex(vertices,matrix,ax,ay,color);vertex(vertices,matrix,middleX,middleY,color);
            vertex(vertices,matrix,cx+COS[i]*r,cy+SIN[i]*r,transparent);vertex(vertices,matrix,ax,ay,color);
            vertex(vertices,matrix,bx,by,color);vertex(vertices,matrix,nx+COS[next]*r,ny+SIN[next]*r,transparent);
        }
    }
    private static void vertex(VertexConsumer vertices,Matrix4f matrix,float x,float y,int color) {
        vertices.vertex(matrix,x,y,0).color(color>>16&255,color>>8&255,color&255,color>>>24).next();
    }
}
