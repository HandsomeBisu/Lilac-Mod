package dev.lilac.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

public final class ColorPalette {
    public final List<Integer> favorites, recent;

    private ColorPalette(List<Integer> favorites, List<Integer> recent) {
        this.favorites = Collections.unmodifiableList(new ArrayList<>(favorites));
        this.recent = Collections.unmodifiableList(new ArrayList<>(recent));
    }

    private static List<Integer> parse(String value) {
        List<Integer> result = new ArrayList<>();
        if (!value.isEmpty()) for (String color : value.split(",")) {
            int rgb = HudStyle.parseColor(color);
            if (!result.contains(rgb) && result.size() < 8) result.add(rgb);
        }
        return result;
    }

    static ColorPalette load(Properties values) {
        return new ColorPalette(parse(values.getProperty("colors.favorites", "")), parse(values.getProperty("colors.recent", "")));
    }

    public ColorPalette favorite(int color) {
        List<Integer> next = new ArrayList<>(favorites);
        if (next.contains(color)) next.remove(Integer.valueOf(color));
        else {
            next.add(0, color);
            if (next.size() > 8) next.remove(8);
        }
        return new ColorPalette(next, recent);
    }

    public ColorPalette used(int color) {
        List<Integer> next = new ArrayList<>(recent);
        next.remove(Integer.valueOf(color));
        next.add(0, color);
        if (next.size() > 8) next.remove(8);
        return new ColorPalette(favorites, next);
    }

    void store(Properties values) {
        values.setProperty("colors.favorites", encode(favorites));
        values.setProperty("colors.recent", encode(recent));
    }

    private static String encode(List<Integer> colors) {
        List<String> result = new ArrayList<>();
        for (int color : colors) result.add(HudStyle.hex(color));
        return String.join(",", result);
    }
}
