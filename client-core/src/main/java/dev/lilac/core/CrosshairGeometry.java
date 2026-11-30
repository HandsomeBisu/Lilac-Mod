package dev.lilac.core;

import java.util.*;

/** Version-neutral dimensions from reference ytw/kca/npw/phl/bxy. Coordinates are centered. */
public final class CrosshairGeometry {
    private CrosshairGeometry(){}
    public static int invertedBlendColor(int color){int a=color>>>24;return a<<24|((color>>16&255)*a/255)<<16|((color>>8&255)*a/255)<<8|(color&255)*a/255;}
    public static final class Rect {
        public final double x,y,width,height;
        public Rect(double x,double y,double width,double height){this.x=x;this.y=y;this.width=width;this.height=height;}
    }
    private static void add(List<Rect> out,double x,double y,double w,double h){if(w>0&&h>0)out.add(new Rect(x,y,w,h));}
    public static double ringRadius(int size,double gap,int thickness){return Math.max((size*3.0-3)/4+(gap-3),1)+thickness/2.0;}
    public static List<Rect> rectangles(int type,int size,double gap,int thickness,CrosshairPattern pattern){
        List<Rect> out=new ArrayList<>();double w=thickness,l=(size*3.0-6)/2,g=gap/2;
        if(type==3){double side=(size*3.0-3)/4;add(out,-side/2,-side/2,side,side);}
        else if(type==5){double unit=size/5.0;for(int y=0;y<15;y++)for(int x=0;x<15;x++)if(pattern.pixel(x,y))add(out,(x-7.5)*unit,(y-7.5)*unit,unit,unit);}
        else if(type==0||type==1||type==6){
            if(type!=6){add(out,-w/2,-g-l,w,l);add(out,-g-l,-w/2,l,w);}
            add(out,g,-w/2,l,w);add(out,-w/2,g,w,l);
            if(type==1){double offset=g+l-1,leg=l-1;
                add(out,-offset,-offset,leg,w);add(out,-offset,-offset+w,w,leg-w);
                add(out,offset-leg,-offset,leg,w);add(out,offset-w,-offset+w,w,leg-w);
                add(out,-offset,offset-w,leg,w);add(out,-offset,offset-leg,w,leg-w);
                add(out,offset-leg,offset-w,leg,w);add(out,offset-w,offset-leg,w,leg-w);
            }
        }
        return Collections.unmodifiableList(out);
    }
    public static boolean visible(boolean restricted,boolean spectator,boolean menuTarget,boolean hideThird,boolean third,boolean noTarget,boolean missing,boolean keepTool,boolean tool){
        return !(restricted&&spectator&&!menuTarget) && !(hideThird&&third) && !(noTarget&&missing&&!(keepTool&&tool));
    }
    public static boolean dot(boolean enabled,boolean using,boolean ranged,boolean tool,boolean missing,boolean unsuitable,boolean crit,boolean entity,boolean hideUnsuitable,boolean hideNoCrit){
        if(!enabled)return false;if(using||ranged||!tool)return true;
        if((hideUnsuitable||hideNoCrit)&&missing)return false;
        return !(hideUnsuitable&&unsuitable) && !(hideNoCrit&&entity&&!crit);
    }
}
