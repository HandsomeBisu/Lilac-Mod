package dev.lilac.fabric;

import dev.lilac.core.ClientConfig;

import java.util.ArrayList;
import java.util.List;
import dev.lilac.core.ClientModule;
import dev.lilac.ui.SettingsLayout;
import dev.lilac.ui.ScrollViewport;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.option.ChatOptionsScreen;
import net.minecraft.client.gui.screen.option.ControlsOptionsScreen;
import net.minecraft.client.gui.screen.option.SoundOptionsScreen;
import net.minecraft.client.gui.screen.option.VideoOptionsScreen;
import net.minecraft.client.gui.screen.option.SkinOptionsScreen;
import java.util.function.Supplier;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.util.Util;
import net.minecraft.util.math.ColorHelper;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;

final class SettingsScreen extends Screen {
    private final ClientConfig config;
    private final KeyBinding menu;
    private boolean ignoreOpeningRelease;
    private boolean saveFailed;
    private SettingsLayout layout;
    private TextFieldWidget search;
    private final List<Card> cards = new ArrayList<>();
    private final ScrollViewport scrolling = new ScrollViewport();
    private long scrollFrame = Util.getMeasuringTimeMs();
    private int columns;


    private final class Card {
        final ClientModule module;
        ButtonWidget toggle, details;
        int x, y;
        boolean visible;
        Card(ClientModule module) { this.module = module; }
        boolean enabled() { return config.isEnabled(module); }
        String name() { return Text.translatable(module.nameKey()).getString(); }
    }
    private boolean enabledOnly;
    private ClientModule.Category category;
    private boolean listView;
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("yyyy/MM/dd  HH:mm");
    private String clock = CLOCK.format(LocalDateTime.now());
    private long opened = Util.getMeasuringTimeMs();
    private long closing = -1;
    private float closeFrom;

    private float openness(long now) {
        if (closing >= 0) return closeFrom * Math.max(0f, 1f - (now - closing) / 100f);
        float remaining = Math.max(0f, 1f - (now - opened) / 155f);
        return 1f - remaining * remaining * remaining;
    }

    @Override
    public void close() {
        if (closing >= 0) return;
        long now = Util.getMeasuringTimeMs();
        closeFrom = openness(now);
        closing = now;
        children().forEach(child -> {
            if (child instanceof net.minecraft.client.gui.widget.ClickableWidget widget) widget.active = false;
        });
    }

    private int cardWidth() {
        return listView ? layout.width - 16 : layout.cardWidth;
    }
    private int cardHeight() { return listView ? 58 : Math.max(72, Math.min(110, layout.cardWidth * 2 / 3)); }
    private int clockTicks;

    @Override
    public void tick() {
        if (closing >= 0 && Util.getMeasuringTimeMs() - closing >= 100) {
            client.setScreen(new HudMenu(config, menu, false));
            return;
        }
        if (clockTicks++ % 20 == 0) clock = CLOCK.format(LocalDateTime.now());
        search.tick();

    }

    // Module list and detail pages use the same antialiased rounded surfaces.
    private static void surface(DrawContext draw, int x, int y, int w, int h, int color) {
        LilacWidgets.surface(draw,x,y,w,h,color);
    }

    SettingsScreen(ClientConfig config, KeyBinding menu, boolean held) {
        super(Text.translatable("key.lilac.settings"));
        this.config = config;
        this.menu = menu;
        ignoreOpeningRelease = held;
    }

    @Override
    protected void init() {
        textRenderer = LilacFonts.renderer();
        closing = -1;
        layout = new SettingsLayout(width, height);
        int x = layout.x, y = layout.y, end = x + layout.width;
        int tabWidth = 30 + textRenderer.getWidth(Text.translatable("lilac.mods"));
        int toolX = x + tabWidth + 5;
        tool(toolX, y, "⚙", "menu.options", () -> new OptionsScreen(this, client.options));
        tool(toolX + 25, y, "▤", "options.chat.title", () -> new ChatOptionsScreen(this, client.options));
        tool(toolX + 50, y, "▣", "options.video", () -> new VideoOptionsScreen(this, client.options));
        tool(toolX + 75, y, "♪", "options.sounds", () -> new SoundOptionsScreen(this, client.options));
        tool(toolX + 100, y, "✥", "options.controls", () -> new ControlsOptionsScreen(this, client.options));
        tool(toolX + 125, y, "♙", "options.skinCustomisation", () -> new SkinOptionsScreen(this, client.options));
        ButtonWidget view = chip(end - 26, y + 31, 18, Text.literal(listView ? "☰" : "⊞"), b -> {
            listView = !listView;
            scrolling.reset();
            clearAndInit();
        }, () -> listView);
        view.setTooltip(net.minecraft.client.gui.tooltip.Tooltip.of(Text.translatable("lilac.view")));
        chip(end - 20, y, 20, Text.literal("×"), b -> close(), () -> false);
        chip(x + 8, y + 31, 42, Text.translatable("lilac.all"), b -> filter(false), () -> !enabledOnly);
        chip(x + 54, y + 31, 56, Text.translatable("lilac.enabled"), b -> filter(true), () -> enabledOnly);

        chip(x + 8, y + 55, 42, Text.translatable("lilac.all"), b -> chooseCategory(null), () -> category == null);
        chip(x + 54, y + 55, 42, Text.literal("HUD"), b -> chooseCategory(ClientModule.Category.HUD), () -> category == ClientModule.Category.HUD);
        chip(x + 100, y + 55, 58, Text.translatable("lilac.controls"), b -> chooseCategory(ClientModule.Category.CONTROLS), () -> category == ClientModule.Category.CONTROLS);

        chip(x + 162, y + 55, 54, Text.translatable("lilac.visual"), b -> chooseCategory(ClientModule.Category.VISUAL), () -> category == ClientModule.Category.VISUAL);

        String query = search == null ? "" : search.getText();
        int fieldWidth = Math.min(140, layout.width - 130);
        search = new TextFieldWidget(textRenderer, end - fieldWidth - 16, y + 36, fieldWidth - 22, 12,
                Text.translatable("lilac.search"));
        search.setDrawsBackground(false);
        search.setPlaceholder(Text.translatable("lilac.search"));
        search.setText(query);
        addDrawableChild(search);

        tool(toolX + 150, y, "▣", "lilac.presets", () -> new PresetScreen(this, config));
        cards.clear();
        for (ClientModule module : ClientModule.values()) if(module.available())addCard(module);
        search.setChangedListener(value -> {
            scrolling.reset();
            refreshCard();
        });
        refreshCard();
    }

    private void addCard(ClientModule module) {
        Card card = new Card(module);
        card.toggle = chip(0, 0, cardWidth() - 38,
                Text.translatable(card.enabled() ? "lilac.enabled" : "lilac.disabled"), b -> {
                    try {
                        config.setEnabled(module, !card.enabled());
                        saveFailed = false;
                        refreshCard();
                    } catch (IOException failure) {
                        saveFailed = true;
                        LilacClient.LOG.error("Could not save module settings", failure);
                    }
                }, card::enabled, true);
        card.details = chip(0, 0, 20, Text.literal("⚙"), b ->
                client.setScreen(module.hasModuleSettings() ? module.isHud() ? new HudScreen(this, config, module.hud()) : new ModuleOptionsScreen(this,config,module.hud()) : module == ClientModule.BRIGHTNESS ? new BrightnessScreen(this, config) : new ZoomScreen(this, config)), () -> false, true);
        card.toggle.setTooltip(net.minecraft.client.gui.tooltip.Tooltip.of(Text.translatable(module.descriptionKey())));
        card.details.setTooltip(net.minecraft.client.gui.tooltip.Tooltip.of(Text.translatable("lilac.details")));
        cards.add(card);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double amount) {
        if (x >= layout.x && x < layout.x + layout.width && y >= layout.cardY && y < layout.bottom) {
            scrolling.scroll(-amount * 34);
            refreshCard();
            return true;
        }
        return super.mouseScrolled(x, y, amount);
    }

    private void tool(int x, int y, String glyph, String name, Supplier<Screen> destination) {
        if (x + 25 > layout.x + layout.width - 20) return;
        Text label = Text.translatable(name);
        ButtonWidget button = chip(x, y, 22, Text.literal(glyph), b -> client.setScreen(destination.get()), () -> false);
        button.setTooltip(net.minecraft.client.gui.tooltip.Tooltip.of(label));
    }

    private ButtonWidget chip(int x, int y, int width, Text label, ButtonWidget.PressAction action, BooleanSupplier activeTab) {
        return chip(x, y, width, label, action, activeTab, false);
    }

    private boolean inCards(double x, double y) {
        return x >= layout.cardX && x < layout.x + layout.width - 7
                && y >= layout.cardY && y < layout.bottom - 8;
    }

    private ButtonWidget chip(int x, int y, int width, Text label, ButtonWidget.PressAction action,
                              BooleanSupplier activeTab, boolean cardButton) {
        ButtonWidget widget = new ButtonWidget(x, y, width, 18, label, action, message -> message.get()) {
            @Override public boolean mouseClicked(double mx, double my, int button) {
                return (!cardButton || inCards(mx, my)) && super.mouseClicked(mx, my, button);
            }

            @Override public boolean isMouseOver(double mx, double my) {
                return (!cardButton || inCards(mx, my)) && super.isMouseOver(mx, my);
            }

            @Override public void setFocused(boolean focused) {
                super.setFocused(focused);
                if (focused && cardButton && client.getNavigationType().isKeyboard()) {
                    scrolling.reveal(getY(), getY() + getHeight(), layout.cardY, layout.bottom - 8);
                    refreshCard();
                }
            }

            private long lastFrame;
            private float hover;
            private float state = -1f;
            @Override
            public void renderButton(DrawContext draw, int mx, int my, float delta) {
                boolean selected = activeTab.getAsBoolean();

                long now = Util.getMeasuringTimeMs();
                float step = Math.min(1f, (now - lastFrame) / 105f);
                lastFrame = now;
                hover += Math.max(-step, Math.min(step, (isSelected() ? 1f : 0f) - hover));
                float target = selected ? 1f : 0f;
                state = state < 0 ? target : state + Math.max(-step, Math.min(step, target - state));
                int fill = ColorHelper.Argb.lerp(state, SettingsLayout.ROW, SettingsLayout.MENU_ACCENT);
                fill = ColorHelper.Argb.lerp(hover * 0.13f, fill, 0xFFFFFFFF);
                int left = getX(), top = getY();
                surface(draw, left, top, getWidth(), getHeight(), ColorHelper.Argb.lerp(hover, fill, 0xFFB7B9BE));
                surface(draw, left + 1, top + 1, getWidth() - 2, getHeight() - 2, fill);

                Text caption = getMessage();
                draw.drawText(textRenderer, caption, left + (getWidth() - textRenderer.getWidth(caption)) / 2, top + 5,
                        SettingsLayout.TEXT, false);
            }
        };
        return cardButton ? addSelectableChild(widget) : addDrawableChild(widget);
    }

    private void chooseCategory(ClientModule.Category value) {
        category = value;
        scrolling.reset();
        refreshCard();
    }

    private void filter(boolean enabled) {
        enabledOnly = enabled;
        scrolling.reset();
        refreshCard();
    }

    private void refreshCard() {
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        List<Card> matching = new ArrayList<>();
        for (Card card : cards) {
            card.visible = card.toggle.visible = card.details.visible = false;
            String keywords = card.name().toLowerCase(Locale.ROOT) + " " + (card.module.id + " " + card.module.category.name().toLowerCase(Locale.ROOT) + " " + Text.translatable(card.module.descriptionKey()).getString().toLowerCase(Locale.ROOT));
            if ((category == null || card.module.category == category) && (!enabledOnly || card.enabled()) && keywords.contains(query)) matching.add(card);
        }
        columns = listView ? 1 : Math.max(1, (layout.width - 10) / (cardWidth() + 6));
        int rows = (matching.size() + columns - 1) / columns;
        int contentHeight = Math.max(0, rows * (cardHeight() + 6) - 6);
        scrolling.configure(contentHeight, layout.bottom - 8 - layout.cardY);
        for (int i = 0; i < matching.size(); i++) {
            Card card = matching.get(i);
            int row = i / columns;
            card.x = layout.cardX + (i % columns) * (cardWidth() + 6);
            card.y = layout.cardY + row * (cardHeight() + 6) - (int)Math.round(scrolling.offset());
            card.visible = ScrollViewport.intersects(card.y, cardHeight(), layout.cardY, layout.bottom - 8);
            card.toggle.setPosition(card.x + 31, card.y + cardHeight() - 23);
            card.toggle.setWidth(cardWidth() - 38);
            card.toggle.setMessage(Text.translatable(card.enabled() ? "lilac.enabled" : "lilac.disabled"));
            card.details.setPosition(card.x + 7, card.y + cardHeight() - 23);
            card.toggle.visible = card.details.visible = ScrollViewport.intersects(card.toggle.getY(), 18, layout.cardY, layout.bottom - 8);
        }
    }

    @Override
    public boolean keyReleased(int key, int scanCode, int modifiers) {
        if (menu.matchesKey(key, scanCode)) {
            if (!ignoreOpeningRelease) close();
            ignoreOpeningRelease = false;
            return true;
        }
        return super.keyReleased(key, scanCode, modifiers);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (menu.matchesMouse(button)) {
            if (!ignoreOpeningRelease) close();
            ignoreOpeningRelease = false;
            return true;
        }
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void render(DrawContext draw, int mx, int my, float delta) {
        long now = Util.getMeasuringTimeMs();
        scrolling.advance(now - scrollFrame);
        scrollFrame = now;
        refreshCard();
        float reveal = openness(now);
        draw.fillGradient(0, 0, width, height, ((int)(222 * reveal) << 24) | 0x090A0B,
                ((int)(173 * reveal) << 24) | 0x111214);
        int clipBottom = Math.max(1, Math.round(layout.bottom * reveal));
        draw.enableScissor(0, 0, width, clipBottom);
        int x = layout.x, y = layout.y, end = x + layout.width;
        int headerX = Math.max(8, x / 2);
        int cy = y / 2;
        surface(draw, headerX, cy - 8, 17, 17, 0xFF382F42);
        for (int i = 0; i < 4; i++) {
            int px = headerX + 3 + (i % 2) * 5, py = cy - 5 + (i / 2) * 5;
            surface(draw, px, py, 5, 5, i == 1 ? 0xFFFCEDF9 : SettingsLayout.ACCENT);
        }
        draw.drawText(textRenderer, "Lilac Client", headerX + 23, y / 2 - 4, SettingsLayout.TEXT, false);

        int brandEnd = headerX + 28 + textRenderer.getWidth("Lilac Client");
        int headerRight = width - headerX;
        if (client.player != null) {
            String name = textRenderer.trimToWidth(client.player.getName().getString(), 83);
            int playerWidth = textRenderer.getWidth(name) + 28;
            surface(draw, headerRight - playerWidth, cy - 9, playerWidth, 19, SettingsLayout.PANEL);
            PlayerSkinDrawer.draw(draw, client.player.getSkinTexture(), headerRight - playerWidth + 4, cy - 6, 12);
            draw.drawText(textRenderer, name, headerRight - playerWidth + 21, cy - 4, SettingsLayout.TEXT, false);
            int dateWidth = textRenderer.getWidth(clock) + 12;
            if (brandEnd + dateWidth + 6 < headerRight - playerWidth) {
                surface(draw, brandEnd, cy - 7, dateWidth, 15, SettingsLayout.PANEL);
                draw.drawText(textRenderer, clock, brandEnd + 6, cy - 4, 0xFFD4D5D7, false);
            }
        }
        Text heading = Text.translatable("lilac.mods");
        surface(draw, x, y, 30 + textRenderer.getWidth(heading), 20, SettingsLayout.MENU_ACCENT);
        for (int i = 0; i < 4; i++) {
            int gx = x + 7 + i % 2 * 5, gy = y + 6 + i / 2 * 5;
            draw.fill(gx, gy, gx + 3, gy + 3, SettingsLayout.PANEL);
        }
        draw.drawText(textRenderer, heading, x + 21, y + 6, SettingsLayout.TEXT, false);
        int panelHeight = layout.bottom - y - 24;
        surface(draw, x, y + 26, layout.width, panelHeight, 0x48000000);
        surface(draw, x, y + 24, layout.width, panelHeight, 0xFF242629);
        surface(draw, x + 1, y + 25, layout.width - 2, panelHeight - 2, SettingsLayout.PANEL);
        int searchX = search.getX() - 16;
        surface(draw, searchX, y + 31, end - 32 - searchX, 18,
                search.isFocused() ? SettingsLayout.ACCENT : SettingsLayout.ROW);
        surface(draw, searchX + 1, y + 32, end - 34 - searchX, 16, 0xFF1C1D20);
        draw.drawBorder(searchX + 5, y + 36, 5, 5, 0xFFC5BACE);
        draw.fill(searchX + 10, y + 41, searchX + 12, y + 43, 0xFFC5BACE);
        draw.fill(x + 8, y + 78, end - 8, y + 79, SettingsLayout.ROW);
        draw.enableScissor(layout.cardX, layout.cardY, end - 7, layout.bottom - 8);
        boolean any = false;
        for (Card card : cards) {
            if (!card.visible) continue;
            any = true;
            int left = card.x, top = card.y, w = cardWidth(), h = cardHeight();
            surface(draw, left, top, w, h, 0xFF26292B);
            surface(draw, left + 1, top + 1, w - 2, h - 2, 0xFF121417);
            draw.drawText(textRenderer, textRenderer.trimToWidth(card.name(), w - 16), left + 8, top + 8, SettingsLayout.TEXT, false);
            if (h >= 70) {
                String preview = card.module.isHud() ? HudValues.value(card.module.hud()).split("\\n", 2)[0] : card.module.hasModuleSettings() ? Text.translatable(card.enabled()?"options.on":"options.off").getString() : card.module == ClientModule.BRIGHTNESS ? config.brightness().strength + "%" : String.format(java.util.Locale.ROOT,"%.2f×",config.zoom().startFactor());
                draw.drawCenteredTextWithShadow(textRenderer, textRenderer.trimToWidth(preview, w - 16),
                        left + w / 2, top + h / 2 - 5, SettingsLayout.ACCENT);
            }
        }
        if (!any) draw.drawCenteredTextWithShadow(textRenderer, Text.translatable("lilac.empty"),
                x + layout.width / 2, layout.cardY + 20, SettingsLayout.TEXT);
        for (Card card : cards) {
            if (!card.visible) continue;
            int pointerY = inCards(mx, my) ? my : -10000;
            card.toggle.render(draw, mx, pointerY, delta);
            card.details.render(draw, mx, pointerY, delta);
        }
        draw.disableScissor();
        if (scrolling.maximum() > 0) {
            int track = layout.bottom - layout.cardY - 8;
            int thumb = Math.max(12, (int)(track * track / (track + scrolling.maximum())));
            int pos = layout.cardY + (int)Math.round((track - thumb) * scrolling.offset() / scrolling.maximum());
            surface(draw,end-5,layout.cardY,2,layout.bottom-8-layout.cardY,SettingsLayout.ROW);
            surface(draw,end-5,pos,2,thumb,SettingsLayout.ACCENT);
        }
        if (saveFailed) draw.drawText(textRenderer, Text.translatable("lilac.save_failed"),
                x + 8, layout.bottom - 14, 0xFFFFB6B6, false);
        super.render(draw, mx, my, delta);
        draw.disableScissor();
    }
}





