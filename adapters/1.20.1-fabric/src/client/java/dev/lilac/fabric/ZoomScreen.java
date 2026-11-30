package dev.lilac.fabric;

import dev.lilac.core.*;
import dev.lilac.ui.SettingsLayout;
import java.util.*;
import java.io.IOException;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

/** Full reference zoom controls using Lilac's shared switches, sliders and scrolling surface. */
final class ZoomScreen extends DetailScreen {
    private final Screen parent;
    private final ClientConfig config;
    private ZoomSettings target;
    private boolean dirty,failed;
    private KeyBinding capturing;
    private Text error=Text.empty();
    private long changed;
    private final List<Object> rows=List.of("mode","key",ZoomValue.START,ZoomValue.SENSITIVITY_MODE,ZoomValue.SENSITIVITY,
        ZoomOption.SCROLL,ZoomValue.SCROLL_AMOUNT,ZoomOption.SMOOTH_SCROLL,"in","out",ZoomValue.KEY_AMOUNT,
        ZoomOption.SMOOTH_ZOOM,ZoomValue.DURATION,ZoomValue.EASING,ZoomOption.SMOOTH_MOVEMENT,
        ZoomValue.REQUIREMENT,ZoomValue.TEXTURE,ZoomOption.SOUNDS,ZoomValue.VOLUME);
    ZoomScreen(Screen parent,ClientConfig config){super(Text.translatable("key.lilac.zoom"));this.parent=parent;this.config=config;target=config.zoom();}
    private void change(ZoomSettings next){target=next;dirty=true;failed=false;changed=Util.getMeasuringTimeMs();}
    void finish(){if(!dirty)return;try{config.setZoom(target);dirty=false;failed=false;}catch(IOException e){failed=true;LilacClient.LOG.error("Could not save zoom settings",e);}}
    @Override protected void init(){
        initDetails(rows.size(),false);int left=detail.panel.x,top=detail.panel.y,w=detail.panel.width;
        backButton();
        addDrawableChild(new LilacWidgets.Toggle(left+w-128,top+7,Text.translatable("lilac.enabled"),()->target.enabled,()->change(target.enabled(!target.enabled))));
        button(left+w-84,top+6,76,Text.translatable("lilac.reset"),()->{change(ZoomSettings.defaults(target.enabled));finish();clearAndInit();});
        for(int i=firstEntry();i<endEntry();i++){
            Object row=rows.get(i);int y=controlY(i),x=controlX(i),cw=controlWidth();
            if(row instanceof ZoomOption option){
                tileToggle(i,()->target.option(option),()->change(target.option(option,!target.option(option))));
            }else if(row instanceof ZoomValue value){
                if(value.choices.length>0)button(x,y,cw,Text.translatable(value.key()+"."+value.choices[target.value(value)]),()->{change(target.value(value,(target.value(value)+1)%value.choices.length));clearAndInit();});
                else addDrawableChild(new LilacWidgets.Slider(x,y,cw,Text.translatable(value.key()),value.min,value.max,value.step,target.value(value),value.unit,
                    n->change(target.value(value,n)),n->finish()){@Override protected String formattedValue(){return ((ZoomValue)row).format(current());}});
            }else if(row.equals("mode")){
                button(x,y,cw,Text.translatable(target.toggle?"lilac.zoom.toggle_label":"lilac.zoom.hold_label"),()->{change(target.toggle(!target.toggle));clearAndInit();});
            }else{
                KeyBinding key=row.equals("key")?Zoom.binding():row.equals("in")?Zoom.inBinding():Zoom.outBinding();
                button(x,y,cw,capturing==key?Text.translatable("lilac.zoom.capture"):key.getBoundKeyLocalizedText(),()->{capturing=key;error=Text.empty();clearAndInit();});
            }
        }
    }
    private boolean bind(InputUtil.Key next){
        if(next.getCode()!=GLFW.GLFW_KEY_UNKNOWN)for(KeyBinding other:client.options.allKeys)if(other!=capturing && other.getBoundKeyTranslationKey().equals(next.getTranslationKey())){
            error=Text.translatable("lilac.zoom.conflict",other.getBoundKeyLocalizedText());return true;
        }
        capturing.setBoundKey(next);KeyBinding.updateKeysByCode();KeyBinding.unpressAll();client.options.write();capturing=null;error=Text.empty();clearAndInit();return true;
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(capturing!=null){
            if(key==GLFW.GLFW_KEY_ESCAPE){capturing=null;error=Text.empty();clearAndInit();return true;}
            return bind(key==GLFW.GLFW_KEY_DELETE || key==GLFW.GLFW_KEY_BACKSPACE?InputUtil.UNKNOWN_KEY:InputUtil.fromKeyCode(key,scan));
        }
        return super.keyPressed(key,scan,mods);
    }
    @Override public boolean mouseClicked(double x,double y,int b){
        if(capturing!=null)return bind(InputUtil.Type.MOUSE.createFromCode(b));
        return super.mouseClicked(x,y,b);
    }
    @Override protected boolean canScroll(){return capturing==null;}
    @Override public void tick(){if(dirty && !failed && Util.getMeasuringTimeMs()-changed>=250)finish();}
    @Override public void close(){finish();client.setScreen(parent);}
    @Override public void removed(){finish();}
    @Override protected Text entryLabel(int entry){
        Object row=rows.get(entry);String key=row instanceof ZoomValue v?v.key():row instanceof ZoomOption o?o.key():row.equals("mode")?"lilac.zoom.input_label":row.equals("key")?"lilac.zoom.key":row.equals("in")?"key.lilac.zoom_in":"key.lilac.zoom_out";
        return Text.translatable(key);
    }
    @Override protected void renderFooter(DrawContext draw){
        if(failed)footerError(draw,Text.translatable("lilac.save_failed"));
        else if(!error.getString().isEmpty())footerError(draw,error);
    }
}
