package dev.lilac.fabric;

import dev.lilac.core.*;
import dev.lilac.ui.SettingsLayout;
import java.util.*;
import java.io.IOException;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.*;
import net.minecraft.potion.PotionUtil;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

final class ItemSelectScreen extends Screen implements HudStylePreviewScreen {
    record Entry(String id,ItemStack stack){}
    private final Screen parent;private final HudModule module;private final ModuleEdit edit;
    private final List<Entry> all=new ArrayList<>(),shown=new ArrayList<>();
    private int left,top,w,offset;private TextFieldWidget search;private boolean failed;
    ItemSelectScreen(Screen parent,HudModule module,ModuleEdit edit){
        super(Text.translatable("lilac.select_items"));this.parent=parent;this.module=module;this.edit=edit;
        for(var item:Registries.ITEM){if(item==Items.AIR || module==HudModule.ITEM_COUNTER && (item==Items.POTION || item==Items.SPLASH_POTION || item==Items.LINGERING_POTION || item==Items.TIPPED_ARROW))continue;all.add(new Entry(Registries.ITEM.getId(item).toString(),new ItemStack(item)));}
        if(module==HudModule.ITEM_COUNTER)for(var potion:Registries.POTION){
            String id=Registries.POTION.getId(potion).toString();if(id.equals("minecraft:empty"))continue;
            for(Item item:new Item[]{Items.POTION,Items.SPLASH_POTION,Items.LINGERING_POTION,Items.TIPPED_ARROW})all.add(new Entry(Registries.ITEM.getId(item)+"$"+id,PotionUtil.setPotion(new ItemStack(item),potion)));
        }
    }
    static ItemStack stack(String id){
        String[] parts=id.split("\\$",2);Identifier key=Identifier.tryParse(parts[0]);if(key==null || !Registries.ITEM.containsId(key))return ItemStack.EMPTY;
        ItemStack stack=new ItemStack(Registries.ITEM.get(key));
        if(parts.length>1){Identifier potion=Identifier.tryParse(parts[1]);if(potion==null || !Registries.POTION.containsId(potion))return ItemStack.EMPTY;PotionUtil.setPotion(stack,Registries.POTION.get(potion));}
        return stack;
    }
    static boolean matches(ItemStack item,String selected){ItemStack sample=stack(selected);return !sample.isEmpty() && item.isOf(sample.getItem()) && (!selected.contains("$") || PotionUtil.getPotion(item)==PotionUtil.getPotion(sample));}
    private void save(){try{edit.save();failed=false;}catch(IOException e){failed=true;LilacClient.LOG.error("Could not save selected items",e);}}
    @Override protected void init(){
        textRenderer=LilacFonts.renderer();w=Math.min(430,width-24);left=(width-w)/2;top=Math.max(4,(height-270)/2);
        String query=search==null?"":search.getText();
        addDrawableChild(new LilacWidgets.Button(left+8,top+6,22,22,Text.literal("‹"),false,b->close()));
        search=addDrawableChild(new TextFieldWidget(textRenderer,left+12,top+38,w-24,16,Text.translatable("lilac.search")));
        search.setDrawsBackground(false);search.setText(query);search.setPlaceholder(Text.translatable("lilac.search"));search.setChangedListener(value->{offset=0;rebuild();});
        rebuild();
    }
    private void rebuild(){
        shown.clear();String query=search.getText().toLowerCase(Locale.ROOT);
        for(Entry item:all)if((item.id+" "+item.stack.getName().getString()).toLowerCase(Locale.ROOT).contains(query))shown.add(item);
        offset=Math.max(0,Math.min(offset,Math.max(0,shown.size()-8)));
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        if(button==0 && x>=left+8 && x<left+w-14 && y>=top+60 && y<top+252){
            int index=offset+(int)(y-top-60)/24;if(index<shown.size()){
                String id=shown.get(index).id;List<String> next=new ArrayList<>(edit.target().selectedItems());if(!next.remove(id))next.add(id);
                edit.change(edit.target().selectedItems(next),Util.getMeasuringTimeMs());failed=false;return true;
            }
        }return super.mouseClicked(x,y,button);
    }
    @Override public boolean mouseScrolled(double x,double y,double amount){offset+=amount>0?-3:amount<0?3:0;rebuild();return true;}
    @Override public boolean shouldPause(){return false;}
    @Override public HudModule previewModule(){return module;}
    @Override public void updateHudPreview(){edit.preview();}
    @Override public void finishHudPreview(){save();edit.clear();}
    @Override public void removed(){finishHudPreview();}
    @Override public void close(){save();client.setScreen(parent);}
    @Override public void tick(){search.tick();if(!failed && edit.ready(Util.getMeasuringTimeMs()))save();}
    @Override public void render(DrawContext draw,int mx,int my,float delta){
        updateHudPreview();draw.fill(0,0,width,height,0x88100D17);LilacWidgets.surface(draw,left,top,w,270,SettingsLayout.PANEL);
        draw.drawText(textRenderer,title,left+38,top+13,SettingsLayout.TEXT,false);LilacWidgets.surface(draw,left+8,top+33,w-16,24,SettingsLayout.ROW);
        for(int i=offset;i<Math.min(offset+8,shown.size());i++){
            Entry item=shown.get(i);int y=top+60+(i-offset)*24;boolean selected=edit.target().selectedItems().contains(item.id);
            LilacWidgets.surface(draw,left+8,y,w-24,22,selected?SettingsLayout.MENU_ACCENT:0x99100D15);draw.drawItem(item.stack,left+11,y+3);
            draw.drawText(textRenderer,textRenderer.trimToWidth(item.stack.getName().getString(),w-80),left+34,y+7,SettingsLayout.TEXT,false);
            draw.drawText(textRenderer,selected?"✓":"",left+w-42,y+7,SettingsLayout.TEXT,false);
        }
        if(shown.size()>8){int thumb=Math.max(12,192*8/shown.size()),y=top+60+(192-thumb)*offset/(shown.size()-8);draw.fill(left+w-12,top+60,left+w-9,top+252,SettingsLayout.ROW);draw.fill(left+w-12,y,left+w-9,y+thumb,SettingsLayout.ACCENT);}
        if(failed)draw.drawText(textRenderer,Text.translatable("lilac.save_failed"),left+12,top+256,0xFFFFB6B6,false);
        super.render(draw,mx,my,delta);
    }
}
