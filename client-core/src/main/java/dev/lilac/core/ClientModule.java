package dev.lilac.core;

import java.util.HashSet;
import java.util.Set;

/** Stable module identity and metadata shared by config and adapter screens. */
public enum ClientModule {
    SCOREBOARD(HudModule.SCOREBOARD), TOOLTIPS(HudModule.TOOLTIPS),
    FPS(HudModule.FPS),
    COORDINATES(HudModule.COORDINATES),
    DIRECTION(HudModule.DIRECTION),
    PING(HudModule.PING),
    TIME(HudModule.TIME),
    SPEED(HudModule.SPEED),
    SERVER_ADDRESS(HudModule.SERVER_ADDRESS),
    PLAYTIME(HudModule.PLAYTIME),
    ITEM_INFO(HudModule.ITEM_INFO),
    POTION_EFFECTS(HudModule.POTION_EFFECTS),
    ARMOR_STATUS(HudModule.ARMOR_STATUS),
    BLOCK_INDICATOR(HudModule.BLOCK_INDICATOR),
    CPS(HudModule.CPS),
    KEYSTROKES(HudModule.KEYSTROKES),
    ITEM_COUNTER(HudModule.ITEM_COUNTER),
    DEATH_INFO(HudModule.DEATH_INFO),
    INVENTORY(HudModule.INVENTORY),
    SHIELD_STATUS(HudModule.SHIELD_STATUS),
    LIGHT_LEVEL(HudModule.LIGHT_LEVEL),
    PACK_DISPLAY(HudModule.PACK_DISPLAY),
    SYSTEM_RESOURCES(HudModule.SYSTEM_RESOURCES),
    AUTO_PERSPECTIVE(HudModule.AUTO_PERSPECTIVE),SNAPLOOK(HudModule.SNAPLOOK),PERSPECTIVE(HudModule.PERSPECTIVE),
    TIME_CHANGER(HudModule.TIME_CHANGER),WEATHER_CHANGER(HudModule.WEATHER_CHANGER),STOPWATCH(HudModule.STOPWATCH),ITEM_DESPAWN(HudModule.ITEM_DESPAWN),
    FOV_CHANGER(HudModule.FOV_CHANGER),TPS(HudModule.TPS),REACH_DISPLAY(HudModule.REACH_DISPLAY),COMBO_DISPLAY(HudModule.COMBO_DISPLAY),TNT_TIMER(HudModule.TNT_TIMER),
    CROSSHAIR(HudModule.CROSSHAIR),CUSTOM_FOG(HudModule.CUSTOM_FOG),BLOCK_OVERLAY(HudModule.BLOCK_OVERLAY),HITBOX(HudModule.HITBOX),MOUSE_STROKES(HudModule.MOUSE_STROKES),
    ZOOM("zoom", Category.CONTROLS),
    BRIGHTNESS("brightness", Category.VISUAL);

    public enum Category { HUD, CONTROLS, VISUAL }

    public final String id;
    public final Category category;
    private final HudModule hud;

    ClientModule(HudModule hud) {
        this.id = hud.id;
        this.category = hud.rendersHud() ? Category.HUD : Category.VISUAL;
        this.hud = hud;
    }

    ClientModule(String id, Category category) {
        this.id = id;
        this.category = category;
        this.hud = null;
    }

    static {
        Set<String> ids = new HashSet<>();
        for (ClientModule module : values()) {
            if (!ids.add(module.id)) throw new IllegalStateException("Duplicate module ID " + module.id);
        }
    }

    public boolean isHud() { return hud != null && hud.rendersHud(); }
    public boolean hasModuleSettings() { return hud != null; }
    public boolean available() { return true; }

    public HudModule hud() {
        if (hud == null) throw new IllegalStateException(id + " has no HUD");
        return hud;
    }

    public String nameKey() { return hasModuleSettings() ? "lilac." + id : "key.lilac." + id; }
    public String descriptionKey() { return "lilac.module." + id + ".description"; }

    public static ClientModule byId(String id) {
        for (ClientModule module : values()) if (module.id.equals(id)) return module;
        throw new IllegalArgumentException("Unknown module " + id);
    }
}




