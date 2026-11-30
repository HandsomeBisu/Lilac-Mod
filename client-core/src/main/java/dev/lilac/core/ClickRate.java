package dev.lilac.core;

import java.util.ArrayDeque;

public final class ClickRate {
    private final ArrayDeque<Long> clicks = new ArrayDeque<>();
    public void record(long now) { prune(now); clicks.addLast(now); }
    public int count(long now) { prune(now); return clicks.size(); }
    private void prune(long now) { while (!clicks.isEmpty() && clicks.peekFirst() <= now - 1000) clicks.removeFirst(); }
    public void reset() { clicks.clear(); }
}
