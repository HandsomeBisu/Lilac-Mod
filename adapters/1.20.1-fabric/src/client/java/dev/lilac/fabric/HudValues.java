package dev.lilac.fabric;

import dev.lilac.core.ClientConfig;
import dev.lilac.core.HudModule;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

final class HudValues {
    private static final Map<HudModule, String> VALUES = new EnumMap<>(HudModule.class);
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter CLOCK12 = DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.ROOT);
    private static boolean hasPosition;
    private static double lastX, lastZ;
    private static Object lastWorld;
    private static int additionalTicks;

    static String label(HudModule module) {
        return Text.translatable("lilac." + module.id).getString();
    }

    static String value(HudModule module) {
        if(LilacCombatFeatures.handles(module))return LilacCombatFeatures.text(module);
        if(module==HudModule.STOPWATCH)return LilacWorldFeatures.stopwatch();
        if (module == HudModule.CPS) return InputModules.cps();
        if (module == HudModule.DEATH_INFO) return InputModules.deathText();
        return RichHudValues.rich(module) ? RichHudValues.content(module).text() : VALUES.getOrDefault(module, "—"); }

    static void tick(MinecraftClient client, ClientConfig config) {
        AdditionalHudValues.updateClock(client);
        InputModules.tick(client);
        if (client.player == null || client.world == null) {
            hasPosition = false;
            VALUES.clear();
            RichHudValues.clear();
            additionalTicks = 0;
            return;
        }
        RichHudValues.tick(client, config);
        var player = client.player;
        VALUES.put(HudModule.FPS, client.getCurrentFps() + " FPS");
        int coords = config.hud(HudModule.COORDINATES).mode;
        VALUES.put(HudModule.COORDINATES, coords == 0
                ? String.format(Locale.ROOT, "X %d  Y %d  Z %d", player.getBlockX(), player.getBlockY(), player.getBlockZ())
                : String.format(Locale.ROOT, "X %.1f  Y %.1f  Z %.1f", player.getX(), player.getY(), player.getZ()));
        float yaw = (player.getYaw() % 360 + 360) % 360;
        String[] directions = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
        String direction = directions[Math.round(yaw / 45) % 8];
        VALUES.put(HudModule.DIRECTION, direction + (config.hud(HudModule.DIRECTION).mode == 1
                ? String.format(Locale.ROOT, "  %.0f°", yaw) : ""));
        var entry = client.getNetworkHandler() == null ? null : client.getNetworkHandler().getPlayerListEntry(player.getUuid());
        int ping = entry == null ? -1 : entry.getLatency();
        String latency = client.isInSingleplayer() ? Text.translatable("lilac.local").getString() : ping < 0 ? "—" : ping + " ms";
        if (!client.isInSingleplayer() && ping >= 0 && config.hud(HudModule.PING).mode == 1) {
            latency += "  " + Text.translatable(ping < 100 ? "lilac.good" : ping < 250 ? "lilac.normal" : "lilac.high").getString();
        }
        VALUES.put(HudModule.PING, latency);
        int timeMode = config.hud(HudModule.TIME).mode;
        long dayTime = Math.floorMod(client.world.getTimeOfDay() + 6000, 24000);
        VALUES.put(HudModule.TIME, timeMode == 2
                ? String.format(Locale.ROOT, "%02d:%02d", dayTime / 1000, dayTime % 1000 * 60 / 1000)
                : LocalTime.now().format(timeMode == 1 ? CLOCK12 : CLOCK));
        double speed = hasPosition && lastWorld == client.world ? Math.hypot(player.getX() - lastX, player.getZ() - lastZ) * 20 : 0;
        if (speed > 200) speed = 0;
        VALUES.put(HudModule.SPEED, String.format(Locale.ROOT, "%.1f m/s", speed));
        if (additionalTicks++ % 5 == 0) AdditionalHudValues.tick(client, config, VALUES);
        CanonicalHudValues.tick(client,config,VALUES);
        lastX = player.getX();
        lastZ = player.getZ();
        lastWorld = client.world;
        hasPosition = true;
    }
}



