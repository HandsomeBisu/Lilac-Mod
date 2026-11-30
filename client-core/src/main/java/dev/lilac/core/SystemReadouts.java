package dev.lilac.core;

import java.util.Locale;

public final class SystemReadouts {
    private static final long MIB = 1024L * 1024;
    private SystemReadouts() {}

    public static String heap(long used, long maximum, boolean percent, boolean showMaximum) {
        used = Math.max(0, used);
        maximum = Math.max(0, maximum);
        String value = percent ? maximum == 0 ? "—" : String.format(Locale.ROOT, "%.1f%%", Math.min(100, used / (double)maximum * 100))
                : Long.toString(used / MIB);
        if (showMaximum) value += " / " + maximum / MIB;
        return value + (!percent || showMaximum ? " MiB" : "");
    }

    /** Unsupported measurements are omitted instead of being presented as zero usage. */
    public static String cpu(double load) {
        return !Double.isFinite(load) || load < 0 ? "" : Math.round(Math.min(1, load) * 100) + "%";
    }
}
