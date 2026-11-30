package dev.lilac.core;

public final class LilacStopwatch {
    private enum State{READY,RUNNING,PAUSED}
    private State state=State.READY;
    private long elapsed,last;
    public void tick(long now){if(state==State.RUNNING)elapsed+=Math.max(0,now-last);last=now;}
    public void startEnd(long now){tick(now);state=state==State.RUNNING?State.READY:State.RUNNING;last=now;}
    public void pause(long now){tick(now);if(state==State.RUNNING)state=State.PAUSED;else if(state==State.PAUSED)state=State.RUNNING;last=now;}
    public void reset(long now){elapsed=0;last=now;state=state==State.PAUSED?State.READY:State.RUNNING;}
    public void disconnect(){state=State.READY;elapsed=last=0;}
    public String text(long now,boolean milli){
        long value=elapsed+(state==State.RUNNING?Math.max(0,now-last):0),seconds=value/1000;
        String text=seconds>3600?String.format(java.util.Locale.ROOT,"%02d : %02d : %02d",seconds/3600,seconds/60%60,seconds%60):String.format(java.util.Locale.ROOT,"%02d : %02d",seconds/60%60,seconds%60);
        return text+(milli?String.format(java.util.Locale.ROOT," . %03d",value%1000):"");
    }
}
