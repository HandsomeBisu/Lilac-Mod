package dev.lilac.core;

/** Adapter input: fluid 0=air, 1=water, 2=lava, 3=powder snow. */
public final class FogRules {
    private FogRules(){}
    public static final class Range {public final float start,end;Range(float start,float end){this.start=start;this.end=Math.max(start+0.001f,end);}}
    public static Range range(HudSettings s,float originalStart,float originalEnd,float viewDistance,int fluid,boolean impaired){
        if(!s.enabled)return new Range(originalStart,originalEnd);
        if(s.option(HudOption.FOG_NONE)&&(!impaired||s.option(HudOption.FOG_BLOCK_EFFECTS)))return new Range(-8,1000000);
        if(impaired)return new Range(originalStart,originalEnd);
        float mult=s.value(ModuleValue.FOG_DISTANCE)/100f;
        boolean customFluid=fluid==1&&s.option(HudOption.FOG_WATER)||fluid==2&&s.option(HudOption.FOG_LAVA);
        if(customFluid){int density=s.value(fluid==1?ModuleValue.FOG_WATER_DENSITY:ModuleValue.FOG_LAVA_DENSITY);return new Range(-8,Math.min((100-density)*4.9f,viewDistance*mult));}
        if(fluid!=0)return new Range(originalStart,originalEnd);
        float start=originalStart*mult;
        if(s.option(HudOption.FOG_START_OVERRIDE)&&start>=0)start*=s.value(ModuleValue.FOG_START)/100f;
        return new Range(start,originalEnd*mult);
    }
}
