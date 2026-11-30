package dev.lilac.core;

/** reference ViewModel shieldHeight transform; separate active height follows the user's requested control. */
public final class ShieldHeight {
    private ShieldHeight(){}
    public static double offset(HudSettings settings,boolean using){
        return settings.enabled?settings.value(using?ModuleValue.SHIELD_USING_HEIGHT:ModuleValue.SHIELD_HELD_HEIGHT)/200.0:0;
    }
}
