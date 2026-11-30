package dev.lilac.core;

import dev.lilac.ui.InventoryGridLayout;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

final class ModuleBatchRegression {
    static void run() throws Exception {
        boolean[] occupied = new boolean[36];
        check(new InventoryGridLayout(occupied, false, false, true, 9).slots.length == 0, "Hide empty inventory");
        occupied[0] = true;
        check(new InventoryGridLayout(occupied, false, false, true, 9).slots.length == 0, "Hotbar excluded from empty test");
        InventoryGridLayout main = new InventoryGridLayout(occupied, false, false, false, 9);
        check(main.slots.length == 27 && main.slots[0] == 9 && main.slots[26] == 35, "Main inventory slot ordering");
        check(main.width == 160 && main.height == 52 && main.x(26) == 144 && main.y(26) == 36, "Nine-column bounds");
        InventoryGridLayout full = new InventoryGridLayout(occupied, true, false, true, 9);
        check(full.slots.length == 36 && full.slots[27] == 0 && full.slots[35] == 8 && full.height == 70, "Hotbar appended without duplication");
        boolean[] seen = new boolean[36];
        for (int slot : full.slots) { check(!seen[slot], "Duplicate inventory slot"); seen[slot] = true; }
        occupied[9] = occupied[35] = true;
        InventoryGridLayout compact = new InventoryGridLayout(occupied, true, true, true, 6);
        check(Arrays.equals(compact.slots, new int[]{9, 35, 0}) && compact.width == 52 && compact.height == 16, "Compact ordering");
        InventoryGridLayout six = new InventoryGridLayout(occupied, false, false, true, 6);
        check(six.width == 106 && six.height == 88 && six.x(26) == 36 && six.y(26) == 72, "Six-column bounds");
        boolean invalid = false;
        try { new InventoryGridLayout(occupied, true, false, false, 0); } catch (IllegalArgumentException expected) { invalid = true; }
        check(invalid, "Reject invalid dimensions");
        long mib = 1024L * 1024;
        check(SystemReadouts.heap(128 * mib, 512 * mib, false, true).equals("128 / 512 MiB"), "Heap units");
        check(SystemReadouts.heap(128 * mib, 512 * mib, true, false).equals("25.0%"), "Heap percentage");
        check(SystemReadouts.heap(Long.MAX_VALUE, Long.MAX_VALUE, true, false).equals("100.0%"), "Avoid percentage overflow");
        check(SystemReadouts.heap(-1, 0, true, false).equals("—"), "Unavailable heap limit");
        check(SystemReadouts.cpu(-1).isEmpty() && SystemReadouts.cpu(Double.NaN).isEmpty(), "Do not invent CPU usage");
        check(SystemReadouts.cpu(0).equals("0%") && SystemReadouts.cpu(0.375).equals("38%"), "CPU scale");

        Path dir = Files.createTempDirectory("lilac-module-batch");
        Path file = dir.resolve("lilac.properties");
        try {
            Files.write(file, Arrays.asList("schema=1", "fps.enabled=false", "zoom.factor=6"), StandardCharsets.UTF_8);
            ClientConfig config = ClientConfig.load(file);
            for (HudModule module : new HudModule[]{HudModule.INVENTORY, HudModule.SHIELD_STATUS, HudModule.LIGHT_LEVEL, HudModule.PACK_DISPLAY, HudModule.SYSTEM_RESOURCES}) {
                check(!config.hud(module).enabled, "New modules are off in old configs");
                HudSettings settings = config.hud(module).enabled(true).mode(1)
                        .styled(new HudStyle(0, 0x112233, 0xAABBCC, 7)).placed(new HudPlacement(23, 42, 137));
                for (HudOption option : HudOption.values()) if (option.module == module) settings = settings.option(option, !option.defaultValue);
                config.setHud(module, settings);
                config = ClientConfig.load(file);
                HudSettings restored = config.hud(module);
                check(restored.enabled && restored.mode == 1 && restored.style.opacity == 0 && restored.style.textColor == 0x112233
                        && restored.placement.percent == 137 && restored.placement.left == 23, "Restore module style and placement");
                for (HudOption option : HudOption.values()) if (option.module == module)
                    check(restored.option(option) != option.defaultValue, "Restore module-specific option");
                check(!config.isFpsEnabled() && config.zoom().factor == 6, "Preserve existing module settings");
            }
        } finally { Files.deleteIfExists(file); Files.delete(dir); }
        System.out.println("Lilac module batch checks passed: inventory layout, resource readouts and five-module persistence");
    }

    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
