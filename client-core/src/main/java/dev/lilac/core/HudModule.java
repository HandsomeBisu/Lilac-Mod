package dev.lilac.core;

public enum HudModule {
    SCOREBOARD("scoreboard",-9,100,1), TOOLTIPS("tooltips",8,8,1),
    FPS("fps", 8, 8, 1),
    COORDINATES("coordinates", 8, 45, 2),
    DIRECTION("direction", 8, 85, 3),
    PING("ping", -9, 8, 2),
    TIME("time", -9, 45, 2),
    SPEED("speed", -9, 85, 2),
    SERVER_ADDRESS("server_address", 8, 125, 2),
    PLAYTIME("playtime", -9, 125, 2),
    ITEM_INFO("item_info", 8, 160, 2),
    POTION_EFFECTS("potion_effects", -9, 160, 2),
    ARMOR_STATUS("armor_status", 8, 200, 2),
    BLOCK_INDICATOR("block_indicator", -9, -9, 1),
    CPS("cps", 8, -9, 1),
    KEYSTROKES("keystrokes", 8, -40, 2),
    ITEM_COUNTER("item_counter", -9, -45, 2),
    DEATH_INFO("death_info", -9, -80, 1),
    INVENTORY("inventory", 8, -125, 2),
    SHIELD_STATUS("shield_status", -9, -120, 2),
    LIGHT_LEVEL("light_level", 8, 240, 3),
    PACK_DISPLAY("pack_display", -9, 240, 2),
    SYSTEM_RESOURCES("system_resources", -9, -160, 2),
    AUTO_PERSPECTIVE("auto_perspective",8,8,1),
    SNAPLOOK("snaplook",8,8,1),
    PERSPECTIVE("perspective",8,8,1),
    TIME_CHANGER("time_changer",8,8,1),
    WEATHER_CHANGER("weather_changer",8,8,1),
    STOPWATCH("stopwatch",8,8,1),
    ITEM_DESPAWN("item_despawn",8,8,1),
    FOV_CHANGER("fov_changer",8,8,1),TPS("tps",60,8,1),
    REACH_DISPLAY("reach_display",8,270,1),COMBO_DISPLAY("combo_display",8,290,1),TNT_TIMER("tnt_timer",8,8,1),
    CROSSHAIR("crosshair",8,8,1),CUSTOM_FOG("custom_fog",8,8,1),BLOCK_OVERLAY("block_overlay",8,8,1),HITBOX("hitbox",8,8,1),MOUSE_STROKES("mouse_strokes",8,-180,1);

    public final String id;
    public final int left, top, modes;

    HudModule(String id, int left, int top, int modes) {
        this.id = id;
        this.left = left;
        this.top = top;
        this.modes = modes;
    }

    public HudSettings defaults() {
        return new HudSettings(this == FPS, new HudPlacement(left, top, 100), true, false, 0,this==MOUSE_STROKES?new HudStyle(39,0xDD3538,0x000000,0):this==INVENTORY?new HudStyle(45,0xFFFFFF,0x000000,2):HudStyle.DEFAULT);
    }

    public boolean rendersHud() {
        switch(this){case TOOLTIPS:case SHIELD_STATUS:case LIGHT_LEVEL:case DEATH_INFO:case AUTO_PERSPECTIVE:case SNAPLOOK:case PERSPECTIVE:case TIME_CHANGER:case WEATHER_CHANGER:case ITEM_DESPAWN:case FOV_CHANGER:case TNT_TIMER:case CROSSHAIR:case CUSTOM_FOG:case BLOCK_OVERLAY:case HITBOX:return false;default:return true;}
    }
}




