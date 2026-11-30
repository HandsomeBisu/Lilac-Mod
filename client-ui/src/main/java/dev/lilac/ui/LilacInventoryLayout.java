package dev.lilac.ui;

/** reference inventory HUD: 27 main slots, 12-unit holders and 8-unit icons. */
public final class LilacInventoryLayout {
    public final int width,height;
    private final boolean vertical;
    public LilacInventoryLayout(boolean vertical){this.vertical=vertical;width=vertical?36:108;height=vertical?108:36;}
    public int slot(int i){if(i<0 || i>=27)throw new IllegalArgumentException();return i+9;}
    public int x(int i){return (vertical?2-i/9:i%9)*12+2;}
    public int y(int i){return (vertical?i%9:i/9)*12+2;}
}
