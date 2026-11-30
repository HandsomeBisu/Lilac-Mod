package dev.lilac.core;

/** Fade timing independent of frame rate; alerts remain visible until the item is safe. */
public final class ItemInfoVisibility {
    private long changed;
    private boolean initialized;
    public void reset(){initialized=false;}
    public void changed(long now){changed=now;initialized=true;}
    public long changedAt(){return changed;}
    public double opacity(long now,boolean fade,int delayTenths,boolean alert){
        if(!initialized)return 0;
        return opacityAt(changed,now,fade,delayTenths,alert);
    }
    public static double opacityAt(long changed,long now,boolean fade,int delayTenths,boolean alert){
        if(!fade || alert)return 1;
        long elapsed=Math.max(0,now-changed)-delayTenths*100L;
        return Math.max(0,Math.min(1,1-elapsed/500.0));
    }
}
