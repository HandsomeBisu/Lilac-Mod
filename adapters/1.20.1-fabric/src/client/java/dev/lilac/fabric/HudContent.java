package dev.lilac.fabric;

import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

/** Immutable tick snapshot shared by the normal HUD and its editor. */
final class HudContent {
    record Decoration(Identifier texture, boolean right, int secondaryColor, boolean titleShadow, boolean secondaryShadow,
                      int keyStart,int keyEnd,int keyColor,int iconPosition) {
        Decoration(Identifier texture,boolean right,int secondaryColor,boolean titleShadow,boolean secondaryShadow,int keyStart,int keyEnd,int keyColor){this(texture,right,secondaryColor,titleShadow,secondaryShadow,keyStart,keyEnd,keyColor,2);}
    }
    record Row(ItemStack item, StatusEffect effect, BlockState block, List<String> lines, int iconSize, Decoration decoration, net.minecraft.text.Text formatted) {
        Row(ItemStack item,StatusEffect effect,BlockState block,List<String> lines,int iconSize,Decoration decoration){this(item,effect,block,lines,iconSize,decoration,null);}
        Row(ItemStack item,StatusEffect effect,BlockState block,List<String> lines,int iconSize){this(item,effect,block,lines,iconSize,null);}
        Row {
            formatted=formatted==null?null:formatted.copy();
            item = item.copy();
            lines = List.copyOf(lines);
        }
        boolean icon() { return iconSize>0; }
    }

    record Cell(String id, String label, int x, int y, int width, int height) {}
    record Slot(ItemStack item, int x, int y, boolean count, boolean durability,int size,int background,int border) {
        Slot(ItemStack item,int x,int y,boolean count,boolean durability){this(item,x,y,count,durability,16,0,0);}
        Slot { item = item.copy(); }
    }
    final List<Slot> slots;
    record Compass(int width,int degrees,int style,int marker,int markerColor){}
    final Compass compass;
    record Fade(long started,int delayTenths,boolean enabled){
        float opacity(long now){return (float)dev.lilac.core.ItemInfoVisibility.opacityAt(started,now,enabled,delayTenths,false);}
    }
    final Fade fade;
    final int gridWidth, gridHeight;
    final List<Cell> cells;
    final List<Row> rows;
    final boolean horizontal, separate;

    HudContent(List<Row> rows, boolean horizontal, boolean separate) {
        this(rows, horizontal, separate, List.of());
    }

    private HudContent(List<Row> rows, boolean horizontal, boolean separate, List<Cell> cells) {
        this(rows, horizontal, separate, cells, List.of(), 0, 0);
    }

    private HudContent(List<Row> rows, boolean horizontal, boolean separate, List<Cell> cells, List<Slot> slots, int gridWidth, int gridHeight) {
        this(rows,horizontal,separate,cells,slots,gridWidth,gridHeight,null);
    }
    private HudContent(List<Row> rows,boolean horizontal,boolean separate,List<Cell> cells,List<Slot> slots,int gridWidth,int gridHeight,Compass compass){
        this(rows,horizontal,separate,cells,slots,gridWidth,gridHeight,compass,null);
    }
    private HudContent(List<Row> rows,boolean horizontal,boolean separate,List<Cell> cells,List<Slot> slots,int gridWidth,int gridHeight,Compass compass,Fade fade){
        this.fade=fade;
        this.compass=compass;
        this.slots = List.copyOf(slots);
        this.gridWidth = gridWidth;
        this.gridHeight = gridHeight;
        this.cells = List.copyOf(cells);
        this.rows = List.copyOf(rows);
        this.horizontal = horizontal;
        this.separate = separate;
    }

    HudContent fading(long started,int delay,boolean enabled){return new HudContent(rows,horizontal,separate,cells,slots,gridWidth,gridHeight,compass,new Fade(started,delay,enabled));}
    HudContent editing(){return new HudContent(rows,horizontal,separate,cells,slots,gridWidth,gridHeight,compass,null);}
    float opacity(long now){return fade==null?1:fade.opacity(now);}
    boolean isEmpty(){return compass==null && slots.isEmpty() && cells.isEmpty() && rows.stream().noneMatch(row->row.icon() || row.lines().stream().anyMatch(line->!line.isBlank()));}

    static HudContent keys(List<Cell> cells) { return new HudContent(List.of(), false, false, cells); }
    static HudContent compass(Compass compass){return new HudContent(List.of(),false,false,List.of(),List.of(),0,0,compass);}
    static HudContent inventory(List<Slot> slots, int width, int height) {
        return new HudContent(List.of(), false, false, List.of(), slots, width, height);
    }
    static HudContent inventory(List<Slot> slots,int width,int height,List<Row> rows){return new HudContent(rows,false,false,List.of(),slots,width,height);}
    static HudContent text(String value) {
        return new HudContent(value.isEmpty() ? List.of() :
                List.of(new Row(ItemStack.EMPTY, null, null, List.of(value.split("\n", -1)), 0)), false, false);
    }

    String text() {
        if(compass!=null)return "N   NE   E   SE   S   SW   W   NW";
        if (!slots.isEmpty()) return net.minecraft.text.Text.translatable("lilac.inventory_occupied", slots.stream().filter(slot -> !slot.item().isEmpty()).count()).getString();
        if (!cells.isEmpty()) return cells.stream().map(Cell::label).collect(java.util.stream.Collectors.joining(" "));
        return rows.stream().map(row -> String.join("\n", row.lines())).collect(java.util.stream.Collectors.joining("\n"));
    }
}


