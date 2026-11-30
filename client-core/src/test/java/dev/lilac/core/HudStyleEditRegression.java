package dev.lilac.core;

import dev.lilac.ui.NoticeAnimation;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.stream.Stream;

final class HudStyleEditRegression {
    static void run() throws Exception {
        Path dir = Files.createTempDirectory("lilac-live-style");
        try {
            Path file = dir.resolve("lilac.properties");
            ClientConfig config = ClientConfig.load(file);
            HudStyleEdit edit = new HudStyleEdit(config, HudModule.FPS, 1000);
            HudStyle target = new HudStyle(0, 0xFF0000, 0xFFCC00, 8);
            edit.change(target, 1000);
            edit.preview(1016);
            check(!Files.exists(file), "Dragging must not write config");
            HudStyle first = config.hud(HudModule.FPS).style;
            check(first.opacity > 0 && first.opacity < 45, "Opacity must ease toward the target");
            check(first.textColor != target.textColor && first.textColor != 0xFFFFFF, "Color must ease in RGB");
            check(!edit.readyToSave(1249) && edit.readyToSave(1250), "Debounce must use input time");
            config.setBrightness(new BrightnessSettings(true, 70));
            check(ClientConfig.load(file).hud(HudModule.FPS).style.opacity == 45, "Other module saves must not persist preview");
            config.setFpsEnabled(false);
            check(ClientConfig.load(file).hud(HudModule.FPS).style.opacity == 45, "Toggles must not persist intermediate style");
            edit.save();
            check(!edit.dirty(), "Successful save clears pending changes");
            HudSettings reloaded = ClientConfig.load(file).hud(HudModule.FPS);
            check(reloaded.style.opacity == 0 && reloaded.style.backgroundColor == 0xFFCC00
                    && reloaded.style.textColor == 0xFF0000 && reloaded.style.padding == 8, "Save final values, not animated values");
            check(!reloaded.enabled, "Style save preserves other properties");
            byte[] saved = Files.readAllBytes(file);
            for (int i = 0; i < 100; i++) edit.preview(1016 + i * 16);
            check(Arrays.equals(saved, Files.readAllBytes(file)), "Frames must never rewrite config");
            check(config.hud(HudModule.FPS).style.opacity == 0, "Preview converges to fully transparent");
            edit.change(new HudStyle(60, 0x102030, 0x405060, 3), 3000);
            edit.change(new HudStyle(80, 0xABCDEF, 0x123456, 6), 3100);
            check(!edit.readyToSave(3349) && edit.readyToSave(3350), "New input delays autosave");
            edit.save();
            edit.clearPreview();
            check(config.hud(HudModule.FPS).style.textColor == 0xABCDEF, "Closing retains the latest color");
            check(ClientConfig.load(file).hud(HudModule.FPS).style.opacity == 80, "Latest opacity survives restart");

            Path blocked = dir.resolve("blocked");
            ClientConfig broken = ClientConfig.load(blocked.resolve("lilac.properties"));
            HudStyleEdit retry = new HudStyleEdit(broken, HudModule.FPS, 0);
            retry.change(target, 1);
            Files.write(blocked, new byte[]{1});
            boolean failed = false;
            try { retry.save(); } catch (IOException expected) { failed = true; }
            check(failed && retry.dirty(), "Failed writes retain the pending target");
            Files.delete(blocked);
            retry.save();
            retry.clearPreview();
            check(ClientConfig.load(blocked.resolve("lilac.properties")).hud(HudModule.FPS).style.textColor == 0xFF0000,
                    "Failed saves can be retried");

            NoticeAnimation notice = new NoticeAnimation();
            check(notice.visibility(0) == 0, "Warning starts hidden");
            notice.show(1000);
            check(notice.visibility(1000) == 0 && notice.visibility(1080) > 0 && notice.visibility(1160) == 1,
                    "Warning animates in");
            notice.show(1200);
            check(notice.visibility(1200) == 1, "Continuous dragging must not restart entrance");
            check(notice.visibility(5600) > 0 && notice.visibility(5600) < 1 && notice.visibility(5700) == 0,
                    "Warning fades out after the last edit");
            notice.show(6000);
            check(notice.visibility(6000) == 0 && notice.visibility(6160) == 1, "Expired warning can appear again");
        } finally {
            try (Stream<Path> paths = Files.walk(dir)) {
                for (Path path : (Iterable<Path>)paths.sorted(Comparator.reverseOrder())::iterator) Files.delete(path);
            }
        }
        System.out.println("Lilac live appearance and warning checks passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
