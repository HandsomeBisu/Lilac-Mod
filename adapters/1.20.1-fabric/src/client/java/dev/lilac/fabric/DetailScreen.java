package dev.lilac.fabric;

import dev.lilac.ui.DetailLayout;
import dev.lilac.ui.SettingsLayout;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.text.Text;

/** Common frame, tile placement and row-aligned scrolling for every module detail page. */
abstract class DetailScreen extends Screen {
    protected DetailLayout detail;
    private int firstRow, entryCount;
    private boolean draggingBar;
    private double barGrab;

    DetailScreen(Text title) { super(title); }

    protected final void initDetails(int count, boolean tabs) {
        textRenderer = LilacFonts.renderer();
        entryCount = count;
        detail = new DetailLayout(width, height, count, tabs);
        firstRow = detail.clampRow(firstRow);
    }
    protected abstract Text entryLabel(int entry);
    protected final int firstEntry() { return detail.firstEntry(firstRow); }
    protected final int endEntry() { return detail.endEntry(firstRow, entryCount); }
    protected final int cellX(int entry) { return detail.cellX(entry); }
    protected final int cellY(int entry) { return detail.cellY(entry, firstRow); }
    protected final int controlX(int entry) { return cellX(entry) + 8; }
    protected final int controlY(int entry) { return cellY(entry) + 26; }
    protected final int controlWidth() { return detail.cellWidth - 16; }
    protected final LilacWidgets.Button button(int x, int y, int width, Text label, Runnable action) {
        return button(x, y, width, label, false, action);
    }
    protected final LilacWidgets.Button button(int x, int y, int width, Text label, boolean selected, Runnable action) {
        var button = addDrawableChild(new LilacWidgets.Button(x, y, width, 20, label, selected, b -> action.run()));
        button.setTooltip(Tooltip.of(label));
        return button;
    }
    protected final void tileButton(int entry, Text label, Runnable action) {
        button(controlX(entry), controlY(entry), controlWidth(), label, action);
    }
    protected final void tileToggle(int entry, java.util.function.BooleanSupplier value, Runnable action) {
        addDrawableChild(new LilacWidgets.Toggle(cellX(entry) + detail.cellWidth - 44, controlY(entry), entryLabel(entry), value, action));
    }
    protected final void backButton() { button(detail.panel.x + 8, detail.panel.y + 6, 22, Text.literal("‹"), this::close); }
    protected final void resetScroll() { firstRow = 0; }
    protected boolean canScroll() { return true; }
    protected void beforeScroll() {}
    protected void beforeDetailsRender() {}
    protected void renderFooter(DrawContext draw) {}
    protected final void footerError(DrawContext draw, Text message) {
        draw.drawText(textRenderer, textRenderer.trimToWidth(message.getString(), detail.panel.width - 24),
                detail.panel.x + 12, detail.footerY + 7, 0xFFFFB6B6, false);
    }
    private void changeRow(int next) {
        next = detail.clampRow(next);
        if (next != firstRow) { beforeScroll(); firstRow = next; clearAndInit(); }
    }
    @Override public boolean mouseScrolled(double x, double y, double amount) {
        if (canScroll() && !draggingBar && detail.maximumRow > 0 && x >= detail.panel.x && x < detail.panel.x + detail.panel.width
                && y >= detail.contentTop && y < detail.contentTop + detail.trackHeight) {
            changeRow(firstRow + (amount > 0 ? -1 : amount < 0 ? 1 : 0));
            return true;
        }
        return super.mouseScrolled(x, y, amount);
    }
    @Override public boolean mouseClicked(double x, double y, int button) {
        int end = detail.panel.x + detail.panel.width;
        if (button == 0 && canScroll() && detail.maximumRow > 0 && x >= end - 17 && x < end - 4
                && y >= detail.contentTop && y < detail.contentTop + detail.trackHeight) {
            draggingBar = true;
            int thumb = detail.thumbY(firstRow);
            barGrab = y >= thumb && y < thumb + detail.thumbHeight() ? y - thumb : detail.thumbHeight() / 2.0;
            changeRow(detail.rowAtPointer(y, barGrab));
            return true;
        }
        return super.mouseClicked(x, y, button);
    }
    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (draggingBar && button == 0) { changeRow(detail.rowAtPointer(y, barGrab)); return true; }
        return super.mouseDragged(x, y, button, dx, dy);
    }
    @Override public boolean mouseReleased(double x, double y, int button) {
        if (draggingBar && button == 0) { draggingBar = false; return true; }
        return super.mouseReleased(x, y, button);
    }
    @Override public boolean shouldPause() { return false; }
    @Override public void render(DrawContext draw, int mx, int my, float delta) {
        beforeDetailsRender();
        var panel = detail.panel;
        draw.fill(0, 0, width, height, 0x88100D17);
        LilacWidgets.surface(draw, panel.x, panel.y, panel.width, panel.bottom - panel.y, SettingsLayout.PANEL);
        draw.drawText(textRenderer, textRenderer.trimToWidth(title.getString(), panel.width - 195), panel.x + 37, panel.y + 13, SettingsLayout.TEXT, false);
        draw.fill(panel.x + 12, detail.contentTop - 9, panel.x + panel.width - 12, detail.contentTop - 8, 0xFF302B38);
        for (int i = firstEntry(); i < endEntry(); i++) {
            int x = cellX(i), y = cellY(i);
            LilacWidgets.surface(draw, x, y, detail.cellWidth, DetailLayout.TILE_HEIGHT, 0xFF1C1B21);
            Text label = entryLabel(i);
            draw.drawText(textRenderer, textRenderer.trimToWidth(label.getString(), detail.cellWidth - 16), x + 8, y + 9, SettingsLayout.TEXT, false);
        }
        if (detail.maximumRow > 0) {
            int x = panel.x + panel.width - 11;
            LilacWidgets.surface(draw,x,detail.contentTop,2,detail.trackHeight,0xFF39323F);
            LilacWidgets.surface(draw, x - 1, detail.thumbY(firstRow), 4, detail.thumbHeight(), draggingBar ? SettingsLayout.ACCENT : 0xFF9E8CAB);
        }
        renderFooter(draw);
        super.render(draw, mx, my, delta);
    }
}
