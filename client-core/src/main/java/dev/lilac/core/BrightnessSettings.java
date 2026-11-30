package dev.lilac.core;

import java.util.Properties;

public final class BrightnessSettings {
    public final boolean enabled;
    public final int strength;
    public final int mode, nightKey;

    public BrightnessSettings(boolean enabled, int strength) {
        this(enabled,strength,2,-1);
    }
    public BrightnessSettings(boolean enabled,int strength,int mode,int nightKey){
        if (strength < 0 || strength > 100) throw new IllegalArgumentException("Invalid brightness");
        if(mode<0 || mode>2 || nightKey< -1 || nightKey>348)throw new IllegalArgumentException("Invalid brightness option");
        this.enabled = enabled;
        this.strength = strength;
        this.mode=mode;this.nightKey=nightKey;
    }

    public float apply(float original) { return enabled && mode!=0 ? Math.max(original, mode==1?1:strength / 100f) : original; }
    public double gamma(double original){return !enabled || mode==0?original:mode==1?10:strength/100.0*15;}
    public BrightnessSettings enabled(boolean enabled){return new BrightnessSettings(enabled,strength,mode,nightKey);}

    static BrightnessSettings load(Properties values) {
        String enabled = values.getProperty("brightness.enabled", "false");
        if (!enabled.equals("true") && !enabled.equals("false")) throw new IllegalArgumentException("Invalid brightness toggle");
        int strength=Integer.parseInt(values.getProperty("brightness.strength", "100"));
        return new BrightnessSettings(Boolean.parseBoolean(enabled),strength,Integer.parseInt(values.getProperty("brightness.type",strength==100?"1":"2")),Integer.parseInt(values.getProperty("brightness.keyNightVision","-1")));
    }

    void store(Properties values) {
        values.setProperty("brightness.enabled", Boolean.toString(enabled));
        values.setProperty("brightness.strength", Integer.toString(strength));
        values.setProperty("brightness.type",Integer.toString(mode));values.setProperty("brightness.keyNightVision",Integer.toString(nightKey));
    }
}
