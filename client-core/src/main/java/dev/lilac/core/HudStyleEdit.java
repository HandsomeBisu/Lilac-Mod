package dev.lilac.core;

import java.io.IOException;

/** Live style edits with smooth display values and explicit, coalesced persistence. */
public final class HudStyleEdit {
    private final ClientConfig config;
    private final HudModule module;
    private HudStyle target, saved;
    private final double[] displayed = new double[8];
    private long frame, changedAt;

    public HudStyleEdit(ClientConfig config, HudModule module, long now) {
        this.config = config;
        this.module = module;
        target = saved = config.hud(module).style;
        frame = now;
        for (int i = 0; i < displayed.length; i++) displayed[i] = component(target, i);
    }

    public HudStyle target() { return target; }
    public boolean dirty() { return !same(target, saved); }
    public boolean readyToSave(long now) { return dirty() && now - changedAt >= 250; }

    public void change(HudStyle next, long now) {
        if (same(target, next)) return;
        preview(now);
        target = next;
        changedAt = now;
    }

    public void preview(long now) {
        double blend = 1 - Math.exp(-Math.max(0, now - frame) / 40.0);
        frame = Math.max(frame, now);
        for (int i = 0; i < displayed.length; i++) displayed[i] += (component(target, i) - displayed[i]) * blend;
        config.previewHudStyle(module, new HudStyle((int)Math.round(displayed[0]), rgb(1), rgb(4), (int)Math.round(displayed[7])));
    }

    public void save() throws IOException {
        if (!dirty()) return;
        config.setHud(module, config.hud(module).styled(target));
        saved = target;
    }

    public void clearPreview() { config.clearHudStylePreview(module); }

    private int rgb(int offset) {
        return (int)Math.round(displayed[offset]) << 16 | (int)Math.round(displayed[offset + 1]) << 8 | (int)Math.round(displayed[offset + 2]);
    }

    private static double component(HudStyle style, int i) {
        if (i == 0) return style.opacity;
        if (i == 7) return style.padding;
        int color = i <= 3 ? style.textColor : style.backgroundColor;
        return color >> (2 - (i - 1) % 3) * 8 & 255;
    }

    private static boolean same(HudStyle a, HudStyle b) {
        return a.opacity == b.opacity && a.textColor == b.textColor && a.backgroundColor == b.backgroundColor && a.padding == b.padding;
    }
}
