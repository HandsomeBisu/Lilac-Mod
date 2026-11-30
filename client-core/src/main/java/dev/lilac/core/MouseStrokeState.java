package dev.lilac.core;

/** Linear 150ms travel and return as in reference woj, independent of render frequency. */
public final class MouseStrokeState {
    private double xFrom,yFrom,xTo,yTo;
    private long xAt,yAt;
    private static double at(double from,double to,long started,long now){return from+(to-from)*Math.max(0,Math.min(1,(now-started)/150.0));}
    public double x(long now){return at(xFrom,xTo,xAt,now);}
    public double y(long now){return at(yFrom,yTo,yAt,now);}
    public void input(double dx,double dy,double sensitivity,int width,int height,long now){
        if(!Double.isFinite(dx)||!Double.isFinite(dy)||!Double.isFinite(sensitivity))return;
        double bx=Math.max(0,width/2.0-7),by=Math.max(0,height/2.0-7);
        targetX(Math.max(-bx,Math.min(bx,dx*3*sensitivity)),now);targetY(Math.max(-by,Math.min(by,dy*1.75*sensitivity)),now);
    }
    private void targetX(double value,long now){if(value!=xTo){xFrom=x(now);xTo=value;xAt=now;}}
    private void targetY(double value,long now){if(value!=yTo){yFrom=y(now);yTo=value;yAt=now;}}
    public void tick(long now){if(xTo!=0&&now-xAt>=150)targetX(0,now);if(yTo!=0&&now-yAt>=150)targetY(0,now);}
    public void reset(){xFrom=yFrom=xTo=yTo=0;xAt=yAt=0;}
}
