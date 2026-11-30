package dev.lilac.fabric;

import dev.lilac.core.ClientConfig;
import dev.lilac.core.HudModule;
import dev.lilac.core.HudOption;
import dev.lilac.core.HudReadouts;
import dev.lilac.core.PlayTimer;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

final class AdditionalHudValues {
    private static final PlayTimer PLAYTIME = new PlayTimer();
    private static final long LAUNCHED = Util.getMeasuringTimeMs();

    static void updateClock(MinecraftClient client) {
        PLAYTIME.update(client.player != null && client.world != null, client.isPaused(), Util.getMeasuringTimeMs());
    }

    static void tick(MinecraftClient client, ClientConfig config, Map<HudModule, String> values) {
        var server = client.getCurrentServerEntry();
        var address = config.hud(HudModule.SERVER_ADDRESS);
        String text = client.isInSingleplayer() ? Text.translatable("menu.singleplayer").getString()
                : server == null ? "—" : address.mode == 0 ? server.address : server.name;
        if (address.option(HudOption.SERVER_PLAYTIME)) text += "\n" + HudReadouts.duration(PLAYTIME.seconds(), true);
        values.put(HudModule.SERVER_ADDRESS, text);
        var time = config.hud(HudModule.PLAYTIME);
        long seconds = time.mode == 0 ? (Util.getMeasuringTimeMs() - LAUNCHED) / 1000 : PLAYTIME.seconds();
        values.put(HudModule.PLAYTIME, HudReadouts.playtime(seconds, time.option(HudOption.HOURS),
                time.option(HudOption.SECONDS), time.option(HudOption.SUFFIX)));
    }
}
