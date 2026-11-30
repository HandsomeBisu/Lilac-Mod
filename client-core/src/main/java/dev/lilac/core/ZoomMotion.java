package dev.lilac.core;

/** Accumulates angular input and releases it smoothly without losing total travel. */
public final class ZoomMotion {
    private double pending;

    public double apply(double input, double seconds) {
        pending += input;
        double amount = 1 - Math.exp(-Math.max(0, Math.min(seconds, 0.1)) / 0.025);
        double output = pending * amount;
        pending -= output;
        return output;
    }

    public void reset() { pending = 0; }
}
