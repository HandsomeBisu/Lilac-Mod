package dev.lilac.ui;

/** Lays out icon-and-text rows with either one panel or a panel for each row. */
public final class HudListLayout {
    public final int[] x, y, panelWidth, panelHeight;
    public final int width, height;
    public final boolean empty;

    public HudListLayout(int[] widths, int[] heights, int padding, boolean horizontal, boolean separate) {
        if (widths.length != heights.length) throw new IllegalArgumentException("Mismatched HUD rows");
        x = new int[widths.length];
        y = new int[widths.length];
        panelWidth = new int[widths.length];
        panelHeight = new int[widths.length];
        int right = 0, bottom = 0, cursor = 0;
        for (int i = 0; i < widths.length; i++) {
            int px = horizontal ? cursor : 0;
            int py = horizontal ? 0 : cursor;
            x[i] = px + padding;
            y[i] = py + padding;
            panelWidth[i] = widths[i] + padding * 2;
            panelHeight[i] = heights[i] + padding * 2;
            right = Math.max(right, px + panelWidth[i]);
            bottom = Math.max(bottom, py + panelHeight[i]);
            cursor += (horizontal ? widths[i] : heights[i]) + 3 + (separate ? padding * 2 : 0);
        }
        empty = widths.length == 0;
        width = right;
        height = bottom;
    }
}
