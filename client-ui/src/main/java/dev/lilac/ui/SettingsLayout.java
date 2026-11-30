package dev.lilac.ui;

public final class SettingsLayout {
    public static final int PANEL = 0xFC101215;
    public static final int ROW = 0xFF202225;
    public static final int ACCENT = 0xFFCEB5F3;
    public static final int MENU_ACCENT = 0xFF79569B;
    public static final int TEXT = 0xFFF6F2FA;
    public final int x, y, width, bottom, cardX, cardY, cardWidth, cardHeight;

    public SettingsLayout(int screenWidth, int screenHeight) {
        width = Math.min(screenWidth - 12, Math.max(290, screenWidth * 68 / 100));
        x = (screenWidth - width) / 2;
        y = Math.max(30, screenHeight / 6);
        int availableBottom = screenHeight - Math.max(8, screenHeight / 12);
        cardX = x + 8;
        cardY = y + 84;
        int columns = Math.max(1, Math.min(4, (width - 10) / 99));
        cardWidth = (width - 16 - (columns - 1) * 6) / columns;
        cardHeight = Math.min(Math.max(76, cardWidth * 2 / 3), availableBottom - cardY - 23);
        bottom = availableBottom;
    }
}




