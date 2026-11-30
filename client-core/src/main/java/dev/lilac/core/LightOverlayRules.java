package dev.lilac.core;

public final class LightOverlayRules {
    private LightOverlayRules(){}
    public static int level(HudSettings s,int block,int sky,int darken){
        if(s.option(HudOption.LIGHT_SKY_DARKEN))sky-=darken;
        int type=s.value(ModuleValue.LIGHT_TYPE);
        return type==0?block:type==1?sky:Math.max(block,sky);
    }
    public static int color(HudSettings s,int level,int block){
        if(s.value(ModuleValue.LIGHT_COLOR_TYPE)==1){
            if(level<=s.value(ModuleValue.LIGHT_DANGER))return s.value(ModuleValue.LIGHT_DANGER_COLOR);
            if(block<=s.value(ModuleValue.LIGHT_NIGHT))return s.value(ModuleValue.LIGHT_NIGHT_COLOR);
            return s.value(level<=s.value(ModuleValue.LIGHT_SPAWNER)?ModuleValue.LIGHT_SPAWNER_COLOR:ModuleValue.LIGHT_SAFE_COLOR);
        }
        int min=s.value(ModuleValue.LIGHT_DANGER),max=s.value(ModuleValue.LIGHT_SAFE);
        float t=max<=min?1:Math.max(0,Math.min(1,(level-min)/(float)(max-min)));int a=s.value(ModuleValue.LIGHT_DANGER_COLOR),b=s.value(ModuleValue.LIGHT_SAFE_COLOR),out=0;
        for(int shift:new int[]{16,8,0})out|=Math.round((a>>shift&255)*(1-t)+(b>>shift&255)*t)<<shift;
        return out;
    }
}
