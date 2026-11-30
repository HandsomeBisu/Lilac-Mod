package dev.lilac.core;

/** Non-negative offsets anchor to the start. Negative offsets count from the opposite edge. */
public final class HudPlacement {
    public static final HudPlacement FPS = new HudPlacement(8, 8, 100);
    public final int left, top, percent;

    public HudPlacement(int left, int top, int percent) {
        if (percent < 50 || percent > 200) throw new IllegalArgumentException("Invalid HUD scale");
        this.left = left;
        this.top = top;
        this.percent = percent;
    }

    private static int resolve(int offset, int room) {
        room = Math.max(0, room);
        return offset >= 0 ? Math.min(room, offset) : Math.max(0, room + (offset + 1));
    }

    private static int anchor(int position, int room) {
        room = Math.max(0, room);
        int bounded = Math.max(0, Math.min(position, room));
        return bounded <= room / 2 ? bounded : bounded - room - 1;
    }

    public int x(int width, int element) { return resolve(left, width - element); }
    public int y(int height, int element) { return resolve(top, height - element); }

    public HudPlacement moved(int x, int y, int horizontalRoom, int verticalRoom) {
        return new HudPlacement(anchor(x, horizontalRoom), anchor(y, verticalRoom), percent);
    }

    public int extent(int base) {
        return (base * percent + 99) / 100;
    }

    /** Project pointer travel onto the corner diagonal, keeping the opposite corner still. */
    public HudPlacement resized(double dx, double dy, boolean west, boolean north,
                                int baseWidth, int baseHeight, int screenWidth, int screenHeight) {
        int oldWidth = extent(baseWidth), oldHeight = extent(baseHeight);
        int pivotX = x(screenWidth, oldWidth) + (west ? oldWidth : 0);
        int pivotY = y(screenHeight, oldHeight) + (north ? oldHeight : 0);
        int roomX = west ? pivotX : screenWidth - pivotX;
        int roomY = north ? pivotY : screenHeight - pivotY;
        int limit = Math.min(roomX * 100 / baseWidth, roomY * 100 / baseHeight);
        double travel = (west ? -dx : dx) * baseWidth + (north ? -dy : dy) * baseHeight;
        int step = (int)Math.round(100 * travel / (baseWidth * baseWidth + baseHeight * baseHeight));
        HudPlacement next = scaled(Math.min(percent + step, limit) - percent);
        int w = next.extent(baseWidth), h = next.extent(baseHeight);
        return next.moved(pivotX - (west ? w : 0), pivotY - (north ? h : 0), screenWidth - w, screenHeight - h);
    }

    public HudPlacement scaled(int step) {
        return new HudPlacement(left, top, Math.min(200, Math.max(50, percent + step)));
    }
}

