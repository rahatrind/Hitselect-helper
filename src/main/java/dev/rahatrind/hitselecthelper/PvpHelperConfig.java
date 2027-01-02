package dev.rahatrind.hitselecthelper;

import java.util.EnumMap;

final class PvpHelperConfig {
    int protectedHotbarMask;
    int protectedSlotCursor;
    int lowDurabilityPercent = 20;
    int lowStockThreshold = 4;
    KitPreset preset = KitPreset.CUSTOM;
    EnumMap<HelperFeature, Boolean> features = new EnumMap<>(HelperFeature.class);

    void normalize() {
        lowDurabilityPercent = clamp(lowDurabilityPercent, 5, 60);
        lowStockThreshold = clamp(lowStockThreshold, 1, 32);
        protectedHotbarMask &= 0x1ff;
        protectedSlotCursor = clamp(protectedSlotCursor, 0, 8);
        if (features == null) {
            features = new EnumMap<>(HelperFeature.class);
        }
        if (preset == null) {
            preset = KitPreset.CUSTOM;
        }
        for (HelperFeature feature : HelperFeature.values()) {
            features.putIfAbsent(feature, feature.defaultEnabled);
        }
    }

    boolean enabled(HelperFeature feature) {
        return features.getOrDefault(feature, feature.defaultEnabled);
    }

    void setEnabled(HelperFeature feature, boolean enabled) {
        features.put(feature, enabled);
    }

    PvpHelperConfig copy() {
        PvpHelperConfig copy = new PvpHelperConfig();
        copy.protectedHotbarMask = protectedHotbarMask;
        copy.protectedSlotCursor = protectedSlotCursor;
        copy.lowDurabilityPercent = lowDurabilityPercent;
        copy.lowStockThreshold = lowStockThreshold;
        copy.preset = preset;
        copy.features.putAll(features);
        copy.normalize();
        return copy;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}

enum KitPreset {
    UHC,
    SWORD,
    MACE,
    CRYSTAL,
    LOW_FPS,
    HIGH_PING,
    CUSTOM;

    KitPreset next() {
        return values()[(ordinal() + 1) % values().length];
    }
}

enum HelperFeature {
    SCREEN_BUTTONS("Inventory/chest buttons", true),
    INVENTORY_SORT("Sort player inventory", true),
    CONTAINER_SORT("Sort containers", true),
    STACK_ITEMS("Stack matching items", true),
    TAKE_ITEMS("Take container items", true),
    DUMP_ITEMS("Deposit inventory", true),
    PROTECTED_HOTBAR("Protect selected hotbar slots", false),
    COMBAT_CUES("Quiet combat audio cues", true),
    SURVIVAL_TIPS("Post-fight survival tips", true),
    DUEL_SUMMARY("Post-fight duel summary", true),
    AUTO_TUNE("Kit preset auto-tuner", false),
    AI_RECOMMENDATIONS("Offline AI recommendations", false),
    COMPATIBILITY("Performance-mod compatibility check", true);

    final String label;
    final boolean defaultEnabled;

    HelperFeature(String label, boolean defaultEnabled) {
        this.label = label;
        this.defaultEnabled = defaultEnabled;
    }
}
