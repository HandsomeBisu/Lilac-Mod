package dev.lilac.core;

public final class ZoomState {
    private double from = 1, target = 1;
    private long started;
    private int duration;
    private boolean active;

    public double factor(long now) {
        if (duration == 0 || now - started >= duration) return target;
        double t = Math.max(0, (now - started) / (double)duration);
        return from + (target - from) * t * t * (3 - 2 * t);
    }

    private void target(double next, int milliseconds, long now) {
        from = factor(now);
        target = next;
        started = now;
        duration = milliseconds;
    }

    public void update(boolean usable, boolean pressed, int initial, int milliseconds, long now) {
        if (!usable) {
            reset();
            return;
        }
        if (pressed != active) {
            active = pressed;
            target(pressed ? initial : 1, milliseconds, now);
        }
    }

    public boolean scroll(double amount, int milliseconds, long now) {
        if (!active || !Double.isFinite(amount) || amount == 0) return false;
        double next = Math.max(2, Math.min(8, target * Math.pow(1.15, Math.max(-20, Math.min(20, amount)))));
        target(next, milliseconds, now);
        return true;
    }

    public boolean active() { return active; }
    public void reset() { active = false; from = target = 1; duration = 0; }
}
