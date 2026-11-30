package dev.lilac.core;

public final class LilacTpsState {
    private final double[] samples=new double[20];
    private int cursor;
    private long joined,last;
    public void reset(long now){java.util.Arrays.fill(samples,0);cursor=0;joined=last=now;}
    public void update(long now){long delta=now-last;if(delta>0){samples[cursor]=Math.max(0,Math.min(20,20000.0/delta));cursor=(cursor+1)%20;}last=now;}
    public double value(long now){if(now-joined<4000)return 20;double total=0;int count=0;for(double v:samples)if(v>0){total+=v;count++;}return count==0?0:total/count;}
}
