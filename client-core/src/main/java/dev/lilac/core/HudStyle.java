package dev.lilac.core;

import java.util.Properties;
import java.util.Locale;

public final class HudStyle {
    public static final HudStyle DEFAULT = new HudStyle(45, 0xFFFFFF, 0x000000, 4);
    public final int opacity, textColor, backgroundColor, padding;

    public HudStyle(int opacity, int textColor, int backgroundColor, int padding) {
        if (opacity < 0 || opacity > 100 || padding < 0 || padding > 12
                || textColor < 0 || textColor > 0xFFFFFF || backgroundColor < 0 || backgroundColor > 0xFFFFFF) {
            throw new IllegalArgumentException("Invalid HUD style");
        }
        this.opacity = opacity;
        this.textColor = textColor;
        this.backgroundColor = backgroundColor;
        this.padding = padding;
    }

    public int backgroundArgb() { return Math.round(opacity * 255f / 100) << 24 | backgroundColor; }
    public int textArgb() { return 0xFF000000 | textColor; }

    public static int parseColor(String value) {
        String hex = value.startsWith("#") ? value.substring(1) : value;
        if (!hex.matches("[0-9a-fA-F]{6}")) throw new IllegalArgumentException("Invalid RGB color");
        return Integer.parseInt(hex, 16);
    }

    public static String hex(int color) { return String.format(Locale.ROOT, "#%06X", color); }

    static HudStyle load(Properties values, String prefix) {
        return load(values,prefix,DEFAULT);
    }
    static HudStyle load(Properties values,String prefix,HudStyle defaults){return new HudStyle(Integer.parseInt(values.getProperty(prefix+"opacity",Integer.toString(defaults.opacity))),parseColor(values.getProperty(prefix+"textColor",hex(defaults.textColor))),parseColor(values.getProperty(prefix+"backgroundColor",hex(defaults.backgroundColor))),Integer.parseInt(values.getProperty(prefix+"padding",Integer.toString(defaults.padding))));}

    void store(Properties values, String prefix) {
        values.setProperty(prefix + "opacity", Integer.toString(opacity));
        values.setProperty(prefix + "textColor", hex(textColor));
        values.setProperty(prefix + "backgroundColor", hex(backgroundColor));
        values.setProperty(prefix + "padding", Integer.toString(padding));
    }
}
