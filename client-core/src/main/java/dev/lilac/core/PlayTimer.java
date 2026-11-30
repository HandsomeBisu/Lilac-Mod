package dev.lilac.core;

public final class PlayTimer {
    private long elapsed, last;
    private boolean connected, running;

    public void update(boolean inWorld, boolean paused, long now) {
        if (!inWorld) {
            elapsed = 0;
            connected = running = false;
            last = now;
            return;
        }
        if (connected && running) elapsed += Math.max(0, now - last);
        connected = true;
        running = !paused;
        last = now;
    }

    public long seconds() { return elapsed / 1000; }
}

