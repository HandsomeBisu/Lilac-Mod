package dev.lilac.fabric;

import dev.lilac.core.ClientConfig;
import dev.lilac.core.HudModule;


import java.io.IOException;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LilacClient implements ClientModInitializer {
    static final Logger LOG = LoggerFactory.getLogger("lilac");
    private boolean fontChecked;

    @Override
    public void onInitializeClient() {
        LilacFonts.register();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            if (client.currentScreen instanceof HudStylePreviewScreen preview) preview.finishHudPreview();
            if (client.currentScreen instanceof ZoomScreen zoom) zoom.finish();
        });
        ClientConfig config;
        try {
            config = ClientConfig.load(FabricLoader.getInstance().getConfigDir().resolve("lilac.properties"));
        } catch (IOException failure) {
            LOG.error("Could not load Lilac settings", failure);
            return;
        }

        TooltipFeatures.register(config);
        Zoom.register(config);
        InputModules.register(config);
        Brightness.register(config);
        PackIcons.register();
        ShieldViewModel.register(config);
        InventoryEnhancements.register(config);
        PotionPresentation.register(config);
        LightLevelOverlay.register(config);
        LilacWorldFeatures.register(config);
        LilacCombatFeatures.register(config);
        LilacFog.register(config);
        LilacOverlays.register(config);
        LilacCrosshair.register(config);
        MouseStrokes.register(config);
        KeyBinding menu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.lilac.settings", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "Lilac Client"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!fontChecked && client.getOverlay() == null) {
                if (Boolean.getBoolean("lilac.fontSmokeTest")) LilacFonts.smokeTest();
                if (Boolean.getBoolean("lilac.moduleSmokeTest")) ModuleSmokeTest.run(client);
                LOG.info("Lilac font ready: Pretendard ExtraBold 800, sample width={}, vanilla width={}",
                        LilacFonts.renderer().getWidth("라일락 Client 800"), client.textRenderer.getWidth("라일락 Client 800"));
                fontChecked = true;
            }
            HudValues.tick(client, config);
            LilacWorldFeatures.tick(client);
            LilacCombatFeatures.tick(client);
            LilacOverlays.tick(client);
            MouseStrokes.tick(client);
            LightLevelOverlay.tick(client);
            PotionPresentation.tick(client);
            while (menu.wasPressed()) {
                if (client.world != null && client.player != null && client.currentScreen == null
                        && client.getOverlay() == null && client.isWindowFocused()) {
                    client.setScreen(new HudMenu(config, menu, menu.isPressed()));
                }
            }
        });
        HudRenderCallback.EVENT.register((draw, delta) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.currentScreen instanceof HudStylePreviewScreen preview) preview.updateHudPreview();
            if (client.player == null || client.options.hudHidden && !HudPreviewContent.editing(client.currentScreen)) return;
            if (!(client.currentScreen instanceof HudMenu)) {
                for (HudModule module : HudModule.values()) {
                    if (!module.rendersHud()) continue;
                    if (HudPreviewContent.visible(client.currentScreen,module,config.hud(module).enabled)) new HudBox(client, module, config.hud(module)).draw(draw);
                }
            }
        });
    }
}






