package dev.lilac.core;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

public final class ClientConfig {
    private final Path file;
    private final Properties values;
    private final Map<HudModule, HudSettings> hud = new EnumMap<>(HudModule.class);
    private final Map<HudModule, HudStyle> stylePreviews = new EnumMap<>(HudModule.class);
    private final Map<HudModule, HudSettings> modulePreviews = new EnumMap<>(HudModule.class);
    private ZoomSettings zoom;
    private ColorPalette palette;
    private BrightnessSettings brightness;

    private ClientConfig(Path file, Properties values) {
        this.file = file;
        this.values = values;
        for (HudModule module : HudModule.values()) hud.put(module, HudSettings.load(values, module));
        zoom = ZoomSettings.load(values);
        palette = ColorPalette.load(values);
        brightness = BrightnessSettings.load(values);
    }

    public static ClientConfig load(Path file) throws IOException {
        Properties values = new Properties();
        try {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                values.load(reader);
            }
            int schema = Integer.parseInt(values.getProperty("schema", "1"));
            if (schema > 1) throw new IOException("Unsupported config schema " + schema);
            if (schema < 1) throw new IllegalArgumentException("Invalid config schema");
            if(ConfigMigration.apply(values)){
                Files.copy(file,file.resolveSibling(file.getFileName()+".pre-migration-"+UUID.randomUUID()));
                ClientConfig migrated=new ClientConfig(file,values);migrated.write(migrated.hud,migrated.zoom,migrated.palette,migrated.brightness);return migrated;
            }
            return new ClientConfig(file, values);
        } catch (NoSuchFileException missing) {
            return new ClientConfig(file, new Properties());
        } catch (IllegalArgumentException | java.nio.charset.CharacterCodingException invalid) {
            Files.copy(file, file.resolveSibling(file.getFileName() + ".corrupt-" + UUID.randomUUID()));
            ClientConfig recovered = new ClientConfig(file, new Properties());
            recovered.write(recovered.hud, recovered.zoom, recovered.palette, recovered.brightness);
            return recovered;
        }
    }

    public boolean isEnabled(ClientModule module) {
        if(!module.available())return false;
        return module.hasModuleSettings() ? hud(module.hud()).enabled : module == ClientModule.BRIGHTNESS ? brightness.enabled : zoom.enabled;
    }

    public void setEnabled(ClientModule module, boolean enabled) throws IOException {
        if(!module.available())return;
        if (isEnabled(module) == enabled) return;
        if (module.hasModuleSettings()) setHud(module.hud(), hud.get(module.hud()).enabled(enabled));
        else if (module == ClientModule.BRIGHTNESS) setBrightness(brightness.enabled(enabled));
        else setZoom(zoom.enabled(enabled));
    }

    public HudSettings hud(HudModule module) {
        HudSettings settings = modulePreviews.containsKey(module) ? modulePreviews.get(module) : hud.get(module);
        HudStyle preview = stylePreviews.get(module);
        return preview == null ? settings : settings.styled(preview);
    }

    /** Transient rendering state. Unrelated saves never persist these intermediate values. */
    public void previewHudStyle(HudModule module, HudStyle style) { stylePreviews.put(module, style); }
    public void clearHudStylePreview(HudModule module) { stylePreviews.remove(module); }
    public void previewModule(HudModule module, HudSettings settings) { modulePreviews.put(module, settings); }
    public void clearModulePreview(HudModule module) { modulePreviews.remove(module); }

    public void setHud(HudModule module, HudSettings next) throws IOException {
        if (next.mode < 0 || next.mode >= module.modes) throw new IllegalArgumentException("Invalid HUD mode");
        Map<HudModule, HudSettings> updated = new EnumMap<>(hud);
        updated.put(module, next);
        write(updated, zoom, palette, brightness);
        hud.put(module, next);
    }

    HudSettings storedHud(HudModule module){return hud.get(module);}
    public void applyHudSnapshot(Map<HudModule,HudSettings> snapshot)throws IOException{
        Map<HudModule,HudSettings> next=new EnumMap<>(hud);
        for(Map.Entry<HudModule,HudSettings> entry:snapshot.entrySet())if(entry.getKey().rendersHud())next.put(entry.getKey(),entry.getValue());
        write(next,zoom,palette,brightness);hud.clear();hud.putAll(next);stylePreviews.clear();modulePreviews.clear();
    }
    public boolean isFpsEnabled() { return hud(HudModule.FPS).enabled; }
    public void setFpsEnabled(boolean enabled) throws IOException {
        if (enabled != isFpsEnabled()) setHud(HudModule.FPS, hud.get(HudModule.FPS).enabled(enabled));
    }
    public HudPlacement placement() { return hud(HudModule.FPS).placement; }
    public void setPlacement(HudPlacement next) throws IOException {
        HudPlacement current = placement();
        if (next.left != current.left || next.top != current.top || next.percent != current.percent) {
            setHud(HudModule.FPS, hud.get(HudModule.FPS).placed(next));
        }
    }
    public ZoomSettings zoom() { return zoom; }
    public void setZoom(ZoomSettings next) throws IOException {
        write(hud, next, palette, brightness);
        zoom = next;
    }

    public ColorPalette palette() { return palette; }
    public void setPalette(ColorPalette next) throws IOException {
        write(hud, zoom, next, brightness);
        palette = next;
    }

    public BrightnessSettings brightness() { return brightness; }
    public void setBrightness(BrightnessSettings next) throws IOException {
        write(hud, zoom, palette, next);
        brightness = next;
    }

    private void write(Map<HudModule, HudSettings> settings, ZoomSettings zoomSettings, ColorPalette colors, BrightnessSettings light) throws IOException {
        Path directory = file.toAbsolutePath().getParent();
        Files.createDirectories(directory);
        Properties next = new Properties();
        next.putAll(values);
        zoomSettings.store(next);
        colors.store(next);
        light.store(next);
        next.setProperty("schema", "1");
        next.setProperty("referenceRevision",ConfigMigration.REVISION);
        for (HudModule module : HudModule.values()) settings.get(module).store(next, module);
        Path temporary = Files.createTempFile(directory, "lilac-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                next.store(writer, "Lilac Client");
            }
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}




