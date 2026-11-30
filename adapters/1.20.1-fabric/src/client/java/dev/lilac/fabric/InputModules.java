package dev.lilac.fabric;

import dev.lilac.core.ClickRate;
import dev.lilac.core.ClientConfig;
import dev.lilac.core.HudModule;
import dev.lilac.core.HudOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

public final class InputModules {
    private static ClientConfig config;
    private static final ClickRate LEFT = new ClickRate(), RIGHT = new ClickRate();
    private static final Map<String, Pulse> KEYS = new HashMap<>();
    private static boolean wasDead;
    private static String lastDeath = "", dimension = "";

    static void register(ClientConfig settings) {
        config = settings;
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof DeathScreen) ScreenEvents.afterRender(screen).register((view, draw, mx, my, delta) -> {
                if (!config.hud(HudModule.DEATH_INFO).enabled || !config.hud(HudModule.DEATH_INFO).option(HudOption.DEATH_SCREEN)) return;
                if (lastDeath.isEmpty()) capture(client);
                if (!lastDeath.isEmpty()) draw.drawCenteredTextWithShadow(LilacFonts.renderer(), LilacFonts.renderer().trimToWidth(deathText().replace('\n', ' '), view.width - 20),
                        view.width / 2, Math.max(75, view.height / 4 + 25), config.hud(HudModule.DEATH_INFO).style.textArgb());
            });
        });
    }

    public static void click(long window, int button, int action) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (window != client.getWindow().getHandle() || action != GLFW.GLFW_PRESS || !usable(client)) return;
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) LEFT.record(Util.getMeasuringTimeMs());
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) RIGHT.record(Util.getMeasuringTimeMs());
    }

    private static boolean usable(MinecraftClient client) {
        return client.player != null && client.world != null && client.currentScreen == null && client.isWindowFocused();
    }

    static void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            LEFT.reset(); RIGHT.reset(); KEYS.clear();
            wasDead = false; lastDeath = ""; dimension = "";
            return;
        }
        boolean active = usable(client);
        var options = client.options;
        key("forward", active && options.forwardKey.isPressed());
        key("left", active && options.leftKey.isPressed());
        key("back", active && options.backKey.isPressed());
        key("right", active && options.rightKey.isPressed());
        key("jump", active && options.jumpKey.isPressed());
        key("attack", active && options.attackKey.isPressed());
        key("use", active && options.useKey.isPressed());
        boolean dead = client.player.isDead();
        if (dead && !wasDead && config.hud(HudModule.DEATH_INFO).enabled) {
            capture(client);
            if (config.hud(HudModule.DEATH_INFO).option(HudOption.DEATH_CHAT)) {
                client.inGameHud.getChatHud().addMessage(Text.translatable("lilac.death_message", deathText().replace('\n', ' ')).styled(style -> style.withFont(LilacFonts.UI)));
            }
        }
        wasDead = dead;
    }

    private static void capture(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        var pos = client.player.getBlockPos();
        lastDeath = String.format(Locale.ROOT, "X %d  Y %d  Z %d", pos.getX(), pos.getY(), pos.getZ());
        dimension = client.world.getRegistryKey().getValue().toString();
    }

    static String deathText() {
        return lastDeath.isEmpty() ? "" : lastDeath + (config.hud(HudModule.DEATH_INFO).option(HudOption.DEATH_DIMENSION) ? "\n" + dimension : "");
    }

    static String cps() {
        long now = Util.getMeasuringTimeMs();
        String count = Integer.toString(LEFT.count(now));
        if (config.hud(HudModule.CPS).option(HudOption.CPS_RIGHT)) count += " | " + RIGHT.count(now);
        return count + (config.hud(HudModule.CPS).option(HudOption.CPS_TEXT) ? " CPS" : "");
    }

    private static void key(String id, boolean down) {
        KEYS.computeIfAbsent(id, ignored -> new Pulse()).update(down);
    }

    static float keyStrength(String id) { return KEYS.containsKey(id) ? KEYS.get(id).value() : 0; }

    static HudContent keys(MinecraftClient client) {
        var settings = config.hud(HudModule.KEYSTROKES);
        var options = client.options;
        boolean arrows = settings.mode == 1;
        List<HudContent.Cell> cells = new ArrayList<>();
        cells.add(new HudContent.Cell("forward", arrows ? "↑" : options.forwardKey.getBoundKeyLocalizedText().getString(), 20, 0, 18, 18));
        cells.add(new HudContent.Cell("left", arrows ? "←" : options.leftKey.getBoundKeyLocalizedText().getString(), 0, 20, 18, 18));
        cells.add(new HudContent.Cell("back", arrows ? "↓" : options.backKey.getBoundKeyLocalizedText().getString(), 20, 20, 18, 18));
        cells.add(new HudContent.Cell("right", arrows ? "→" : options.rightKey.getBoundKeyLocalizedText().getString(), 40, 20, 18, 18));
        int y = 40;
        if (settings.option(HudOption.KEYS_MOUSE)) {
            cells.add(new HudContent.Cell("attack", buttonLabel(options.attackKey), 0, y, 28, 18));
            cells.add(new HudContent.Cell("use", buttonLabel(options.useKey), 30, y, 28, 18));
            y += 20;
        }
        if (settings.option(HudOption.KEYS_JUMP)) cells.add(new HudContent.Cell("jump", "—", 0, y, 58, 12));
        return HudContent.keys(cells);
    }

    private static String buttonLabel(net.minecraft.client.option.KeyBinding binding) {
        if (binding.matchesMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT)) return "LMB";
        if (binding.matchesMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT)) return "RMB";
        return binding.getBoundKeyLocalizedText().getString();
    }

    private static final class Pulse {
        private float from, target;
        private long started;
        float value() {
            float t = Math.min(1, (Util.getMeasuringTimeMs() - started) / 120f);
            return from + (target - from) * t * t * (3 - 2 * t);
        }
        void update(boolean pressed) {
            float next = pressed ? 1 : 0;
            if (next == target) return;
            from = value(); target = next; started = Util.getMeasuringTimeMs();
        }
    }
}



