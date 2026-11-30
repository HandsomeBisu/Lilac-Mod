package dev.lilac.core;

import java.util.Locale;

public final class HudReadouts {
    private HudReadouts() {}

    public static String duration(long seconds, boolean hours) {
        seconds = Math.max(0, seconds);
        return hours ? String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
                : String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    public static String playtime(long seconds, boolean hours, boolean showSeconds, boolean suffix) {
        seconds = Math.max(0, seconds);
        long minutes = hours ? seconds / 60 % 60 : seconds / 60;
        String text;
        if (suffix) {
            text = hours ? seconds / 3600 + "h " + minutes + "m" : minutes + "m";
            if (showSeconds) text += " " + seconds % 60 + "s";
        } else {
            text = hours ? String.format(Locale.ROOT, "%d:%02d", seconds / 3600, minutes) : Long.toString(minutes);
            if (showSeconds) text += String.format(Locale.ROOT, ":%02d", seconds % 60);
        }
        return text;
    }

    public static String durability(int maximum, int damage, boolean percent) {
        if (maximum <= 0) return "";
        int remaining = Math.max(0, Math.min(maximum, maximum - damage));
        return percent ? Math.round(remaining * 100.0 / maximum) + "%" : remaining + "/" + maximum;
    }
}

