package dev.lilac.ui;

/** Two-column settings tiles inside exactly the same bounds as the module list. */
public final class DetailLayout {
    public static final int COLUMNS = 2, TILE_HEIGHT = 54, GAP = 8, STRIDE = TILE_HEIGHT + GAP;
    public final SettingsLayout panel;
    public final int contentTop, cellWidth, visibleRows, totalRows, maximumRow, trackHeight, footerY;

    public DetailLayout(int screenWidth, int screenHeight, int entries, boolean tabs) {
        panel = new SettingsLayout(screenWidth, screenHeight);
        contentTop = panel.y + (tabs ? 78 : 46);
        footerY = panel.bottom - 27;
        cellWidth = (panel.width - 36 - GAP) / COLUMNS;
        visibleRows = Math.max(1, (footerY - 6 - contentTop + GAP) / STRIDE);
        totalRows = (Math.max(0, entries) + COLUMNS - 1) / COLUMNS;
        maximumRow = Math.max(0, totalRows - visibleRows);
        trackHeight = visibleRows * STRIDE - GAP;
    }
    public int clampRow(int row) { return Math.max(0, Math.min(maximumRow, row)); }
    public int firstEntry(int row) { return clampRow(row) * COLUMNS; }
    public int endEntry(int row, int entries) { return Math.min(entries, firstEntry(row) + visibleRows * COLUMNS); }
    public int cellX(int entry) { return panel.x + 12 + entry % COLUMNS * (cellWidth + GAP); }
    public int cellY(int entry, int row) { return contentTop + (entry / COLUMNS - clampRow(row)) * STRIDE; }
    public int thumbHeight() { return maximumRow == 0 ? trackHeight : Math.max(16, trackHeight * visibleRows / totalRows); }
    public int thumbY(int row) { return contentTop + (maximumRow == 0 ? 0 : (trackHeight - thumbHeight()) * clampRow(row) / maximumRow); }
    public int rowAtPointer(double y, double grabOffset) {
        int travel = trackHeight - thumbHeight();
        return travel <= 0 ? 0 : clampRow((int)Math.round((y - contentTop - grabOffset) * maximumRow / travel));
    }
}
