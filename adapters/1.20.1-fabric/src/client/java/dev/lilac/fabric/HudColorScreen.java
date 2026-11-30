package dev.lilac.fabric;

import dev.lilac.core.ClientConfig;
import dev.lilac.core.HsvColor;
import dev.lilac.core.HudStyle;
import dev.lilac.core.HudModule;
import dev.lilac.core.HudStyleEdit;
import dev.lilac.ui.NoticeAnimation;
import dev.lilac.ui.SettingsLayout;
import java.io.IOException;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.text.Text;
import org.joml.Quaternionf;
import org.lwjgl.glfw.GLFW;

final class HudColorScreen extends Screen implements HudStylePreviewScreen {
    private final Screen parent;
    private final ClientConfig config;
    private final HudModule module;
    private final LiveColor edit;
    private final NoticeAnimation warning = new NoticeAnimation();
    private final int initial, defaultColor;
    private HsvColor hsv;
    private TextFieldWidget hex;
    private int left, top, panelWidth, areaWidth, areaHeight, side;
    private boolean syncing, failed;
    private String draftHex;
    private int recentSaved;

    HudColorScreen(Screen parent, ClientConfig config, HudModule module, HudStyleEdit edit, boolean textColor) {
        this(parent,config,module,LiveColor.style(edit,textColor),Text.translatable(textColor ? module==HudModule.MOUSE_STROKES?"lilac.main_color":"lilac.text_color" : "lilac.background_color"),textColor?module.defaults().style.textColor:module.defaults().style.backgroundColor);
    }

    HudColorScreen(Screen parent,ClientConfig config,HudModule module,dev.lilac.core.ModuleEdit edit,dev.lilac.core.ModuleValue key) {
        this(parent,config,module,LiveColor.value(edit,key),Text.translatable(key.key()),key.defaultValue);
    }

    private HudColorScreen(Screen parent,ClientConfig config,HudModule module,LiveColor edit,Text title,int defaultColor) {
        super(title);
        this.parent = parent;
        this.config = config;
        this.module = module;
        this.edit = edit;
        initial = edit.color();
        this.defaultColor = defaultColor;
        recentSaved = initial;
        hsv = HsvColor.fromRgb(initial);
        draftHex = HudStyle.hex(initial);
    }

    @Override protected void init() {
        textRenderer = LilacFonts.renderer();
        panelWidth = Math.min(430, width - 16);
        left = (width - panelWidth) / 2;
        top = Math.max(4, (height - 230) / 2);
        areaWidth = panelWidth - 136;
        areaHeight = 132;
        side = left + panelWidth - 96;
        addDrawableChild(new LilacWidgets.Button(left + 8, top + 6, 22, 22, Text.literal("‹"), false, b -> close()));
        addDrawableChild(new LilacWidgets.Button(left + panelWidth - 86, top + 6, 78, 22,
                Text.translatable("lilac.reset_color"), false, b -> choose(defaultColor)));
        addDrawableChild(new Picker(left + 12, top + 40, areaWidth, areaHeight, false));
        addDrawableChild(new Picker(left + 20 + areaWidth, top + 40, 12, areaHeight, true));
        hex = new TextFieldWidget(textRenderer, side + 4, top + 100, 78, 14, Text.translatable("lilac.hex"));
        hex.setMaxLength(7);
        hex.setDrawsBackground(false);
        hex.setText(draftHex);
        addDrawableChild(hex);
        addDrawableChild(new LilacWidgets.Button(side + 65, top + 65, 20, 20, Text.literal("♥"), false, b -> {
            try {
                config.setPalette(config.palette().favorite(hsv.rgb()));
                failed = false;
            } catch (IOException failure) { error(failure); }
        }) {
            @Override public void renderButton(DrawContext draw, int mx, int my, float delta) {
                setMessage(Text.literal(config.palette().favorites.contains(hsv.rgb()) ? "♥" : "♡"));
                super.renderButton(draw, mx, my, delta);
            }
        }).setTooltip(net.minecraft.client.gui.tooltip.Tooltip.of(Text.translatable("lilac.favorite_color")));
        addDrawableChild(new LilacWidgets.Button(side, top + 152, 85, 20, Text.translatable("gui.done"), false, b -> close()));
        hex.setChangedListener(value -> {
            draftHex = value;
            if (!syncing && valid()) {
                HsvColor next = HsvColor.fromRgb(HudStyle.parseColor(value));
                hsv = new HsvColor(next.saturation == 0 ? hsv.hue : next.hue, next.saturation, next.value);
                liveColor();
            }
            hex.setEditableColor(valid() ? SettingsLayout.TEXT : 0xFFFFAAAA);
        });
    }

    private void error(IOException failure) {
        failed = true;
        LilacClient.LOG.error("Could not save color palette", failure);
    }

    private boolean valid() {
        try { HudStyle.parseColor(draftHex); return true; }
        catch (IllegalArgumentException invalid) { return false; }
    }

    private void choose(int color) {
        HsvColor next = HsvColor.fromRgb(color);
        hsv = new HsvColor(next.saturation == 0 ? hsv.hue : next.hue, next.saturation, next.value);
        updateHex();
    }

    private void updateHex() {
        syncing = true;
        hex.setText(HudStyle.hex(hsv.rgb()));
        syncing = false;
        failed = false;
        liveColor();
    }

    private void liveColor() {
        int color = hsv.rgb();
        int previous = edit.color();
        if (edit.transparentBackground()) warning.show(net.minecraft.util.Util.getMeasuringTimeMs());
        if (previous == color) return;
        edit.change(color,net.minecraft.util.Util.getMeasuringTimeMs());
        failed = false;
    }

    private void persist() {
        try {
            edit.save();
            int color = edit.color();
            if (color != recentSaved) {
                config.setPalette(config.palette().used(color));
                recentSaved = color;
            }
            failed = false;
        } catch (IOException failure) { error(failure); }
    }

    private int swatchStart() { return left + panelWidth - 8 * 18 - 12; }

    private List<Integer> swatches(int row) { return row == 0 ? config.palette().favorites : config.palette().recent; }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button == 0) {
            for (int row = 0; row < 2; row++) {
                int yy = top + 184 + row * 21;
                for (int i = 0; i < swatches(row).size(); i++) {
                    int xx = swatchStart() + i * 18;
                    if (x >= xx && x < xx + 15 && y >= yy && y < yy + 15) {
                        choose(swatches(row).get(i));
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override public boolean shouldPause() { return false; }
    @Override public void close() { persist(); client.setScreen(parent); }
    @Override public void finishHudPreview() { persist(); edit.clear(); }
    @Override public void removed() { finishHudPreview(); }
    @Override public void tick() {
        hex.tick();
        if (!failed && edit.ready(net.minecraft.util.Util.getMeasuringTimeMs())) persist();
    }
    @Override public void updateHudPreview() { edit.preview(net.minecraft.util.Util.getMeasuringTimeMs()); }
    @Override public HudModule previewModule() { return module; }

    private final class Picker extends ClickableWidget {
        private final boolean hue;
        Picker(int x, int y, int w, int h, boolean hue) {
            super(x, y, w, h, Text.translatable(hue ? "lilac.hue" : "lilac.saturation_value"));
            this.hue = hue;
        }

        private void pointer(double mx, double my) {
            if (hue) {
                hsv = new HsvColor(clamp((my - getY()) / (getHeight() - 1)), hsv.saturation, hsv.value);
            } else {
                hsv = new HsvColor(hsv.hue, clamp((mx - getX()) / (getWidth() - 1)), 1 - clamp((my - getY()) / (getHeight() - 1)));
            }
            updateHex();
        }

        private double clamp(double value) { return Math.max(0, Math.min(1, value)); }
        @Override public void onClick(double mx, double my) { pointer(mx, my); }
        @Override protected void onDrag(double mx, double my, double dx, double dy) { pointer(mx, my); }
        @Override public void onRelease(double mx, double my) { persist(); }
        @Override public boolean keyPressed(int key, int scan, int modifiers) {
            double amount = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0 ? 0.05 : 0.01;
            if (key != GLFW.GLFW_KEY_LEFT && key != GLFW.GLFW_KEY_RIGHT && key != GLFW.GLFW_KEY_UP && key != GLFW.GLFW_KEY_DOWN) return false;
            if (hue) {
                hsv = new HsvColor(clamp(hsv.hue + ((key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_LEFT) ? -amount : amount)), hsv.saturation, hsv.value);
            } else {
                double s = hsv.saturation, v = hsv.value;
                if (key == GLFW.GLFW_KEY_LEFT) s -= amount;
                if (key == GLFW.GLFW_KEY_RIGHT) s += amount;
                if (key == GLFW.GLFW_KEY_UP) v += amount;
                if (key == GLFW.GLFW_KEY_DOWN) v -= amount;
                hsv = new HsvColor(hsv.hue, clamp(s), clamp(v));
            }
            updateHex();
            return true;
        }

        @Override protected void appendClickableNarrations(NarrationMessageBuilder builder) { appendDefaultNarrations(builder); }

        @Override protected void renderButton(DrawContext draw, int mx, int my, float delta) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            if (hue) {
                for (int i = 0; i < 6; i++) {
                    draw.fillGradient(x, y + h * i / 6, x + w, y + h * (i + 1) / 6,
                            0xFF000000 | new HsvColor(i / 6.0, 1, 1).rgb(),
                            0xFF000000 | new HsvColor((i + 1) / 6.0, 1, 1).rgb());
                }
                int marker = y + (int)Math.round(hsv.hue * (h - 1));
                LilacWidgets.surface(draw,x-1,marker-1,w+2,3,0xFF000000);
                LilacWidgets.surface(draw,x,marker,w,1,0xFFFFFFFF);
            } else {
                // White-to-hue gradient, then transparent-to-black, gives the HSV plane in two draws.
                draw.getMatrices().push();
                draw.getMatrices().translate(x + w, y, 0);
                draw.getMatrices().multiply(new Quaternionf().rotateZ((float)Math.PI / 2));
                draw.fillGradient(0, 0, h, w, 0xFF000000 | new HsvColor(hsv.hue, 1, 1).rgb(), 0xFFFFFFFF);
                draw.getMatrices().pop();
                draw.fillGradient(x, y, x + w, y + h, 0x00000000, 0xFF000000);
                int px = x + (int)Math.round(hsv.saturation * (w - 1)), py = y + (int)Math.round((1 - hsv.value) * (h - 1));
                LilacWidgets.surface(draw,px-4,py-4,9,9,0xFF000000);
                LilacWidgets.surface(draw,px-3,py-3,7,7,0xFFFFFFFF);
                LilacWidgets.surface(draw,px-2,py-2,5,5,0xFF000000|hsv.rgb());
            }
        }
    }

    @Override public void render(DrawContext draw, int mx, int my, float delta) {
        updateHudPreview();
        draw.fill(0, 0, width, height, 0x88100D17);
        LilacWidgets.surface(draw, left, top, panelWidth, 230, 0xF015121B);
        draw.drawText(textRenderer, textRenderer.trimToWidth(title.getString(), panelWidth - 135), left + 38, top + 13, SettingsLayout.TEXT, false);
        draw.drawText(textRenderer, Text.translatable("lilac.selected_color"), side, top + 43, SettingsLayout.TEXT, false);
        LilacWidgets.surface(draw,side,top+64,60,22,0xFF000000|hsv.rgb());
        draw.draw();draw.enableScissor(side,top+64,side+10,top+86);
        LilacWidgets.surface(draw,side,top+64,60,22,0xFF000000|initial);
        draw.disableScissor();
        LilacWidgets.surface(draw, side, top + 95, 85, 22, 0xFF28242F);
        if(module.rendersHud()) {
        HudBox preview = HudBox.editor(client, module, config.hud(module));
        float scale = Math.min(1f, Math.min(85f / preview.baseWidth, 25f / preview.baseHeight));
        preview.drawAt(draw, side + (85 - preview.baseWidth * scale) / 2, top + 121 + (25 - preview.baseHeight * scale) / 2, scale);
        }
        for (int row = 0; row < 2; row++) {
            int y = top + 184 + row * 21;
            String label = Text.translatable(row == 0 ? "lilac.favorite_colors" : "lilac.recent_colors").getString();
            draw.drawText(textRenderer, textRenderer.trimToWidth(label, swatchStart() - left - 18), left + 12, y + 4, SettingsLayout.TEXT, false);
            for (int i = 0; i < swatches(row).size(); i++) {
                int x = swatchStart() + i * 18;
                RoundedSurface.fill(draw,x,y,15,15,5,0xFF777777);
                RoundedSurface.fill(draw,x+1,y+1,13,13,4,0xFF000000|swatches(row).get(i));
            }
        }
        if (failed) draw.drawText(textRenderer, Text.translatable("lilac.save_failed"), left + 12, top + 220, SettingsLayout.ACCENT, false);
        super.render(draw, mx, my, delta);
        renderWarning(draw);
    }

    private void renderWarning(DrawContext draw) {
        float visible = warning.visibility(net.minecraft.util.Util.getMeasuringTimeMs());
        if (visible < 4 / 255f) return;
        int w = Math.min(430, width - 16);
        var lines = textRenderer.wrapLines(Text.translatable("lilac.transparent_background_warning"), w - 28);
        int h = 18 + lines.size() * 11;
        int x = (width - w) / 2, y = height - h - 8 + Math.round((1 - visible) * 12);
        int alpha = Math.round(visible * 255) << 24;
        LilacWidgets.surface(draw, x, y, w, h, alpha | 0xE3AF16);
        for (int i = 0; i < lines.size(); i++) {
            draw.drawText(textRenderer, lines.get(i), x + 14, y + 9 + i * 11, alpha | 0x281C00, false);
        }
    }
}


