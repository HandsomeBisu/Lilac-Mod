package dev.lilac.ui;

/** Retriggering extends a notice without restarting its entrance animation. */
public final class NoticeAnimation {
    private long opened = -1, lastShown;

    public void show(long now) {
        if (opened < 0 || now - lastShown >= 4500) opened = now;
        lastShown = now;
    }

    public float visibility(long now) {
        if (opened < 0) return 0;
        float enter = Math.max(0, Math.min(1, (now - opened) / 160f));
        float leave = Math.max(0, Math.min(1, (lastShown + 4500 - now) / 200f));
        return Math.min(1 - (1 - enter) * (1 - enter) * (1 - enter), leave * leave * (3 - 2 * leave));
    }
}
