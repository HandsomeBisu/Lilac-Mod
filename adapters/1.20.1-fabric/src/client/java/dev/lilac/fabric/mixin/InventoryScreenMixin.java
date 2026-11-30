package dev.lilac.fabric.mixin;

import dev.lilac.fabric.InventoryEnhancements;
import dev.lilac.core.HudOption;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(HandledScreen.class)
public abstract class InventoryScreenMixin extends Screen {
    @Shadow protected int x;
    @Shadow protected int y;
    @Shadow protected int backgroundWidth;
    @Shadow protected Slot focusedSlot;
    @Unique private TextFieldWidget lilacSearch;
    protected InventoryScreenMixin(Text title){super(title);}
    @Inject(method="init",at=@At("TAIL"))
    private void lilacInit(CallbackInfo ci){
        lilacSearch=null;if(!InventoryEnhancements.searching())return;
        int top=Math.max(4,y-23);
        lilacSearch=new TextFieldWidget(dev.lilac.fabric.FontAccess.renderer(),x+4,top+5,backgroundWidth-8,14,Text.translatable("lilac.search"));
        lilacSearch.setDrawsBackground(false);lilacSearch.setPlaceholder(Text.translatable("lilac.search"));lilacSearch.setMaxLength(64);
        if(InventoryEnhancements.settings().option(HudOption.INVENTORY_SEARCH_RESET))InventoryEnhancements.query("");
        lilacSearch.setText(InventoryEnhancements.query());lilacSearch.setChangedListener(InventoryEnhancements::query);addDrawableChild(lilacSearch);
        if(InventoryEnhancements.settings().option(HudOption.INVENTORY_SEARCH_AUTO))setInitialFocus(lilacSearch);
    }
    @Inject(method="render",at=@At("HEAD"))
    private void lilacSearchPanel(DrawContext draw,int mx,int my,float delta,CallbackInfo ci){
        if(lilacSearch!=null && InventoryEnhancements.searching())draw.fill(lilacSearch.getX()-4,lilacSearch.getY()-4,lilacSearch.getX()+lilacSearch.getWidth()+4,lilacSearch.getY()+18,0xEE15121B);
    }
    @Inject(method="drawSlot",at=@At("TAIL"))
    private void lilacSlot(DrawContext draw,Slot slot,CallbackInfo ci){InventoryEnhancements.decorate(draw,slot,focusedSlot);}
    @Inject(method="keyPressed",at=@At("HEAD"),cancellable=true)
    private void lilacKeys(int key,int scan,int mods,CallbackInfoReturnable<Boolean> ci){
        if(lilacSearch!=null && lilacSearch.isFocused()){
            if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE){setFocused(null);lilacSearch.setFocused(false);}else lilacSearch.keyPressed(key,scan,mods);
            ci.setReturnValue(true);
        }
    }
}
