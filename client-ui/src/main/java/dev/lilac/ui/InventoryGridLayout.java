package dev.lilac.ui;

import java.util.Arrays;

/** Main inventory first, followed by the optional hotbar. No game classes. */
public final class InventoryGridLayout {
    public final int[] slots;
    public final int width, height, columns;

    public InventoryGridLayout(boolean[] occupied, boolean hotbar, boolean compact, boolean hideEmpty, int columns) {
        if (occupied.length != 36 || columns < 1 || columns > 9) throw new IllegalArgumentException("Invalid inventory grid");
        this.columns = columns;
        int[] order = new int[hotbar ? 36 : 27];
        int count = 0;
        boolean any = false;
        for (int i = 0; i < (hotbar ? 36 : 27); i++) {
            int slot = (i + 9) % 36;
            any |= occupied[slot];
            if (!compact || occupied[slot]) order[count++] = slot;
        }
        slots = Arrays.copyOf(order, hideEmpty && !any ? 0 : count);
        width = slots.length == 0 ? 0 : Math.min(columns, slots.length) * 18 - 2;
        height = slots.length == 0 ? 0 : ((slots.length + columns - 1) / columns) * 18 - 2;
    }

    public int x(int index) { return index % columns * 18; }
    public int y(int index) { return index / columns * 18; }
}
