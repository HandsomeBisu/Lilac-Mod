package dev.lilac.fabric;

import dev.lilac.core.*;
import dev.lilac.ui.SettingsLayout;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

/** Typed module options, using the same Lilac controls and live color editor as HUD styles. */
final class ModuleOptionsScreen extends DetailScreen implements HudStylePreviewScreen {
    private final Screen parent;
    private final ClientConfig config;
    private final HudModule module;
    private final ModuleEdit edit;
    private final List<Object> rows=new ArrayList<>();
    private boolean failed;
    private ModuleValue capturing;

    ModuleOptionsScreen(Screen parent,ClientConfig config,HudModule module) {
        super(Text.translatable("lilac."+module.id));this.parent=parent;this.config=config;this.module=module;edit=new ModuleEdit(config,module);
        if(module.modes>1 && module!=HudModule.SHIELD_STATUS && module!=HudModule.PING && module!=HudModule.SPEED && module!=HudModule.ITEM_INFO)rows.add(module);
        for(HudOption option:HudOption.values())if(option.module==module && option.visible())rows.add(option);
        for(ModuleValue value:ModuleValue.values())if(value.module==module)rows.add(value);
        if(module==HudModule.ITEM_COUNTER || module==HudModule.LIGHT_LEVEL)rows.add("items");
        if(module==HudModule.CROSSHAIR){rows.add("draw_normal");rows.add("draw_reachable");}
    }
    private void change(HudSettings next){edit.change(next,Util.getMeasuringTimeMs());failed=false;}
    private void save(){try{edit.save();failed=false;}catch(IOException e){failed=true;LilacClient.LOG.error("Could not save module options",e);}}
    @Override protected void init(){
        initDetails(rows.size(),false);
        int left=detail.panel.x,top=detail.panel.y,w=detail.panel.width;
        backButton();
        addDrawableChild(new LilacWidgets.Toggle(left+w-128,top+7,Text.translatable("lilac.enabled"),()->edit.target().enabled,()->change(edit.target().enabled(!edit.target().enabled))));
        button(left+w-84,top+6,76,Text.translatable("lilac.reset"),()->{change(module.defaults().enabled(edit.target().enabled));save();clearAndInit();});
        for(int i=firstEntry();i<endEntry();i++){
            Object row=rows.get(i);int y=controlY(i),x=controlX(i),control=controlWidth();
            if(row instanceof HudOption option){
                tileToggle(i,()->edit.target().option(option),()->change(edit.target().option(option,!edit.target().option(option))));
            }else if(row instanceof ModuleValue value){
                if(value.color)button(x,y,control,Text.literal(HudStyle.hex(edit.target().value(value))),()->client.setScreen(new HudColorScreen(this,config,module,edit,value)));
                else if(value.keybind())button(x,y,control,capturing==value?Text.translatable("lilac.zoom.capture"):keyName(edit.target().value(value)),()->{capturing=value;clearAndInit();});
                else if(value.choices.length>0)button(x,y,control,Text.translatable(value.key()+"."+value.choices[edit.target().value(value)]),()->{change(edit.target().value(value,(edit.target().value(value)+1)%value.choices.length));clearAndInit();});
                else addDrawableChild(new LilacWidgets.Slider(x,y,control,Text.translatable(value.key()),value.min,value.max,1,edit.target().value(value),value.unit,n->change(edit.target().value(value,n)),n->save()){
                    @Override protected String formattedValue(){ModuleValue key=(ModuleValue)row;if(key.name().endsWith("_ALPHA")&&key.max==255)return Math.round(current()*100/255f)+"%";if(key==ModuleValue.BLOCK_LINE_WIDTH)return java.math.BigDecimal.valueOf(current(),1).stripTrailingZeros().toPlainString()+" px";return super.formattedValue();}
                });
            }else if(row instanceof String action){if(action.equals("items"))button(x,y,control,Text.literal(Integer.toString(edit.target().selectedItems().size())),()->client.setScreen(new ItemSelectScreen(this,module,edit)));else button(x,y,control,Text.translatable("lilac.crosshair.draw"),()->client.setScreen(new CrosshairEditorScreen(this,edit,action.equals("draw_reachable"))));}
            else button(x,y,control,Text.translatable("lilac."+module.id+".mode"+edit.target().mode),()->{change(edit.target().mode((edit.target().mode+1)%module.modes));clearAndInit();});
        }
    }
    private Text keyName(int key){return key<0?Text.translatable("key.keyboard.unknown"):InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText();}
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(capturing!=null){
            if(key==GLFW.GLFW_KEY_ESCAPE){capturing=null;clearAndInit();return true;}
            int next=key==GLFW.GLFW_KEY_DELETE||key==GLFW.GLFW_KEY_BACKSPACE?-1:key;
            if(next>=0)for(var binding:client.options.allKeys)if(binding.getBoundKeyTranslationKey().equals(InputUtil.Type.KEYSYM.createFromCode(next).getTranslationKey()))return true;
            change(edit.target().value(capturing,next));capturing=null;save();clearAndInit();return true;
        }
        return super.keyPressed(key,scan,mods);
    }
    @Override protected boolean canScroll(){return capturing==null;}
    @Override public HudModule previewModule(){return module;}
    @Override public void updateHudPreview(){edit.preview();}
    @Override public void finishHudPreview(){save();edit.clear();}
    @Override public void removed(){finishHudPreview();}
    @Override public void close(){save();client.setScreen(parent);}
    @Override public void tick(){if(!failed && edit.ready(Util.getMeasuringTimeMs()))save();}
    @Override protected Text entryLabel(int entry){
        Object row=rows.get(entry);String key=row instanceof HudOption?((HudOption)row).key():row instanceof ModuleValue?((ModuleValue)row).key():row instanceof String action?action.equals("items")?"lilac.select_items":action.equals("draw_normal")?"lilac.crosshair.normal":"lilac.crosshair.target":"lilac.format";
        return Text.translatable(key);
    }
    @Override protected void beforeDetailsRender(){updateHudPreview();}
    @Override protected void renderFooter(DrawContext draw){
        int left=detail.panel.x,w=detail.panel.width,y=detail.footerY;
        if(failed){footerError(draw,Text.translatable("lilac.save_failed"));return;}
        if(module==HudModule.CROSSHAIR){draw.draw();draw.enableScissor(left+12,y,left+w-20,y+24);float scale=(float)Math.min(1,18.0/Math.max(15,edit.target().value(ModuleValue.CROSS_SIZE)*3));LilacCrosshair.preview(draw,edit.target(),left+w/2f-25,y+12,scale,false);LilacCrosshair.preview(draw,edit.target(),left+w/2f+25,y+12,scale,true);draw.disableScissor();}
    }
}

