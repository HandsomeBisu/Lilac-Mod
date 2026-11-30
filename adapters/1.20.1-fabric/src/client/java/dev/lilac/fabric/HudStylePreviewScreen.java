package dev.lilac.fabric;

/** Update before the HUD callback so the world HUD and screen preview share a frame. */
interface HudStylePreviewScreen {
    dev.lilac.core.HudModule previewModule();
    void updateHudPreview();
    void finishHudPreview();
}
