package dev.lilac.ui;

import java.util.*;

/** Editor placement in scaled GUI coordinates; never moves the stationary HUDs. */
public final class HudSnapLayout {
    public static final int GAP=4, MAGNET=6;
    private HudSnapLayout(){}
    public static final class Rect {
        public final int x,y,width,height;
        public Rect(int x,int y,int width,int height){this.x=x;this.y=y;this.width=width;this.height=height;}
        public int right(){return x+width;}
        public int bottom(){return y+height;}
    }
    public static final class Result {
        public final Rect bounds;
        public final boolean valid;
        public final int percent;
        private Result(Rect bounds,boolean valid,int percent){this.bounds=bounds;this.valid=valid;this.percent=percent;}
    }
    public static boolean clear(Rect box,int screenWidth,int screenHeight,List<Rect> others) {
        if(box.width<=0 || box.height<=0 || box.x<0 || box.y<0 || box.right()>screenWidth || box.bottom()>screenHeight)return false;
        for(Rect other:others)if(other.width>0 && other.height>0 && box.x<other.right()+GAP && box.right()+GAP>other.x && box.y<other.bottom()+GAP && box.bottom()+GAP>other.y)return false;
        return true;
    }
    public static Result move(int x,int y,int w,int h,int screenWidth,int screenHeight,List<Rect> others) {
        int maxX=screenWidth-w,maxY=screenHeight-h;
        Rect wanted=new Rect(clamp(x,maxX),clamp(y,maxY),w,h);
        if(maxX<0 || maxY<0 || w<=0 || h<=0)return new Result(wanted,false,0);
        Set<Integer> magnetX=new TreeSet<Integer>(),magnetY=new TreeSet<Integer>();
        for(Rect other:others) {
            if(other.width<=0 || other.height<=0)continue;
            int left=other.x-w-GAP,right=other.right()+GAP,top=other.y-h-GAP,bottom=other.bottom()+GAP;
            boolean beside=near(wanted.x,left)||near(wanted.x,right),above=near(wanted.y,top)||near(wanted.y,bottom);
            if(axisNear(wanted.y,h,other.y,other.height)) {addNear(magnetX,left,wanted.x,maxX);addNear(magnetX,right,wanted.x,maxX);}
            if(axisNear(wanted.x,w,other.x,other.width)) {addNear(magnetY,top,wanted.y,maxY);addNear(magnetY,bottom,wanted.y,maxY);}
            if(above) {addNear(magnetX,other.x,wanted.x,maxX);addNear(magnetX,other.right()-w,wanted.x,maxX);addNear(magnetX,other.x+(other.width-w)/2,wanted.x,maxX);}
            if(beside) {addNear(magnetY,other.y,wanted.y,maxY);addNear(magnetY,other.bottom()-h,wanted.y,maxY);addNear(magnetY,other.y+(other.height-h)/2,wanted.y,maxY);}
        }
        Set<Integer> xs=new TreeSet<Integer>(magnetX),ys=new TreeSet<Integer>(magnetY);xs.add(wanted.x);ys.add(wanted.y);
        Rect best=null;int bestAxes=-1;long bestDistance=Long.MAX_VALUE;
        for(int px:xs)for(int py:ys) {
            Rect candidate=new Rect(px,py,w,h);if(!clear(candidate,screenWidth,screenHeight,others))continue;
            int axes=(magnetX.contains(px)?1:0)+(magnetY.contains(py)?1:0);long distance=distance(candidate,wanted);
            if(axes>bestAxes || axes==bestAxes && distance<bestDistance){best=candidate;bestAxes=axes;bestDistance=distance;}
        }
        if(best!=null)return new Result(best,true,0);
        // A nearest free position lies on an obstacle/screen boundary or a requested axis.
        xs.add(0);xs.add(maxX);ys.add(0);ys.add(maxY);
        for(Rect other:others)if(other.width>0 && other.height>0) {
            addBounded(xs,other.x-w-GAP,maxX);addBounded(xs,other.right()+GAP,maxX);
            addBounded(ys,other.y-h-GAP,maxY);addBounded(ys,other.bottom()+GAP,maxY);
        }
        for(int px:xs)for(int py:ys) {
            Rect candidate=new Rect(px,py,w,h);long distance=distance(candidate,wanted);
            if(distance<bestDistance && clear(candidate,screenWidth,screenHeight,others)){best=candidate;bestDistance=distance;}
        }
        return new Result(best==null?wanted:best,best!=null,0);
    }
    /** Clamp growth at the first available scale, preserving the opposite corner exactly. */
    public static Result resize(Rect start,int baseWidth,int baseHeight,int desiredPercent,boolean west,boolean north,int screenWidth,int screenHeight,List<Rect> others) {
        if(baseWidth<=0 || baseHeight<=0)return new Result(start,false,desiredPercent);
        int pivotX=west?start.right():start.x,pivotY=north?start.bottom():start.y;
        for(int percent=Math.max(50,Math.min(200,desiredPercent));percent>=50;percent--) {
            float scale=Math.min(percent/100f,Math.min(screenWidth/(float)baseWidth,screenHeight/(float)baseHeight));
            int w=(int)Math.ceil(baseWidth*scale),h=(int)Math.ceil(baseHeight*scale);
            Rect candidate=new Rect(pivotX-(west?w:0),pivotY-(north?h:0),w,h);
            if(clear(candidate,screenWidth,screenHeight,others))return new Result(candidate,true,percent);
        }
        return new Result(start,false,desiredPercent);
    }
    private static boolean near(int a,int b){return Math.abs((long)a-b)<=MAGNET;}
    private static boolean axisNear(int a,int size,int b,int otherSize){return a<=b+otherSize+MAGNET && a+size+MAGNET>=b;}
    private static void addNear(Set<Integer> values,int position,int desired,int maximum){if(near(position,desired))addBounded(values,position,maximum);}
    private static void addBounded(Set<Integer> values,int position,int maximum){if(position>=0 && position<=maximum)values.add(position);}
    private static int clamp(int value,int maximum){return Math.max(0,Math.min(value,maximum));}
    private static long distance(Rect a,Rect b){long dx=(long)a.x-b.x,dy=(long)a.y-b.y;return dx*dx+dy*dy;}
}
