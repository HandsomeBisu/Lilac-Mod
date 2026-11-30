package dev.lilac.core;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Stream;

public final class ConfigRegression {
    public static void main(String[] args) throws Exception {
        PresetRegression.run();
        HudStyleEditRegression.run();
        ModuleBatchRegression.run();
        ModuleParityRegression.run();
        LilacBehaviorRegression.run();
        LilacVisualRegression.run();
        HudSnapRegression.run();
        require(dev.lilac.ui.FontPixels.densityKey(2, 1) == 200);
        require(dev.lilac.ui.FontPixels.densityKey(3, 1.37) == 411);
        require(dev.lilac.ui.FontPixels.densityKey(4, 0.5) == 200);
        require(dev.lilac.ui.FontPixels.densityKey(2, Double.NaN) == 100);
        require(dev.lilac.ui.FontPixels.densityKey(20, 3) == 1600);
        require(dev.lilac.ui.FontPixels.snap(1.24f, 2) == 1);
        require(dev.lilac.ui.FontPixels.snap(-1.24f, 2) == -1);
        float aligned = dev.lilac.ui.FontPixels.local(7.2f, 1.37f, 0.25f, 2);
        require(Math.abs((aligned * 1.37f + 0.25f) * 2 - Math.round((aligned * 1.37f + 0.25f) * 2)) < 0.0001f);
        require(dev.lilac.ui.FontPixels.local(7.2f, 0, 0, 2) == 7.2f);
        Path dir = Files.createTempDirectory("lilac-test");
        try {
            Path file = dir.resolve("lilac.properties");
            ClientConfig config = ClientConfig.load(file);
            require(config.isFpsEnabled());
            config.setFpsEnabled(true);
            require(!Files.exists(file));
            config.setFpsEnabled(false);
            require(!ClientConfig.load(file).isFpsEnabled());
            Files.write(file, Arrays.asList("schema=1"), StandardCharsets.UTF_8);
            require(ClientConfig.load(file).isFpsEnabled());
            config = ClientConfig.load(file);
            require(config.placement().percent == 100 && config.placement().left == 8);
            HudPlacement edge = config.placement().moved(999, 999, 300, 200).scaled(30);
            config.setPlacement(edge);
            config.setFpsEnabled(false);
            config = ClientConfig.load(file);
            require(!config.isFpsEnabled() && config.placement().percent == 130);
            require(config.placement().x(600, 70) == 530 && config.placement().y(400, 30) == 370);
            config.setFpsEnabled(true);
            require(ClientConfig.load(file).placement().left == edge.left);
            require(edge.scaled(100).percent == 200 && edge.scaled(-100).percent == 50);
            HudPlacement start = new HudPlacement(80, 50, 100);
            for (boolean west : new boolean[] {true, false}) {
                for (boolean north : new boolean[] {true, false}) {
                    HudPlacement resized = start.resized(west ? -20 : 20, north ? -10 : 10,
                            west, north, 40, 20, 300, 200);
                    require(resized.percent == 150);
                    require(resized.x(300, 60) == (west ? 60 : 80));
                    require(resized.y(200, 30) == (north ? 40 : 50));
                    config.setPlacement(resized);
                    HudPlacement saved = ClientConfig.load(file).placement();
                    require(saved.percent == resized.percent && saved.left == resized.left && saved.top == resized.top);
                }
            }
            require(start.resized(-100, -100, false, false, 40, 20, 300, 200).percent == 50);
            HudPlacement nearEdge = new HudPlacement(10, 10, 100);
            require(nearEdge.resized(-200, -100, true, true, 40, 20, 300, 200).percent == 125);
            require(!config.zoom().enabled && config.zoom().value(ZoomValue.START)==765 && config.zoom().duration==250);
            config.setZoom(new ZoomSettings(true, true, 7, 250));
            config.setFpsEnabled(false);
            config = ClientConfig.load(file);
            require(config.zoom().enabled && config.zoom().toggle && config.zoom().factor == 7 && config.zoom().duration == 250);
            ZoomState zoom = new ZoomState();
            zoom.update(true, true, 4, 150, 1000);
            require(zoom.factor(1000) == 1 && zoom.factor(1150) == 4);
            require(zoom.scroll(1, 100, 1200));
            require(zoom.factor(1300) > 4);
            require(zoom.scroll(1000, 0, 1300) && zoom.factor(1300) == 8);
            require(zoom.scroll(-1000, 0, 1300) && zoom.factor(1300) == 2);
            zoom.update(true, false, 4, 150, 1400);
            require(!zoom.scroll(1, 100, 1400) && zoom.factor(1550) == 1);
            zoom.update(true, true, 4, 0, 1600);
            require(zoom.factor(1600) == 4);
            zoom.update(false, true, 4, 150, 1700);
            require(zoom.factor(1700) == 1 && !zoom.active());
            require(!zoom.scroll(1, 100, 1800));
            ZoomMotion motion = new ZoomMotion();
            double total = motion.apply(12, 1.0 / 60);
            require(total > 0 && total < 12);
            for (int i = 0; i < 120; i++) total += motion.apply(0, 1.0 / 60);
            require(Math.abs(total - 12) < 0.00001);
            motion.apply(12, 1.0 / 60);
            motion.reset();
            require(motion.apply(0, 1.0 / 60) == 0);
            for (HudModule module : HudModule.values()) {
                require(config.hud(module).placement.percent >= 50);
                if (module != HudModule.FPS) require(!config.hud(module).enabled);
                HudSettings s = new HudSettings(true, new HudPlacement(-19, 22, 140), false, true, module.modes - 1);
                config.setHud(module, s);
                config.setZoom(new ZoomSettings(true, false, 3, 100));
                config = ClientConfig.load(file);
                require(config.hud(module).enabled && !config.hud(module).background && config.hud(module).shadow);
                require(config.hud(module).placement.left == -19 && config.hud(module).placement.percent == 140);
                require(config.hud(module).mode == module.modes - 1);
                config.setHud(module, config.hud(module).enabled(false));
                require(ClientConfig.load(file).hud(module).placement.percent == 140);
            }
            Path legacyFile = dir.resolve("legacy.properties");
            Files.write(legacyFile, Arrays.asList("schema=1", "fps.enabled=false", "fps.x=-11", "fps.y=31", "fps.scale=170", "zoom.factor=6"), StandardCharsets.UTF_8);
            ClientConfig legacy = ClientConfig.load(legacyFile);
            legacy.setHud(HudModule.TIME, HudModule.TIME.defaults().enabled(true));
            legacy = ClientConfig.load(legacyFile);
            require(!legacy.isFpsEnabled() && legacy.placement().left == -11 && legacy.placement().top == 31 && legacy.placement().percent == 170);
            require(legacy.zoom().factor == 6 && legacy.hud(HudModule.TIME).enabled);
            require(legacy.hud(HudModule.TIME).style.opacity == 45 && legacy.hud(HudModule.TIME).style.textColor == 0xFFFFFF);
            for (HudModule module : HudModule.values()) {
                HudStyle style = new HudStyle(23, 0x12ABEF, 0x283444, 9);
                legacy.setHud(module, legacy.hud(module).styled(style));
                legacy.setHud(module, legacy.hud(module).enabled(false).placed(new HudPlacement(15, -30, 130)));
                legacy.setZoom(new ZoomSettings(true, true, 5, 50));
                legacy = ClientConfig.load(legacyFile);
                HudStyle savedStyle = legacy.hud(module).style;
                require(savedStyle.opacity == 23 && savedStyle.textColor == 0x12ABEF && savedStyle.backgroundColor == 0x283444 && savedStyle.padding == 9);
            }
            require(HudStyle.parseColor("#12aBeF") == 0x12ABEF && HudStyle.hex(0x12ABEF).equals("#12ABEF"));
            require(new HudStyle(0, 0, 0, 0).backgroundArgb() == 0);
            require(new HudStyle(100, 0, 0x123456, 12).backgroundArgb() == 0xFF123456);
            require(new HudStyle(100, 0, 0, 0).textArgb() == 0xFF000000);
            boolean rejectedColor = false;
            try { HudStyle.parseColor("#ZZ0000"); } catch (IllegalArgumentException invalid) { rejectedColor = true; }
            require(rejectedColor);
            boolean rejectedOpacity = false;
            try { new HudStyle(101, 0, 0, 0); } catch (IllegalArgumentException invalid) { rejectedOpacity = true; }
            require(rejectedOpacity);
            for (int color : new int[] {0xFFFFFF, 0, 0xFF0000, 0x00FF00, 0x0000FF, 0x123456, 0xEAF1D8}) {
                require(HsvColor.fromRgb(color).rgb() == color);
            }
            require(new HsvColor(0, 0, 1).rgb() == 0xFFFFFF);
            require(new HsvColor(1, 1, 1).rgb() == 0xFF0000);
            ColorPalette palette = legacy.palette().favorite(0x123456).used(0x123456).used(0xFFFFFF).used(0x123456);
            legacy.setPalette(palette);
            legacy.setZoom(new ZoomSettings(true, true, 5, 100));
            legacy = ClientConfig.load(legacyFile);
            require(legacy.palette().favorites.contains(0x123456));
            require(legacy.palette().recent.size() == 2 && legacy.palette().recent.get(0) == 0x123456);
            legacy.setPalette(legacy.palette().favorite(0x123456));
            require(!ClientConfig.load(legacyFile).palette().favorites.contains(0x123456));
            for (int i = 0; i < 20; i++) legacy.setPalette(legacy.palette().used(i));
            require(ClientConfig.load(legacyFile).palette().recent.size() == 8);
            java.util.Set<String> moduleIds = new java.util.HashSet<>();
            for (ClientModule module : ClientModule.values()) {
                require(moduleIds.add(module.id) && ClientModule.byId(module.id) == module);
                require(module.isHud() == (module.category == ClientModule.Category.HUD));
                if(!module.available()){require(!legacy.isEnabled(module));continue;}
                legacy.setEnabled(module, true);
                require(ClientConfig.load(legacyFile).isEnabled(module));
                legacy.setEnabled(module, false);
                legacy = ClientConfig.load(legacyFile);
                require(!legacy.isEnabled(module));
            }
            require(ClientModule.values().length == HudModule.values().length + 2);
            boolean unknown = false;
            try { ClientModule.byId("missing"); } catch (IllegalArgumentException invalid) { unknown = true; }
            require(unknown);
            PlayTimer timer = new PlayTimer();
            timer.update(true, false, 1000);
            timer.update(true, false, 6000);
            require(timer.seconds() == 5);
            timer.update(true, true, 7000);
            timer.update(true, true, 9000);
            timer.update(true, false, 10000);
            timer.update(true, false, 12000);
            require(timer.seconds() == 8);
            timer.update(false, false, 13000);
            require(timer.seconds() == 0);
            require(HudReadouts.duration(3661, true).equals("1:01:01"));
            require(HudReadouts.duration(3661, false).equals("61:01"));
            require(HudReadouts.playtime(3661, true, false, false).equals("1:01"));
            require(HudReadouts.playtime(3661, false, true, true).equals("61m 1s"));
            require(HudReadouts.durability(100, 25, true).equals("75%"));
            require(HudReadouts.durability(0, 25, false).isEmpty());
            for (HudOption option : HudOption.values()) {
                HudSettings settings = legacy.hud(option.module);
                legacy.setHud(option.module, settings.option(option, !option.defaultValue));
                legacy.setHud(option.module, legacy.hud(option.module).background(false).shadow(true).mode(option.module.modes - 1));
                legacy = ClientConfig.load(legacyFile);
                require(legacy.hud(option.module).option(option) == !option.defaultValue);
                require(legacy.hud(option.module).style.textColor == 0x12ABEF);
            }
            dev.lilac.ui.HudListLayout emptyLayout = new dev.lilac.ui.HudListLayout(new int[0], new int[0], 4, false, false);
            require(emptyLayout.empty && emptyLayout.width == 0 && emptyLayout.height == 0);
            dev.lilac.ui.HudListLayout armorLayout = new dev.lilac.ui.HudListLayout(new int[]{40, 35}, new int[]{16, 16}, 4, false, false);
            require(!armorLayout.empty && armorLayout.width == 48 && armorLayout.height == 43);
            dev.lilac.ui.HudListLayout effectsLayout = new dev.lilac.ui.HudListLayout(new int[]{50, 60}, new int[]{20, 20}, 4, false, true);
            require(effectsLayout.y[1] == 35 && effectsLayout.height == 59);
            dev.lilac.ui.HudListLayout horizontal = new dev.lilac.ui.HudListLayout(new int[]{50, 60}, new int[]{20, 20}, 4, true, true);
            require(horizontal.width == 129 && horizontal.height == 28);
            dev.lilac.ui.ScrollViewport viewport = new dev.lilac.ui.ScrollViewport();
            viewport.configure(302, 185);
            require(viewport.maximum() == 117);
            require(dev.lilac.ui.ScrollViewport.intersects(170, 90, 0, 185));
            require(!dev.lilac.ui.ScrollViewport.intersects(185, 90, 0, 185));
            viewport.scroll(1000);
            viewport.advance(1000);
            require(viewport.offset() == 117);
            viewport.configure(40, 185);
            require(viewport.offset() == 0 && viewport.maximum() == 0);
            ClickRate clicks = new ClickRate();
            clicks.record(1000);
            clicks.record(1500);
            require(clicks.count(1999) == 2);
            require(clicks.count(2000) == 1);
            require(clicks.count(2500) == 0);
            clicks.record(2600); clicks.reset();
            require(clicks.count(2600) == 0);
            require(new BrightnessSettings(false, 100).apply(0.2f) == 0.2f);
            require(new BrightnessSettings(true, 80).apply(0.2f) == 0.8f);
            require(new BrightnessSettings(true, 80).apply(0.9f) == 0.9f);
            legacy.setBrightness(new BrightnessSettings(true, 73));
            legacy.setZoom(new ZoomSettings(true, false, 7, 100));
            legacy.setHud(HudModule.FPS, legacy.hud(HudModule.FPS).enabled(true));
            legacy = ClientConfig.load(legacyFile);
            require(legacy.brightness().enabled && legacy.brightness().strength == 73);
            legacy.setEnabled(ClientModule.BRIGHTNESS, false);
            require(ClientConfig.load(legacyFile).brightness().strength == 73);
            require(legacy.zoom().factor == 7);
            byte[] bad = "fps.enabled=broken".getBytes(StandardCharsets.UTF_8);
            Files.write(file, bad);
            require(ClientConfig.load(file).isFpsEnabled());
            try (Stream<Path> entries = Files.list(dir)) {
                Path backup = entries.filter(p -> p.toString().contains(".corrupt-")).findFirst().get();
                require(Arrays.equals(bad, Files.readAllBytes(backup)));
            }
            require(ClientConfig.load(file).isFpsEnabled());
            require(HudPlacement.FPS.x(30, 26) == 4 && HudPlacement.FPS.y(6, 12) == 0);
        } finally {
            try (Stream<Path> entries = Files.list(dir)) {
                for (Path path : (Iterable<Path>) entries::iterator) Files.delete(path);
            }
            Files.delete(dir);
        }
        DetailLayoutRegression.run();
        System.out.println("Lilac config and HUD checks passed");
    }

    private static void require(boolean valid) {
        if (!valid) throw new AssertionError();
    }
}














