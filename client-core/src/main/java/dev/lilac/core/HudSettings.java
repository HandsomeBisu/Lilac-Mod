package dev.lilac.core;

import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;
import java.util.List;
import java.util.ArrayList;
import java.util.Collections;

public final class HudSettings {
    public final boolean enabled, background, shadow;
    public final HudPlacement placement;
    public final int mode;
    public final HudStyle style;
    private final Map<HudOption, Boolean> options;
    private final Map<ModuleValue, Integer> values;
    private final List<String> selectedItems;
    private final CrosshairPattern pattern,reachablePattern;

    public HudSettings(boolean enabled, HudPlacement placement, boolean background, boolean shadow, int mode) {
        this(enabled, placement, background, shadow, mode, HudStyle.DEFAULT);
    }

    public HudSettings(boolean enabled, HudPlacement placement, boolean background, boolean shadow, int mode, HudStyle style) {
        this(enabled, placement, background, shadow, mode, style, new EnumMap<HudOption, Boolean>(HudOption.class), new EnumMap<ModuleValue, Integer>(ModuleValue.class),Collections.<String>emptyList());
    }

    private HudSettings(boolean enabled, HudPlacement placement, boolean background, boolean shadow, int mode,
                        HudStyle style, Map<HudOption, Boolean> options, Map<ModuleValue, Integer> values,List<String> selectedItems) {
        this(enabled,placement,background,shadow,mode,style,options,values,selectedItems,CrosshairPattern.EMPTY,CrosshairPattern.EMPTY);
    }
    private HudSettings(boolean enabled,HudPlacement placement,boolean background,boolean shadow,int mode,HudStyle style,Map<HudOption,Boolean> options,Map<ModuleValue,Integer> values,List<String> selectedItems,CrosshairPattern pattern,CrosshairPattern reachablePattern){
        this.pattern=pattern;this.reachablePattern=reachablePattern;
        this.enabled = enabled;
        this.placement = placement;
        this.background = background;
        this.shadow = shadow;
        this.mode = mode;
        this.style = style;
        this.options = new EnumMap<>(options);
        this.values = new EnumMap<>(values);
        this.selectedItems=Collections.unmodifiableList(new ArrayList<>(selectedItems));
    }

    public HudSettings enabled(boolean value) { return new HudSettings(value, placement, background, shadow, mode, style, options, values, selectedItems,pattern,reachablePattern); }
    public HudSettings placed(HudPlacement value) { return new HudSettings(enabled, value, background, shadow, mode, style, options, values, selectedItems,pattern,reachablePattern); }
    public HudSettings styled(HudStyle value) { return new HudSettings(enabled, placement, background, shadow, mode, value, options, values, selectedItems,pattern,reachablePattern); }
    public HudSettings background(boolean value) { return new HudSettings(enabled, placement, value, shadow, mode, style, options, values, selectedItems,pattern,reachablePattern); }
    public HudSettings shadow(boolean value) { return new HudSettings(enabled, placement, background, value, mode, style, options, values, selectedItems,pattern,reachablePattern); }
    public HudSettings mode(int value) { return new HudSettings(enabled, placement, background, shadow, value, style, options, values, selectedItems,pattern,reachablePattern); }
    public boolean option(HudOption option) { return options.getOrDefault(option, option.defaultValue); }
    public HudSettings option(HudOption option, boolean value) {
        if (option(option) == value) return this;
        Map<HudOption, Boolean> next = new EnumMap<>(options);
        next.put(option, value);
        return new HudSettings(enabled, placement, background, shadow, mode, style, next, values, selectedItems,pattern,reachablePattern);
    }

    public int value(ModuleValue value) { return values.getOrDefault(value, value.defaultValue); }
    public List<String> selectedItems(){return selectedItems;}
    public HudSettings selectedItems(List<String> items){return new HudSettings(enabled,placement,background,shadow,mode,style,options,values,parseSelection(String.join(",",items)),pattern,reachablePattern);}
    public CrosshairPattern pattern(boolean reachable){return reachable?reachablePattern:pattern;}
    public HudSettings pattern(boolean reachable,CrosshairPattern next){return new HudSettings(enabled,placement,background,shadow,mode,style,options,values,selectedItems,reachable?pattern:next,reachable?next:reachablePattern);}
    private static List<String> parseSelection(String raw){
        List<String> result=new ArrayList<>();if(raw.isEmpty())return result;
        for(String id:raw.split(",")){
            if(!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+(\\$[a-z0-9_.-]+:[a-z0-9_./-]+)?"))throw new IllegalArgumentException("Invalid item selection");
            if(!result.contains(id))result.add(id);
        }return result;
    }
    public HudSettings value(ModuleValue key,int value) {
        if(value<key.min || value>key.max)throw new IllegalArgumentException("Invalid "+key.id);
        if(value(key)==value)return this;
        Map<ModuleValue,Integer> next=new EnumMap<>(values);next.put(key,value);
        return new HudSettings(enabled,placement,background,shadow,mode,style,options,next,selectedItems,pattern,reachablePattern);
    }

    static HudSettings load(Properties values, HudModule module) {
        String prefix = module.id + ".";
        int mode = Integer.parseInt(values.getProperty(prefix + "mode", "0"));
        if (mode < 0 || mode >= module.modes) throw new IllegalArgumentException("Invalid HUD mode");
        Map<HudOption, Boolean> options = new EnumMap<>(HudOption.class);
        Map<ModuleValue,Integer> extra = new EnumMap<>(ModuleValue.class);
        for(ModuleValue value:ModuleValue.values())if(value.module==module){
            int parsed=Integer.parseInt(values.getProperty(prefix+value.id,Integer.toString(value.defaultValue)));
            if(parsed<value.min || parsed>value.max)throw new IllegalArgumentException(value.id);
            extra.put(value,parsed);
        }
        for (HudOption option : HudOption.values()) {
            if (option.module == module) options.put(option, flag(values, prefix + option.id, option.defaultValue));
        }
        HudSettings loaded=new HudSettings(flag(values, prefix + "enabled", module == HudModule.FPS),
                new HudPlacement(Integer.parseInt(values.getProperty(prefix + "x", Integer.toString(module.left))),
                        Integer.parseInt(values.getProperty(prefix + "y", Integer.toString(module.top))),
                        Integer.parseInt(values.getProperty(prefix + "scale", "100"))),
                flag(values, prefix + "background", true), flag(values, prefix + "shadow", false), mode,
                HudStyle.load(values, prefix,module.defaults().style), options, extra, parseSelection(values.getProperty(prefix+"selectedItems", "")));
        return module==HudModule.CROSSHAIR?loaded.pattern(false,CrosshairPattern.decode(values.getProperty(prefix+"drawnPattern",""))).pattern(true,CrosshairPattern.decode(values.getProperty(prefix+"drawnReachablePattern",""))):loaded;
    }

    private static boolean flag(Properties values, String key, boolean fallback) {
        String value = values.getProperty(key, Boolean.toString(fallback));
        if (!"true".equals(value) && !"false".equals(value)) throw new IllegalArgumentException(key);
        return Boolean.parseBoolean(value);
    }

    void store(Properties values, HudModule module) {
        String prefix = module.id + ".";
        style.store(values, prefix);
        if(module==HudModule.CROSSHAIR){values.setProperty(prefix+"drawnPattern",pattern.encode());values.setProperty(prefix+"drawnReachablePattern",reachablePattern.encode());}
        values.setProperty(prefix+"selectedItems",String.join(",",selectedItems));
        values.setProperty(prefix + "enabled", Boolean.toString(enabled));
        values.setProperty(prefix + "x", Integer.toString(placement.left));
        values.setProperty(prefix + "y", Integer.toString(placement.top));
        values.setProperty(prefix + "scale", Integer.toString(placement.percent));
        values.setProperty(prefix + "mode", Integer.toString(mode));
        values.setProperty(prefix + "background", Boolean.toString(background));
        values.setProperty(prefix + "shadow", Boolean.toString(shadow));
        for (HudOption option : HudOption.values()) {
            if (option.module == module) values.setProperty(prefix + option.id, Boolean.toString(option(option)));
        }
        for(ModuleValue value:ModuleValue.values())if(value.module==module)values.setProperty(prefix+value.id,Integer.toString(value(value)));
    }
}

