package dev.lilac.fabric;

import dev.lilac.core.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

final class HudScreen extends DetailScreen implements HudStylePreviewScreen {
    private final Screen parent;
    private final ClientConfig config;
    private final HudModule module;
    private final List<String> entries = new ArrayList<>();
    private HudStyleEdit styleEdit;
    private boolean suspended, failed, styleSaveFailed, appearance;
    private LilacWidgets.Slider opacity, padding;

    HudScreen(Screen parent, ClientConfig config, HudModule module) {
        super(Text.literal(HudValues.label(module)));
        this.parent = parent; this.config = config; this.module = module;
        styleEdit = new HudStyleEdit(config, module, Util.getMeasuringTimeMs());
    }
    private boolean save(HudSettings next) {
        try { config.setHud(module, next.styled(styleEdit.target())); failed = false; return true; }
        catch (IOException e) { failed = true; LilacClient.LOG.error("Could not save HUD settings", e); return false; }
    }
    private boolean hasFormat() {
        return module.modes > 1 && module != HudModule.PING && module != HudModule.SPEED && module != HudModule.ITEM_INFO;
    }
    @Override protected void init() {
        if (suspended) { styleEdit = new HudStyleEdit(config, module, Util.getMeasuringTimeMs()); suspended = false; }
        opacity = padding = null;
        entries.clear();
        if (appearance) {
            entries.add("lilac.opacity");
            entries.add(module == HudModule.MOUSE_STROKES ? "lilac.main_color" : "lilac.text_color");
            entries.add("lilac.background_color"); entries.add("lilac.padding");
        } else {
            entries.add("lilac.enabled"); entries.add("lilac.background"); entries.add("lilac.shadow");
            if (hasFormat()) entries.add("lilac.format");
            entries.add("lilac.reset_position");
        }
        initDetails(entries.size(), true);
        int left = detail.panel.x, top = detail.panel.y, w = detail.panel.width;
        backButton();
        button(left + w - 82, top + 6, 74, Text.translatable("lilac.reset"), () -> {
            flush(); styleEdit.change(module.defaults().style, Util.getMeasuringTimeMs());
            if (save(module.defaults().enabled(config.hud(module).enabled))) persistStyle();
            clearAndInit();
        });
        button(left + 8, top + 37, 68, Text.translatable("lilac.general"), !appearance, () -> page(false));
        button(left + 80, top + 37, 68, Text.translatable("lilac.appearance"), appearance, () -> page(true));
        if (hasOptions()) button(left + 152, top + 37, 60, Text.translatable("lilac.module_options"), () -> {
            flush(); client.setScreen(new ModuleOptionsScreen(this, config, module));
        });
        var info = addDrawableChild(new net.minecraft.client.gui.widget.TextWidget(left + w - 31, top + 37, 23, 20, Text.literal("?"), textRenderer));
        info.setTooltip(net.minecraft.client.gui.tooltip.Tooltip.of(Text.translatable(ClientModule.byId(module.id).descriptionKey())));
        for (int i = firstEntry(); i < endEntry(); i++) {
            String key = entries.get(i);
            switch (key) {
                case "lilac.enabled" -> tileToggle(i, () -> config.hud(module).enabled, () -> save(config.hud(module).enabled(!config.hud(module).enabled)));
                case "lilac.background" -> tileToggle(i, () -> config.hud(module).background, () -> save(config.hud(module).background(!config.hud(module).background)));
                case "lilac.shadow" -> tileToggle(i, () -> config.hud(module).shadow, () -> save(config.hud(module).shadow(!config.hud(module).shadow)));
                case "lilac.format" -> tileButton(i, Text.translatable("lilac." + module.id + ".mode" + config.hud(module).mode), () -> {
                    save(config.hud(module).mode((config.hud(module).mode + 1) % module.modes)); clearAndInit();
                });
                case "lilac.reset_position" -> tileButton(i, Text.translatable("lilac.reset"), () -> save(config.hud(module).placed(module.defaults().placement)));
                case "lilac.opacity" -> opacity = addDrawableChild(new LilacWidgets.Slider(controlX(i), controlY(i), controlWidth(), entryLabel(i),
                    0, 100, 1, styleEdit.target().opacity, "%", value -> {
                        HudStyle s = styleEdit.target(); changeStyle(new HudStyle(value, s.textColor, s.backgroundColor, s.padding));
                    }, value -> persistStyle()));
                case "lilac.padding" -> padding = addDrawableChild(new LilacWidgets.Slider(controlX(i), controlY(i), controlWidth(), entryLabel(i),
                    0, 12, 1, styleEdit.target().padding, " px", value -> {
                        HudStyle s = styleEdit.target(); changeStyle(new HudStyle(s.opacity, s.textColor, s.backgroundColor, value));
                    }, value -> persistStyle()));
                default -> {
                    boolean text = !key.equals("lilac.background_color"); HudStyle s = styleEdit.target();
                    tileButton(i, Text.literal(HudStyle.hex(text ? s.textColor : s.backgroundColor)), () -> {
                        flush(); client.setScreen(new HudColorScreen(this, config, module, styleEdit, text));
                    });
                }
            }
        }
    }
    private void flush() {
        if (opacity != null) opacity.flush();
        if (padding != null) padding.flush();
        persistStyle();
    }
    private void changeStyle(HudStyle next) { styleSaveFailed = false; styleEdit.change(next, Util.getMeasuringTimeMs()); }
    private void persistStyle() {
        try { styleEdit.save(); styleSaveFailed = false; }
        catch (IOException e) { styleSaveFailed = true; LilacClient.LOG.error("Could not save live HUD appearance", e); }
    }
    @Override public void tick() { if (!styleSaveFailed && styleEdit.readyToSave(Util.getMeasuringTimeMs())) persistStyle(); }
    @Override public void updateHudPreview() { styleEdit.preview(Util.getMeasuringTimeMs()); }
    @Override public HudModule previewModule() { return module; }
    @Override public void finishHudPreview() { flush(); styleEdit.clearPreview(); }
    @Override public void removed() { finishHudPreview(); suspended = true; }
    void page(boolean next) { flush(); appearance = next; resetScroll(); clearAndInit(); }
    private boolean hasOptions() {
        for (HudOption o : HudOption.values()) if (o.module == module && o.visible()) return true;
        for (ModuleValue v : ModuleValue.values()) if (v.module == module) return true;
        return false;
    }
    @Override protected Text entryLabel(int entry) { return Text.translatable(entries.get(entry)); }
    @Override protected void beforeScroll() { flush(); }
    @Override protected void beforeDetailsRender() { updateHudPreview(); }
    @Override protected void renderFooter(DrawContext draw) {
        if (failed || styleSaveFailed) { footerError(draw, Text.translatable("lilac.save_failed")); return; }
        if (appearance) {
            HudBox box = HudBox.editor(client, module, config.hud(module));
            float scale = Math.min(1f, Math.min((detail.panel.width - 24f) / box.baseWidth, 22f / box.baseHeight));
            box.drawAt(draw, detail.panel.x + (detail.panel.width - box.baseWidth * scale) / 2,
                    detail.footerY + (24 - box.baseHeight * scale) / 2, scale);
        }
    }
    @Override public void close() { flush(); client.setScreen(parent); }
}
