package dev.lilac.fabric;

import dev.lilac.core.ClientConfig;
import dev.lilac.core.HudModule;
import dev.lilac.core.HudPlacement;
import dev.lilac.ui.SettingsLayout;
import dev.lilac.ui.HudSnapLayout;
import java.io.IOException;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

final class HudMenu extends Screen {
    private final ClientConfig config;
    private final KeyBinding menu;
    private boolean ignoreRelease, dragging, failed;
    private int grabX, grabY;
    private HudPlacement draft;
    private HudModule selected = HudModule.FPS;
    private ButtonWidget settings, presets;
    private final java.util.Map<HudModule, ButtonWidget> removeButtons = new java.util.EnumMap<>(HudModule.class);
    private int indicatorX, indicatorY;
    private HudBox resizeStart;
    private HudBox dragBox;
    private HudPlacement startPlacement;
    private double startMouseX, startMouseY;
    private boolean west, north;
    private long opened;
    private final java.util.List<HudSnapLayout.Rect> obstacles=new java.util.ArrayList<>();
    private final java.util.Map<HudModule,HudBox> stationary=new java.util.EnumMap<>(HudModule.class);
    private boolean placementBlocked;

    HudMenu(ClientConfig config, KeyBinding menu, boolean held) {
        super(Text.translatable("lilac.editor"));
        this.config = config;
        this.menu = menu;
        ignoreRelease = held;
    }

    @Override
    protected void init() {
        textRenderer = LilacFonts.renderer();
        opened = Util.getMeasuringTimeMs();
        draft = config.hud(selected).placement;
        dragging = false;
        resizeStart = null;
        obstacles.clear();stationary.clear();placementBlocked=false;
        settings = button("key.lilac.settings", "key.lilac.settings", 126, 26,
                b -> client.setScreen(new SettingsScreen(config, menu, false)));
        settings.setPosition((width - settings.getWidth()) / 2, height / 2 - 3);
        presets=button("lilac.presets","lilac.presets",126,22,b->client.setScreen(new PresetScreen(this,config)));
        removeButtons.clear();
        for (HudModule module : HudModule.values()) {
            ButtonWidget remove = new ButtonWidget(0, 0, 14, 14, Text.translatable("lilac.remove"),
                    b -> removeHud(module), message -> Text.literal(HudValues.label(module)).append(" ").append(Text.translatable("lilac.remove"))) {
                @Override public void renderButton(DrawContext draw, int mx, int my, float delta) {
                    LilacWidgets.surface(draw, getX(), getY(), 14, 14, isSelected() ? 0xFF983E49 : 0xE62A272D);
                    draw.drawText(textRenderer, "×", getX() + (14 - textRenderer.getWidth("×")) / 2,
                            getY() + 3, isSelected() ? 0xFFFFFFFF : 0xFFFFA5AD, false);
                }
            };
            remove.setTooltip(Tooltip.of(Text.literal(HudValues.label(module)).append(" ").append(Text.translatable("lilac.remove"))));
            removeButtons.put(module, addDrawableChild(remove));
        }
        arrange(HudBox.editor(client, selected, config.hud(selected).placed(draft)));
    }

    private ButtonWidget button(String caption, String hint, int w, int h, ButtonWidget.PressAction action) {
        Text label = Text.translatable(hint);
        ButtonWidget widget = new ButtonWidget(0, 0, w, h, Text.translatable(caption), action,
                message -> label.copy()) {
            @Override
            public void renderButton(DrawContext draw, int mx, int my, float delta) {
                int x = getX(), y = getY();
                int border = isSelected() ? SettingsLayout.ACCENT : 0xFF5B5065;
                LilacWidgets.surface(draw,x,y,getWidth(),getHeight(),border);
                RoundedSurface.fill(draw,x+1,y+1,getWidth()-2,getHeight()-2,9,
                        isSelected() ? 0xFF493658 : 0xF419171E);
                draw.drawText(textRenderer, getMessage(), x + (getWidth() - textRenderer.getWidth(getMessage())) / 2,
                        y + (getHeight() - textRenderer.fontHeight) / 2, SettingsLayout.TEXT, false);
            }
        };
        if (!caption.equals(hint)) widget.setTooltip(Tooltip.of(label));
        return addDrawableChild(widget);
    }

    private void arrange(HudBox hud) {
        int left = Math.max(0, Math.min(width - 49, hud.x));
        int top = hud.y + hud.height + 6;
        if (top + 17 > height) top = Math.max(0, hud.y - 23);
        indicatorX = left;
        indicatorY = top;
        int centerY = height / 2 - 3;
        boolean crossesMenu = hud.x < settings.getX() + settings.getWidth() && left + Math.max(49, hud.width) > settings.getX()
                && Math.min(top, hud.y) < centerY + settings.getHeight() && Math.max(top + 17, hud.y + hud.height) > centerY - 29;
        if (config.hud(selected).enabled && crossesMenu) {
            centerY = Math.min(height - settings.getHeight() - 4, Math.max(top + 17, hud.y + hud.height) + 32);
        }
        settings.setY(centerY);
        presets.setPosition(settings.getX(),Math.min(height-24,centerY+32));
        for (HudModule module : HudModule.values()) {
            ButtonWidget remove = removeButtons.get(module);
            HudBox box = module == selected ? hud : stationaryBox(module);
            remove.visible = config.hud(module).enabled && !box.empty && !dragging;
            int buttonX = box.x + box.width + 4;
            int buttonY = box.y;
            if (buttonX + 14 > width) {
                buttonX = Math.max(0, box.x + box.width - 14);
                buttonY = box.y + box.height + 4;
                if (buttonY + 14 > height) buttonY = Math.max(0, box.y - 18);
            }
            remove.setPosition(Math.max(0, Math.min(width - 14, buttonX)), Math.max(0, Math.min(height - 14, buttonY)));
        }
    }

    private void removeHud(HudModule module) {
        try {
            config.setHud(module, config.hud(module).enabled(false));
            failed = false;
            arrange(preview());
            setFocused(settings);
        } catch (IOException failure) { report(failure); }
    }

    private void report(IOException failure) {
        failed = true;
        LilacClient.LOG.error("Could not save HUD settings", failure);
    }

    private void commit() {
        try {
            config.setHud(selected, config.hud(selected).placed(draft));
            failed = false;
        } catch (IOException failure) {
            draft = config.hud(selected).placement;
            report(failure);
        }
    }

    private HudBox preview() {
        return dragging ? dragBox.placed(config.hud(selected).placed(draft)) : HudBox.editor(client, selected, config.hud(selected).placed(draft));
    }

    private static boolean atCorner(int x, int y, double mx, double my) {
        return Math.abs(mx - x) <= 3 && Math.abs(my - y) <= 3;
    }
    private static HudSnapLayout.Rect bounds(HudBox box){return new HudSnapLayout.Rect(box.x,box.y,box.width,box.height);}
    private HudBox stationaryBox(HudModule module){return dragging && stationary.containsKey(module)?stationary.get(module):HudBox.editor(client,module,config.hud(module));}
    private void captureObstacles(){
        obstacles.clear();stationary.clear();
        for(HudModule other:HudModule.values())if(other!=selected && other.rendersHud() && config.hud(other).enabled){
            HudBox box=HudBox.editor(client,other,config.hud(other));
            if(!box.empty){stationary.put(other,box);obstacles.add(bounds(box));}
        }
    }

    private boolean overHud(HudBox hud, double mx, double my) {
        return config.hud(selected).enabled && mx >= hud.x && mx < hud.x + hud.width
                && my >= hud.y && my < hud.y + hud.height;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (button != 0) return false;
        HudBox hud = null;
        HudModule[] modules = HudModule.values();
        for (int i = modules.length - 1; i >= 0; i--) {
            HudModule candidate = modules[i];
            if (!config.hud(candidate).enabled) continue;
            HudBox box = HudBox.editor(client, candidate, config.hud(candidate));
            if (box.empty) continue;
            if (mx >= box.x - 3 && mx <= box.x + box.width + 2 && my >= box.y - 3 && my <= box.y + box.height + 2) {
                selected = candidate;
                draft = config.hud(selected).placement;
                hud = box;
                break;
            }
        }
        if (hud == null) return false;
        startPlacement=draft;placementBlocked=false;captureObstacles();
        west = mx < hud.x + hud.width / 2.0;
        north = my < hud.y + hud.height / 2.0;
        if (atCorner(west ? hud.x : hud.x + hud.width - 1, north ? hud.y : hud.y + hud.height - 1, mx, my)) {
            resizeStart = hud;
            startMouseX = mx;
            startMouseY = my;
        } else if (!overHud(hud, mx, my)) {
            return false;
        }
        grabX = (int)mx - hud.x;
        grabY = (int)my - hud.y;
        dragBox = hud;
        dragging = true;
        arrange(hud);
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (!dragging || button != 0) return super.mouseDragged(mx, my, button, dx, dy);
        HudBox hud = preview();
        HudSnapLayout.Result result;
        if (resizeStart != null) {
            HudPlacement proposed = startPlacement.resized(mx - startMouseX, my - startMouseY, west, north,
                    resizeStart.baseWidth, resizeStart.baseHeight, width, height);
            result=HudSnapLayout.resize(bounds(resizeStart),resizeStart.baseWidth,resizeStart.baseHeight,proposed.percent,west,north,width,height,obstacles);
            if(result.valid)draft=new HudPlacement(0,0,result.percent).moved(result.bounds.x,result.bounds.y,width-result.bounds.width,height-result.bounds.height);
        } else {
            result=HudSnapLayout.move((int)mx-grabX,(int)my-grabY,hud.width,hud.height,width,height,obstacles);
            if(result.valid)draft=draft.moved(result.bounds.x,result.bounds.y,width-hud.width,height-hud.height);
        }
        placementBlocked=!result.valid;
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragging && button == 0) {
            captureObstacles();
            mouseDragged(mx, my, button, 0, 0);
            dragging = false;
            resizeStart = null;
            if(!placementBlocked)commit();else draft=startPlacement;
            obstacles.clear();stationary.clear();
            arrange(HudBox.editor(client, selected, config.hud(selected).placed(draft)));
            return true;
        }
        if (menu.matchesMouse(button)) return releaseMenu();
        return super.mouseReleased(mx, my, button);
    }

    private boolean releaseMenu() {
        if (!ignoreRelease) close();
        ignoreRelease = false;
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scanCode, int modifiers) {
        if (menu.matchesKey(key, scanCode)) return releaseMenu();
        return super.keyReleased(key, scanCode, modifiers);
    }

    @Override
    public void close() {
        if (dragging && !placementBlocked) commit();
        super.close();
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void render(DrawContext draw, int mx, int my, float delta) {
        float fade = Math.min(1f, (Util.getMeasuringTimeMs() - opened) / 130f);
        draw.fillGradient(0, 0, width, height, ((int)(85 * fade) << 24) | 0x14101D,
                ((int)(112 * fade) << 24) | 0x110F15);
        HudBox hud = preview();
        arrange(hud);
        for (HudModule module : HudModule.values()) {
            if (module == selected || !config.hud(module).enabled) continue;
            HudBox box = stationaryBox(module);
            if (box.empty) continue;
            box.draw(draw);
            draw.drawBorder(box.x, box.y, box.width, box.height, 0xB0C0C0C0);
            for (int i = 0; i < 4; i++) {
                int x = box.x + (i % 2) * (box.width - 1), y = box.y + (i / 2) * (box.height - 1);
                draw.fill(x - 2, y - 2, x + 3, y + 3, 0xFFE8E8E8);
            }
        }
        if (config.hud(selected).enabled && !hud.empty) {
            hud.draw(draw);
            draw.drawBorder(hud.x, hud.y, hud.width, hud.height,
                    placementBlocked?0xFFFF7777:dragging || overHud(hud, mx, my) ? 0xFFFFFFFF : 0xB0C0C0C0);
            if(dragging && !placementBlocked)drawSnapGuides(draw,hud);
            for (int i = 0; i < 4; i++) {
                int x = hud.x + (i % 2) * (hud.width - 1);
                int y = hud.y + (i / 2) * (hud.height - 1);
                draw.fill(x - 2, y - 2, x + 3, y + 3, 0xFFE8E8E8);
                draw.fill(x - 1, y - 1, x + 2, y + 2, atCorner(x, y, mx, my) ? 0xFFFFFFFF : 0xFF303030);
            }
            if (!dragging || resizeStart != null) {
                int x = indicatorX, y = indicatorY;
                LilacWidgets.surface(draw,x,y,29,17,0xDD19171E);
                draw.drawCenteredTextWithShadow(textRenderer, draft.percent + "%", x + 14, y + 5, SettingsLayout.ACCENT);
            }
        }
        // Hide the centre controls during a drag so the destination stays visible.
        settings.visible = !dragging;presets.visible=!dragging;
        if (!dragging) {
            int cx = width / 2, cy = settings.getY() - 18;
            for (int i = 0; i < 4; i++) {
                int x = cx - 9 + (i % 2) * 9, y = cy - 9 + (i / 2) * 9;
                draw.fill(x + 2, y, x + 6, y + 8, SettingsLayout.ACCENT);
                draw.fill(x, y + 2, x + 8, y + 6, SettingsLayout.ACCENT);
            }
        }
        if (failed) draw.drawCenteredTextWithShadow(textRenderer, Text.translatable("lilac.save_failed"),
                width / 2, height - 20, SettingsLayout.ACCENT);
        else if(placementBlocked)draw.drawCenteredTextWithShadow(textRenderer,Text.translatable("lilac.editor.no_space"),width/2,height-20,0xFFFFA5AD);
        super.render(draw, mx, my, delta);
    }
    private void drawSnapGuides(DrawContext draw,HudBox hud){
        int color=0xA0CEB5F3;
        for(HudSnapLayout.Rect other:obstacles){
            boolean vertical=hud.y<other.bottom() && hud.y+hud.height>other.y;
            boolean horizontal=hud.x<other.right() && hud.x+hud.width>other.x;
            if(vertical && (hud.x+hud.width+HudSnapLayout.GAP==other.x || other.right()+HudSnapLayout.GAP==hud.x)){
                int x=hud.x<other.x?hud.x+hud.width+HudSnapLayout.GAP/2:hud.x-HudSnapLayout.GAP/2;
                draw.fill(x,Math.max(0,Math.min(hud.y,other.y)-3),x+1,Math.min(height,Math.max(hud.y+hud.height,other.bottom())+3),color);
            }
            if(horizontal && (hud.y+hud.height+HudSnapLayout.GAP==other.y || other.bottom()+HudSnapLayout.GAP==hud.y)){
                int y=hud.y<other.y?hud.y+hud.height+HudSnapLayout.GAP/2:hud.y-HudSnapLayout.GAP/2;
                draw.fill(Math.max(0,Math.min(hud.x,other.x)-3),y,Math.min(width,Math.max(hud.x+hud.width,other.right())+3),y+1,color);
            }
        }
    }
}











