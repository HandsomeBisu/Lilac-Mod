package dev.lilac.core;

/** reference additive magnification, 250ms easing and 125ms wheel smoothing. */
public final class LilacZoomState {
    private double from=1,target=1,wheel,wheelPending;
    private long started,lastFrame;
    private int duration,easing;
    private boolean active;
    public static double ease(int mode,double value){
        double t=Math.max(0,Math.min(1,value));
        if(t==0 || t==1)return t;
        switch(mode){
            case 1:return 1-Math.pow(2,-10*t);
            case 2:return t<0.5?2*t*t:1-Math.pow(-2*t+2,2)/2;
            case 3:return t<0.5?(1-Math.sqrt(1-4*t*t))/2:(Math.sqrt(1-Math.pow(-2*t+2,2))+1)/2;
            case 4:return Math.min(1,Math.pow(2,-10*t)*Math.sin((t*10-.75)*2*Math.PI/3)+1);
            default:return 1-Math.pow(1-t,5);
        }
    }
    public double factor(long now){return duration==0?target:from+(target-from)*ease(easing,(now-started)/(double)duration);}
    private void target(double next,int millis,int curve,long now){from=factor(now);target=next;duration=millis;easing=curve;started=now;}
    public void update(boolean pressed,ZoomSettings settings,long now){
        if(pressed==active)return;
        active=pressed;wheel=wheelPending=0;lastFrame=now;
        target(pressed?settings.startFactor():1,settings.option(ZoomOption.SMOOTH_ZOOM)?settings.duration:0,settings.value(ZoomValue.EASING),now);
    }
    public boolean scroll(double delta,ZoomSettings settings,long now){
        if(!active || !settings.option(ZoomOption.SCROLL) || !Double.isFinite(delta) || delta==0)return false;
        double amount=Math.max(-100,Math.min(100,delta))*settings.value(ZoomValue.SCROLL_AMOUNT)/100.0;
        if(settings.option(ZoomOption.SMOOTH_SCROLL))wheelPending+=amount;else wheel+=amount;
        frame(settings,now);return true;
    }
    public void key(double direction,ZoomSettings settings,long now){if(active){wheel+=direction*settings.value(ZoomValue.KEY_AMOUNT)/100.0;frame(settings,now);}}
    public void frame(ZoomSettings settings,long now){
        long elapsed=Math.max(0,now-lastFrame);lastFrame=now;
        if(!active)return;
        double amount=wheelPending*Math.min(1,elapsed/125.0);wheel+=amount;wheelPending-=amount;
        double next=Math.max(1,Math.min(20,settings.startFactor()+wheel));wheel=next-settings.startFactor();
        // Keep the opening easing while applying additive wheel/key offsets afterwards.
        if(now-started>=duration){from=target=next;duration=0;}else target=next;
    }
    public boolean active(){return active;}
    public void reset(){active=false;from=target=1;duration=0;wheel=wheelPending=0;lastFrame=0;}
}
