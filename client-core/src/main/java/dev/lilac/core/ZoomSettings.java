package dev.lilac.core;

import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;

public final class ZoomSettings {
    public final boolean enabled,toggle;
    /** Legacy fields retained for earlier callers and configuration. */
    public final int factor,duration;
    private final Map<ZoomValue,Integer> values;
    private final Map<ZoomOption,Boolean> options;

    public ZoomSettings(boolean enabled,boolean toggle,int factor,int duration){
        this(enabled,toggle,legacy(factor,duration),new EnumMap<ZoomOption,Boolean>(ZoomOption.class));
    }
    private static Map<ZoomValue,Integer> legacy(int factor,int duration){
        if(factor<2 || factor>8 || duration<0 || duration>300)throw new IllegalArgumentException("Invalid zoom settings");
        Map<ZoomValue,Integer> map=new EnumMap<>(ZoomValue.class);
        map.put(ZoomValue.START,Math.max(200,(int)Math.round(factor*950.0/15)));map.put(ZoomValue.DURATION,duration);return map;
    }
    private ZoomSettings(boolean enabled,boolean toggle,Map<ZoomValue,Integer> values,Map<ZoomOption,Boolean> options){
        this.enabled=enabled;this.toggle=toggle;this.values=new EnumMap<>(values);this.options=new EnumMap<>(options);
        factor=Math.max(2,Math.min(8,(int)Math.round(startFactor())));duration=value(ZoomValue.DURATION);
    }
    public static ZoomSettings defaults(boolean enabled){return new ZoomSettings(enabled,false,new EnumMap<ZoomValue,Integer>(ZoomValue.class),new EnumMap<ZoomOption,Boolean>(ZoomOption.class));}
    public int value(ZoomValue key){return values.getOrDefault(key,key.initial);}
    public boolean option(ZoomOption key){return options.getOrDefault(key,key.initial);}
    public double startFactor(){return value(ZoomValue.START)*15.0/950;}
    public ZoomSettings enabled(boolean next){return new ZoomSettings(next,toggle,values,options);}
    public ZoomSettings toggle(boolean next){return new ZoomSettings(enabled,next,values,options);}
    public ZoomSettings value(ZoomValue key,int next){
        if(next<key.min || next>key.max)throw new IllegalArgumentException(key.id);
        Map<ZoomValue,Integer> copy=new EnumMap<>(values);copy.put(key,next);return new ZoomSettings(enabled,toggle,copy,options);
    }
    public ZoomSettings option(ZoomOption key,boolean next){Map<ZoomOption,Boolean> copy=new EnumMap<>(options);copy.put(key,next);return new ZoomSettings(enabled,toggle,values,copy);}
    static ZoomSettings load(Properties p){
        ZoomSettings result=p.containsKey("zoom.startZoomLevel")?defaults(flag(p,"enabled",false)):p.containsKey("zoom.factor")?
            new ZoomSettings(flag(p,"enabled",false),flag(p,"toggle",false),Integer.parseInt(p.getProperty("zoom.factor")),Integer.parseInt(p.getProperty("zoom.duration","150"))):defaults(flag(p,"enabled",false));
        result=result.toggle(flag(p,"toggle",false));
        for(ZoomValue key:ZoomValue.values())if(p.containsKey("zoom."+key.id))result=result.value(key,Integer.parseInt(p.getProperty("zoom."+key.id)));
        for(ZoomOption key:ZoomOption.values())result=result.option(key,flag(p,key.id,key.initial));
        if(!p.containsKey("zoom.startZoomLevel") && p.containsKey("zoom.factor"))result=result.option(ZoomOption.SMOOTH_MOVEMENT,true);
        return result;
    }
    private static boolean flag(Properties p,String key,boolean fallback){String v=p.getProperty("zoom."+key,Boolean.toString(fallback));if(!v.equals("true")&&!v.equals("false"))throw new IllegalArgumentException(key);return Boolean.parseBoolean(v);}
    void store(Properties p){
        p.setProperty("zoom.enabled",Boolean.toString(enabled));p.setProperty("zoom.toggle",Boolean.toString(toggle));p.setProperty("zoom.factor",Integer.toString(factor));
        for(ZoomValue key:ZoomValue.values())p.setProperty("zoom."+key.id,Integer.toString(value(key)));
        for(ZoomOption key:ZoomOption.values())p.setProperty("zoom."+key.id,Boolean.toString(option(key)));
    }
}
