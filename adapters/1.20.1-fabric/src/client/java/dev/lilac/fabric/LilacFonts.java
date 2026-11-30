package dev.lilac.fabric;

import dev.lilac.fabric.mixin.TextRendererAccessor;
import dev.lilac.ui.FontPixels;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.*;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.text.OrderedText;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

/** Native-density glyphs with stable logical metrics and a bounded atlas cache. */
final class LilacFonts {
    static final Identifier UI = new Identifier("lilac", "pretendard");
    private static final Identifier FILE = new Identifier("lilac", "pretendard-extrabold.ttf");
    private static final int CACHE_LIMIT = 8;
    private static final LinkedHashMap<Integer, DensityStorage> cache = new LinkedHashMap<>(8, 0.75f, true);
    private static Function<Identifier, FontStorage> vanilla;
    private static TextRenderer renderer;
    private static FontStorage drawing;
    private static boolean loadFailed;

    private LilacFonts() {}

    static void register() {
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override public Identifier getFabricId() { return new Identifier("lilac", "native_fonts"); }
            @Override public void reload(ResourceManager manager) { clear(); }
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> clear());
    }

    static TextRenderer renderer() {
        if (renderer == null) {
            vanilla = ((TextRendererAccessor)MinecraftClient.getInstance().textRenderer).lilacFontStorageAccessor();
            renderer = new NativeRenderer();
        }
        return renderer;
    }

    private static FontStorage fallback() { return vanilla.apply(UI); }

    private static void clear() {
        cache.values().forEach(FontStorage::close);
        cache.clear();
        drawing = null;
        loadFailed = false;
    }

    /** Opt-in GPU check. Draws outside the viewport without operating the game's UI. */
    static void smokeTest() {
        MinecraftClient client = MinecraftClient.getInstance();
        var draw = new net.minecraft.client.gui.DrawContext(client, client.getBufferBuilders().getEntityVertexConsumers());
        String sample = "라일락 Client 800 ⚙ ⊞";
        int expectedWidth = renderer().getWidth(sample);
        for (float scale : new float[]{1, 1.37f, 0.5f, 0.75f, 1.25f, 1.5f, 1.75f, 2, 2.25f, 2.5f, 1}) {
            draw.getMatrices().push();
            draw.getMatrices().translate(-10000, -10000, 0);
            draw.getMatrices().scale(scale, scale, 1);
            draw.drawText(renderer(), sample, 0, 0, 0xFFFFFFFF, false);
            draw.drawText(renderer(), net.minecraft.text.Text.literal(sample), 0, 12, 0xFFFFFFFF, true);
            draw.getMatrices().pop();
            if (loadFailed || cache.isEmpty() || cache.size() > CACHE_LIMIT || renderer().getWidth(sample) != expectedWidth)
                throw new IllegalStateException("Native font cache or logical metrics check failed");
        }
        draw.draw();
        clear();
        draw.getMatrices().push();
        draw.getMatrices().translate(-10000, -10000, 0);
        draw.drawText(renderer(), sample, 0, 0, 0xFFFFFFFF, false);
        draw.getMatrices().pop();
        draw.draw();
        if (loadFailed || cache.size() != 1) throw new IllegalStateException("Native font recreation check failed");
        LilacClient.LOG.info("Lilac font smoke test passed: native glyph upload, fractional scales, spaces, fallback, atlas eviction and recreation");
    }

    private static FontStorage storage(Matrix4f matrix, VertexConsumerProvider consumers) {
        if (loadFailed) return fallback();
        double guiScale = MinecraftClient.getInstance().getWindow().getScaleFactor();
        int key = FontPixels.densityKey(guiScale, Math.hypot(matrix.m10(), matrix.m11()));
        DensityStorage existing = cache.get(key);
        if (existing != null) return existing;
        int slot = cache.size();
        if (cache.size() == CACHE_LIMIT) {
            // Finish vertices referencing the old atlas before reusing its texture IDs.
            if (!(consumers instanceof VertexConsumerProvider.Immediate immediate)) return fallback();
            immediate.draw();
            var oldest = cache.entrySet().iterator();
            DensityStorage evicted = oldest.next().getValue();
            slot = evicted.slot;
            oldest.remove();
            evicted.close();
        }
        DensityStorage next = null;
        try {
            float density = key / 100f;
            Font font = new TrueTypeFontLoader(FILE, 11, density,
                    new TrueTypeFontLoader.Shift(0, 0.5f), "").build().left().orElseThrow()
                    .load(MinecraftClient.getInstance().getResourceManager());
            next = new DensityStorage(slot, new PixelFont(font, density));
            cache.put(key, next);
            LilacClient.LOG.info("Lilac native font atlas ready: {} pixels per GUI unit", density);
            return next;
        } catch (IOException | RuntimeException failure) {
            if (next != null) next.close();
            loadFailed = true;
            LilacClient.LOG.error("Could not prepare native-density font; using bundled font provider", failure);
            return fallback();
        }
    }

    private static final class NativeRenderer extends TextRenderer {
        NativeRenderer() { super(ignored -> drawing == null ? fallback() : drawing, false); }

        @Override
        public int draw(String text, float x, float y, int color, boolean shadow, Matrix4f matrix,
                        VertexConsumerProvider consumers, TextLayerType layer, int background, int light, boolean rtl) {
            FontStorage previous = drawing;
            drawing = storage(matrix, consumers);
            try { return super.draw(text, x, y, color, shadow, matrix, consumers, layer, background, light, rtl); }
            finally { drawing = previous; }
        }

        @Override
        public int draw(OrderedText text, float x, float y, int color, boolean shadow, Matrix4f matrix,
                        VertexConsumerProvider consumers, TextLayerType layer, int background, int light) {
            FontStorage previous = drawing;
            drawing = storage(matrix, consumers);
            try { return super.draw(text, x, y, color, shadow, matrix, consumers, layer, background, light); }
            finally { drawing = previous; }
        }

        @Override
        public void drawWithOutline(OrderedText text, float x, float y, int color, int outline, Matrix4f matrix,
                                    VertexConsumerProvider consumers, int light) {
            FontStorage previous = drawing;
            drawing = storage(matrix, consumers);
            try { super.drawWithOutline(text, x, y, color, outline, matrix, consumers, light); }
            finally { drawing = previous; }
        }
    }

    private static final class DensityStorage extends FontStorage {
        final int slot;
        private final Font font;
        private final List<GlyphAtlasTexture> atlases = new ArrayList<>();
        private final List<Identifier> textures = new ArrayList<>();
        private final Int2ObjectOpenHashMap<GlyphRenderer> snapped = new Int2ObjectOpenHashMap<>();
        DensityStorage(int slot, Font font) {
            super(MinecraftClient.getInstance().getTextureManager(), new Identifier("lilac", "native_font_" + slot));
            this.slot = slot;
            this.font = font;
        }
        // Keep widths, wrapping and cursor positions identical across density changes.
        @Override public Glyph getGlyph(int codePoint, boolean validate) { return fallback().getGlyph(codePoint, validate); }
        @Override public GlyphRenderer getGlyphRenderer(int codePoint) {
            GlyphRenderer cached = snapped.get(codePoint);
            if (cached != null) return cached;
            // Avoid FontStorage.setFonts' eager scan of the entire Korean font for every HUD size.
            Glyph value = font.getGlyph(codePoint);
            if (value == null) {
                GlyphRenderer missing = fallback().getGlyphRenderer(codePoint);
                snapped.put(codePoint, missing);
                return missing;
            }
            GlyphRenderer glyph = value.bake(this::bake);
            GlyphRenderer result = glyph instanceof EmptyGlyphRenderer ? glyph : new PixelGlyph(glyph);
            snapped.put(codePoint, result);
            return result;
        }

        private GlyphRenderer bake(RenderableGlyph glyph) {
            for (GlyphAtlasTexture atlas : atlases) {
                GlyphRenderer renderer = atlas.getGlyphRenderer(glyph);
                if (renderer != null) return renderer;
            }
            Identifier texture = new Identifier("lilac", "native_font_" + slot + "/" + atlases.size());
            var layers = glyph.hasColor() ? TextRenderLayerSet.of(texture) : TextRenderLayerSet.ofIntensity(texture);
            GlyphAtlasTexture atlas = new GlyphAtlasTexture(layers, glyph.hasColor());
            MinecraftClient.getInstance().getTextureManager().registerTexture(texture, atlas);
            atlases.add(atlas);
            textures.add(texture);
            GlyphRenderer renderer = atlas.getGlyphRenderer(glyph);
            if (renderer == null) throw new IllegalStateException("Glyph exceeds native atlas size");
            return renderer;
        }

        @Override public GlyphRenderer getRectangleRenderer() { return fallback().getRectangleRenderer(); }
        @Override public GlyphRenderer getObfuscatedGlyphRenderer(Glyph glyph) { return fallback().getObfuscatedGlyphRenderer(glyph); }
        @Override public void close() {
            textures.forEach(MinecraftClient.getInstance().getTextureManager()::destroyTexture);
            textures.clear();
            atlases.clear();
            snapped.clear();
            font.close();
        }
    }

    /** Preserve the raster size while aligning its quad bounds to the native pixel grid. */
    private record PixelFont(Font source, float density) implements Font {
        @Override public IntSet getProvidedGlyphs() { return source.getProvidedGlyphs(); }
        @Override public void close() { source.close(); }
        @Override public Glyph getGlyph(int codePoint) {
            Glyph glyph = source.getGlyph(codePoint);
            if (glyph == null) return null;
            return new Glyph() {
                @Override public float getAdvance() { return glyph.getAdvance(); }
                @Override public GlyphRenderer bake(Function<RenderableGlyph, GlyphRenderer> bake) {
                    return glyph.bake(raw -> bake.apply(new RenderableGlyph() {
                        @Override public int getWidth() { return raw.getWidth(); }
                        @Override public int getHeight() { return raw.getHeight(); }
                        @Override public float getOversample() { return raw.getOversample(); }
                        @Override public boolean hasColor() { return raw.hasColor(); }
                        @Override public void upload(int x, int y) { raw.upload(x, y); }
                        @Override public float getXMin() { return FontPixels.snap(raw.getXMin(), density); }
                        @Override public float getXMax() { return getXMin() + getWidth() / density; }
                        @Override public float getYMin() { return FontPixels.snap(raw.getYMin(), density); }
                        @Override public float getYMax() { return getYMin() + getHeight() / density; }
                    }));
                }
            };
        }
    }

    private static final class PixelGlyph extends GlyphRenderer {
        private final GlyphRenderer source;
        PixelGlyph(GlyphRenderer source) {
            super(TextRenderLayerSet.ofIntensity(UI), 0, 0, 0, 0, 0, 0, 0, 0);
            this.source = source;
        }
        @Override public RenderLayer getLayer(TextRenderer.TextLayerType layer) { return source.getLayer(layer); }
        @Override public void drawRectangle(Rectangle rectangle, Matrix4f matrix, VertexConsumer vertices, int light) {
            source.drawRectangle(rectangle, matrix, vertices, light);
        }
        @Override public void draw(boolean italic, float x, float y, Matrix4f matrix, VertexConsumer vertices,
                                   float red, float green, float blue, float alpha, int light) {
            // Rotated/perspective text keeps its original geometry.
            if (Math.abs(matrix.m01()) < 0.00001f && Math.abs(matrix.m10()) < 0.00001f) {
                double guiScale = MinecraftClient.getInstance().getWindow().getScaleFactor();
                x = FontPixels.local(x, matrix.m00(), matrix.m30(), guiScale);
                y = FontPixels.local(y, matrix.m11(), matrix.m31(), guiScale);
            }
            source.draw(italic, x, y, matrix, vertices, red, green, blue, alpha, light);
        }
    }
}
