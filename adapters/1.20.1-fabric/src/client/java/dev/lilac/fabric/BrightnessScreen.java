package dev.lilac.fabric;

import dev.lilac.core.*;
import java.io.IOException;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

final class BrightnessScreen extends DetailScreen {
    private final Screen parent;
    private final ClientConfig config;
    private boolean failed, capture;
    private LilacWidgets.Slider strength;
    private static final String[] LABELS = {"lilac.enabled", "lilac.format", "lilac.brightness_strength", "key.lilac.night_vision"};
    BrightnessScreen(Screen parent,ClientConfig config) { super(Text.translatable("key.lilac.brightness")); this.parent=parent; this.config=config; }
    private void save(BrightnessSettings next) {
        try { config.setBrightness(next); failed=false; }
        catch(IOException e) { failed=true; LilacClient.LOG.error("Could not save brightness",e); }
    }
    @Override protected void init() {
        initDetails(LABELS.length,false);
        var s=config.brightness(); int x=detail.panel.x,y=detail.panel.y,w=detail.panel.width;
        backButton();
        button(x+w-85,y+6,77,Text.translatable("lilac.reset"),()->{
            flush(); save(new BrightnessSettings(config.brightness().enabled,100,1,-1)); Brightness.binding().setBoundKey(InputUtil.UNKNOWN_KEY);KeyBinding.updateKeysByCode();clearAndInit();
        });
        strength=null;
        for(int i=firstEntry();i<endEntry();i++) {
            switch(i) {
                case 0 -> tileToggle(i,()->config.brightness().enabled,()->save(config.brightness().enabled(!config.brightness().enabled)));
                case 1 -> tileButton(i,Text.translatable("lilac.brightness.mode"+s.mode),()->{
                    flush();var current=config.brightness();save(new BrightnessSettings(current.enabled,current.strength,(current.mode+1)%3,current.nightKey));clearAndInit();
                });
                case 2 -> {
                    strength=addDrawableChild(new LilacWidgets.Slider(controlX(i),controlY(i),controlWidth(),entryLabel(i),0,100,1,s.strength,"%",value->{
                        var current=config.brightness();save(new BrightnessSettings(current.enabled,value,current.mode,current.nightKey));
                    })); strength.active=s.mode==2;
                }
                case 3 -> tileButton(i,capture?Text.translatable("lilac.zoom.capture"):Brightness.binding().getBoundKeyLocalizedText(),()->{capture=true;clearAndInit();});
            }
        }
    }
    private void flush(){if(strength!=null)strength.flush();}
    @Override public boolean keyPressed(int key,int scan,int mods) {
        if(capture) {
            if(key==GLFW.GLFW_KEY_ESCAPE){capture=false;clearAndInit();return true;}
            int code=key==GLFW.GLFW_KEY_DELETE||key==GLFW.GLFW_KEY_BACKSPACE?-1:key;
            var next=code<0?InputUtil.UNKNOWN_KEY:InputUtil.fromKeyCode(key,scan);
            for(KeyBinding other:client.options.allKeys)if(code>=0&&other!=Brightness.binding()&&other.getBoundKeyTranslationKey().equals(next.getTranslationKey()))return true;
            var s=config.brightness();save(new BrightnessSettings(s.enabled,s.strength,s.mode,code));
            if(!failed){Brightness.binding().setBoundKey(next);KeyBinding.updateKeysByCode();client.options.write();}
            capture=false;clearAndInit();return true;
        }
        return super.keyPressed(key,scan,mods);
    }
    @Override protected boolean canScroll(){return !capture;}
    @Override protected void beforeScroll(){flush();}
    @Override protected Text entryLabel(int entry){return Text.translatable(LABELS[entry]);}
    @Override public void close(){flush();client.setScreen(parent);}
    @Override public void removed(){flush();}
    @Override protected void renderFooter(DrawContext draw){if(failed)footerError(draw,Text.translatable("lilac.save_failed"));}
}
