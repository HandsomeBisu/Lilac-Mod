package dev.lilac.core;

public final class LilacWorldRules {
    private LilacWorldRules(){}
    public static long time(int percent,boolean real,int seconds,int sunrise,int sunset){
        if(!real)return 21000-(int)(percent/100f*21000f);
        if(seconds<sunrise)return (long)(18000+seconds*(6000.0/sunrise));
        if(seconds<sunset)return (long)((seconds-sunrise)*(12000.0/(sunset-sunrise)));
        return (long)(12000+(seconds-sunset)*(6000.0/(86400-sunset)));
    }
    public static boolean flash(int age,int lifetime,int threshold,int rate,boolean dynamic,int minRate,long tick){
        if(age==-32768)return false;
        int left=Math.max(lifetime*20-age,0);double target=threshold*20.0;if(left>target)return false;
        if(dynamic)rate=Math.max(minRate,(int)Math.ceil(rate*(left/target)));
        rate=Math.max(1,rate);return Math.floorMod(tick,2L*rate)<rate;
    }
}
