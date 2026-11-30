package dev.lilac.ui;

/** Pixel scrolling shared by screens, independent of rendering and game input. */
public final class ScrollViewport {
    private double offset, target, maximum;

    public void configure(int contentHeight, int viewportHeight) {
        maximum = Math.max(0, contentHeight - viewportHeight);
        offset = clamp(offset);
        target = clamp(target);
    }

    private double clamp(double value) { return Math.max(0, Math.min(maximum, value)); }

    public void scroll(double pixels) { target = clamp(target + pixels); }
    public void reset() { offset = target = 0; }
    public double offset() { return offset; }
    public double maximum() { return maximum; }

    public void advance(long milliseconds) {
        offset += (target - offset) * (1 - Math.exp(-Math.max(0, milliseconds) / 65.0));
        if (Math.abs(target - offset) < 0.05) offset = target;
    }

    public void reveal(int top, int bottom, int viewportTop, int viewportBottom) {
        if (top < viewportTop) target = clamp(offset + top - viewportTop);
        else if (bottom > viewportBottom) target = clamp(offset + bottom - viewportBottom);
        offset = target;
    }

    public void position(double pixels) { offset = target = clamp(pixels); }

    public static boolean intersects(int top, int height, int viewportTop, int viewportBottom) {
        return top < viewportBottom && top + height > viewportTop;
    }
}
