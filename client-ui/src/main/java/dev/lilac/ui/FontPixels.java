package dev.lilac.ui;

/** Pixel alignment shared by adapters without depending on a game renderer. */
public final class FontPixels {
    private FontPixels() {}

    /** Hundredth-pixel precision covers GUI scales multiplied by HUD percentages. */
    public static int densityKey(double guiScale, double textScale) {
        double density = guiScale * Math.abs(textScale);
        if (!Double.isFinite(density)) return 100;
        return (int)Math.round(Math.max(0.5, Math.min(16, density)) * 100);
    }

    public static float snap(float position, double pixelsPerUnit) {
        if (!Double.isFinite(pixelsPerUnit) || pixelsPerUnit <= 0) return position;
        return (float)(Math.round(position * pixelsPerUnit) / pixelsPerUnit);
    }

    public static float local(float position, float scale, float translation, double guiScale) {
        if (Math.abs(scale) < 0.00001f) return position;
        return (snap(position * scale + translation, guiScale) - translation) / scale;
    }
}
