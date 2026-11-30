package dev.lilac.core;

public final class HsvColor {
    public final double hue, saturation, value;

    public HsvColor(double hue, double saturation, double value) {
        this.hue = hue;
        this.saturation = saturation;
        this.value = value;
    }

    public int rgb() {
        double h = (hue - Math.floor(hue)) * 6;
        double chroma = value * saturation;
        double x = chroma * (1 - Math.abs(h % 2 - 1));
        double m = value - chroma;
        double r = 0, g = 0, b = 0;
        switch ((int)h) {
            case 0: r = chroma; g = x; break;
            case 1: r = x; g = chroma; break;
            case 2: g = chroma; b = x; break;
            case 3: g = x; b = chroma; break;
            case 4: r = x; b = chroma; break;
            default: r = chroma; b = x; break;
        }
        return (int)Math.round((r + m) * 255) << 16 | (int)Math.round((g + m) * 255) << 8 | (int)Math.round((b + m) * 255);
    }

    public static HsvColor fromRgb(int rgb) {
        double r = (rgb >> 16 & 255) / 255.0, g = (rgb >> 8 & 255) / 255.0, b = (rgb & 255) / 255.0;
        double max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        double delta = max - min;
        double hue = 0;
        if (delta != 0) {
            if (max == r) hue = (g - b) / delta;
            else if (max == g) hue = (b - r) / delta + 2;
            else hue = (r - g) / delta + 4;
            hue = (hue / 6 + 1) % 1;
        }
        return new HsvColor(hue, max == 0 ? 0 : delta / max, max);
    }
}
