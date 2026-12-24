package net.easyredstone.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Pure Java persistent configuration for Easy Redstone (config/easyredstone.json).
 */
public final class EasyRedstoneConfig {

    public static final int CURRENT_SCHEMA_VERSION = 1;
    public static final String CONFIG_FILE_NAME = "easyredstone.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public static final List<String> DEFAULT_ENABLED_ITEMS = List.of(
            "minecraft:hopper",
            "minecraft:dropper",
            "minecraft:dispenser",
            "minecraft:chest",
            "minecraft:trapped_chest",
            "minecraft:ender_chest",
            "minecraft:barrel",
            "minecraft:shulker_box",
            "minecraft:white_shulker_box",
            "minecraft:orange_shulker_box",
            "minecraft:magenta_shulker_box",
            "minecraft:light_blue_shulker_box",
            "minecraft:yellow_shulker_box",
            "minecraft:lime_shulker_box",
            "minecraft:pink_shulker_box",
            "minecraft:gray_shulker_box",
            "minecraft:light_gray_shulker_box",
            "minecraft:cyan_shulker_box",
            "minecraft:purple_shulker_box",
            "minecraft:blue_shulker_box",
            "minecraft:brown_shulker_box",
            "minecraft:green_shulker_box",
            "minecraft:red_shulker_box",
            "minecraft:black_shulker_box",
            "minecraft:comparator",
            "minecraft:repeater",
            "minecraft:observer",
            "minecraft:redstone",
            "minecraft:piston",
            "minecraft:sticky_piston"
    );

    public static final List<String> DEFAULT_BUCKET_ITEMS = List.of(
            "minecraft:water_bucket",
            "minecraft:lava_bucket",
            "minecraft:powder_snow_bucket",
            "minecraft:milk_bucket",
            "minecraft:cod_bucket",
            "minecraft:salmon_bucket",
            "minecraft:tropical_fish_bucket",
            "minecraft:pufferfish_bucket",
            "minecraft:axolotl_bucket"
    );

    public enum HudCorner {
        OFF("OFF"),
        TOP_LEFT("TOP_LEFT"),
        TOP_RIGHT("TOP_RIGHT"),
        BOTTOM_LEFT("BOTTOM_LEFT"),
        BOTTOM_RIGHT("BOTTOM_RIGHT");

        public final String id;

        HudCorner(String id) {
            this.id = id;
        }

        public String translationKey() {
            return "easyredstone.hud_corner." + id.toLowerCase(Locale.ROOT);
        }

        public HudCorner next() {
            HudCorner[] all = values();
            return all[(ordinal() + 1) % all.length];
        }

        public static HudCorner fromId(String raw) {
            if (raw == null || raw.isBlank()) {
                return TOP_LEFT;
            }
            String normalized = raw.trim().toUpperCase(Locale.ROOT);
            for (HudCorner corner : values()) {
                if (corner.id.equals(normalized)) {
                    return corner;
                }
            }
            return TOP_LEFT;
        }
    }

    public static final class KeybindsSnapshot {
        public String guiKey = "K";
        public String toggleKey = "H";
        public String cycleRotationKey = "NONE";
        public String cycleProfileKey = "NONE";

        public KeybindsSnapshot() {
        }

        public KeybindsSnapshot(String guiKey, String toggleKey, String cycleRotationKey, String cycleProfileKey) {
            this.guiKey = normalizeKeyName(guiKey, "K");
            this.toggleKey = normalizeKeyName(toggleKey, "H");
            this.cycleRotationKey = normalizeKeyName(cycleRotationKey, "NONE");
            this.cycleProfileKey = normalizeKeyName(cycleProfileKey, "NONE");
        }

        public KeybindsSnapshot copy() {
            return new KeybindsSnapshot(guiKey, toggleKey, cycleRotationKey, cycleProfileKey);
        }

        public void sanitize() {
            guiKey = normalizeKeyName(guiKey, "K");
            toggleKey = normalizeKeyName(toggleKey, "H");
            cycleRotationKey = normalizeKeyName(cycleRotationKey, "NONE");
            cycleProfileKey = normalizeKeyName(cycleProfileKey, "NONE");
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof KeybindsSnapshot other)) {
                return false;
            }
            return Objects.equals(guiKey, other.guiKey)
                    && Objects.equals(toggleKey, other.toggleKey)
                    && Objects.equals(cycleRotationKey, other.cycleRotationKey)
                    && Objects.equals(cycleProfileKey, other.cycleProfileKey);
        }

        @Override
        public int hashCode() {
            return Objects.hash(guiKey, toggleKey, cycleRotationKey, cycleProfileKey);
        }
    }

    public static final class KeybindsConfig {
        public String guiKey = "K";
        public String toggleKey = "H";
        public String cycleRotationKey = "NONE";
        public String cycleProfileKey = "NONE";
        public KeybindsSnapshot lastSyncedKeybinds = new KeybindsSnapshot("K", "H", "NONE", "NONE");

        public KeybindsConfig copy() {
            KeybindsConfig out = new KeybindsConfig();
            out.guiKey = this.guiKey;
            out.toggleKey = this.toggleKey;
            out.cycleRotationKey = this.cycleRotationKey;
            out.cycleProfileKey = this.cycleProfileKey;
            out.lastSyncedKeybinds = (this.lastSyncedKeybinds == null)
                    ? new KeybindsSnapshot(this.guiKey, this.toggleKey, this.cycleRotationKey, this.cycleProfileKey)
                    : this.lastSyncedKeybinds.copy();
            return out;
        }

        public KeybindsSnapshot asSnapshot() {
            return new KeybindsSnapshot(guiKey, toggleKey, cycleRotationKey, cycleProfileKey);
        }

        public void applyFromSnapshot(KeybindsSnapshot snap) {
            this.guiKey = normalizeKeyName(snap.guiKey, "K");
            this.toggleKey = normalizeKeyName(snap.toggleKey, "H");
            this.cycleRotationKey = normalizeKeyName(snap.cycleRotationKey, "NONE");
            this.cycleProfileKey = normalizeKeyName(snap.cycleProfileKey, "NONE");
        }

        public void markSynced() {
            this.lastSyncedKeybinds = asSnapshot();
        }

        public void sanitize() {
            guiKey = normalizeKeyName(guiKey, "K");
            toggleKey = normalizeKeyName(toggleKey, "H");
            cycleRotationKey = normalizeKeyName(cycleRotationKey, "NONE");
            cycleProfileKey = normalizeKeyName(cycleProfileKey, "NONE");
            if (lastSyncedKeybinds == null) {
                lastSyncedKeybinds = new KeybindsSnapshot("K", "H", "NONE", "NONE");
            } else {
                lastSyncedKeybinds.sanitize();
            }
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof KeybindsConfig other)) {
                return false;
            }
            return Objects.equals(guiKey, other.guiKey)
                    && Objects.equals(toggleKey, other.toggleKey)
                    && Objects.equals(cycleRotationKey, other.cycleRotationKey)
                    && Objects.equals(cycleProfileKey, other.cycleProfileKey);
        }

        @Override
        public int hashCode() {
            return Objects.hash(guiKey, toggleKey, cycleRotationKey, cycleProfileKey);
        }
    }

    public int schemaVersion = CURRENT_SCHEMA_VERSION;
    public boolean enabledByDefault = true;
    public boolean easyRedstoneEnabled = true;
    public boolean rotationSpooferEnabled = true;
    public boolean smartPlacementEnabled = true;
    public boolean autoAdjustRedstone = true;
    public boolean autoRefillBuckets = true;
    public boolean allowAllBlockItems = false;
    public boolean showActionBarMessage = true;

    public String rotationState = RotationLogic.Mode.AUTO.id();
    public String activeProfile = SafetyProfile.SINGLEPLAYER.id;
    public String theme = GuiTheme.SLATE_CYAN.id;
    public String hudCorner = HudCorner.TOP_LEFT.id;

    public int waitBlockTicks = 40;
    public int waitSyncTicks = 3;
    public int waitVerifyTicks = 2;
    public int extraClickBuffer = 3;
    public int sprintRestoreTicks = 5;
    public int bucketRefillCooldownTicks = 2;
    public double rayTraceReach = 5.0;
    public double rayTraceStep = 0.1;

    public List<String> enabledItems = new ArrayList<>(DEFAULT_ENABLED_ITEMS);
    public List<String> bucketItems = new ArrayList<>(DEFAULT_BUCKET_ITEMS);
    public KeybindsConfig keybinds = new KeybindsConfig();

    private transient Set<String> enabledItemCache = Collections.emptySet();
    private transient Set<String> bucketItemCache = Collections.emptySet();

    public EasyRedstoneConfig() {
        rebuildCaches();
    }

    public static EasyRedstoneConfig createDefaults() {
        EasyRedstoneConfig cfg = new EasyRedstoneConfig();
        cfg.sanitize();
        return cfg;
    }

    public static EasyRedstoneConfig load(Path configDir) {
        Path file = configDir.resolve(CONFIG_FILE_NAME);
        if (!Files.exists(file)) {
            EasyRedstoneConfig defaults = createDefaults();
            defaults.save(configDir);
            return defaults;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            EasyRedstoneConfig parsed = GSON.fromJson(reader, EasyRedstoneConfig.class);
            if (parsed == null) {
                parsed = createDefaults();
            }
            parsed.sanitize();
            return parsed;
        } catch (IOException | JsonParseException ex) {
            EasyRedstoneConfig fallback = createDefaults();
            fallback.save(configDir);
            return fallback;
        }
    }

    public boolean save(Path configDir) {
        sanitize();
        try {
            Files.createDirectories(configDir);
            Path file = configDir.resolve(CONFIG_FILE_NAME);
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(this, writer);
            }
            return true;
        } catch (IOException ex) {
            return false;
        }
    }

    public EasyRedstoneConfig copy() {
        EasyRedstoneConfig out = new EasyRedstoneConfig();
        out.applyFrom(this);
        return out;
    }

    public void applyFrom(EasyRedstoneConfig src) {
        this.schemaVersion = src.schemaVersion;
        this.enabledByDefault = src.enabledByDefault;
        this.easyRedstoneEnabled = src.easyRedstoneEnabled;
        this.rotationSpooferEnabled = src.rotationSpooferEnabled;
        this.smartPlacementEnabled = src.smartPlacementEnabled;
        this.autoAdjustRedstone = src.autoAdjustRedstone;
        this.autoRefillBuckets = src.autoRefillBuckets;
        this.allowAllBlockItems = src.allowAllBlockItems;
        this.showActionBarMessage = src.showActionBarMessage;
        this.rotationState = src.rotationState;
        this.activeProfile = src.activeProfile;
        this.theme = src.theme;
        this.hudCorner = src.hudCorner;
        this.waitBlockTicks = src.waitBlockTicks;
        this.waitSyncTicks = src.waitSyncTicks;
        this.waitVerifyTicks = src.waitVerifyTicks;
        this.extraClickBuffer = src.extraClickBuffer;
        this.sprintRestoreTicks = src.sprintRestoreTicks;
        this.bucketRefillCooldownTicks = src.bucketRefillCooldownTicks;
        this.rayTraceReach = src.rayTraceReach;
        this.rayTraceStep = src.rayTraceStep;
        this.enabledItems = new ArrayList<>(src.enabledItems == null ? DEFAULT_ENABLED_ITEMS : src.enabledItems);
        this.bucketItems = new ArrayList<>(src.bucketItems == null ? DEFAULT_BUCKET_ITEMS : src.bucketItems);
        this.keybinds = (src.keybinds == null) ? new KeybindsConfig() : src.keybinds.copy();
        sanitize();
    }

    public void sanitize() {
        schemaVersion = CURRENT_SCHEMA_VERSION;
        rotationState = RotationLogic.Mode.fromId(rotationState).id();
        activeProfile = SafetyProfile.fromId(activeProfile).id;
        theme = GuiTheme.fromId(theme).id;
        hudCorner = HudCorner.fromId(hudCorner).id;

        waitBlockTicks = clampInt(waitBlockTicks, 5, 200);
        waitSyncTicks = clampInt(waitSyncTicks, 0, 40);
        waitVerifyTicks = clampInt(waitVerifyTicks, 1, 40);
        extraClickBuffer = clampInt(extraClickBuffer, 0, 12);
        sprintRestoreTicks = clampInt(sprintRestoreTicks, 0, 40);
        bucketRefillCooldownTicks = clampInt(bucketRefillCooldownTicks, 0, 20);

        if (!Double.isFinite(rayTraceReach)) {
            rayTraceReach = 5.0;
        }
        rayTraceReach = Math.max(1.0, Math.min(8.0, rayTraceReach));

        if (!Double.isFinite(rayTraceStep)) {
            rayTraceStep = 0.1;
        }
        rayTraceStep = Math.max(0.05, Math.min(0.5, rayTraceStep));

        if (enabledItems == null) {
            enabledItems = new ArrayList<>(DEFAULT_ENABLED_ITEMS);
        } else {
            enabledItems = normalizeIdList(enabledItems);
        }

        if (bucketItems == null || bucketItems.isEmpty()) {
            bucketItems = new ArrayList<>(DEFAULT_BUCKET_ITEMS);
        } else {
            bucketItems = normalizeIdList(bucketItems);
        }

        if (keybinds == null) {
            keybinds = new KeybindsConfig();
        } else {
            keybinds.sanitize();
        }

        rebuildCaches();
    }

    public void rebuildCaches() {
        enabledItemCache = new LinkedHashSet<>(enabledItems == null ? Collections.emptyList() : enabledItems);
        bucketItemCache = new LinkedHashSet<>(bucketItems == null ? Collections.emptyList() : bucketItems);
    }

    public boolean isTargetItemId(String itemId, boolean isBlockItem) {
        if (itemId == null || itemId.isBlank()) {
            return false;
        }
        if (allowAllBlockItems && isBlockItem) {
            return true;
        }
        return enabledItemCache.contains(normalizeItemId(itemId));
    }

    public boolean isItemExplicitlyEnabled(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return false;
        }
        return enabledItemCache.contains(normalizeItemId(itemId));
    }

    public void setItemEnabled(String itemId, boolean enabled) {
        String normalized = normalizeItemId(itemId);
        if (normalized.isEmpty()) {
            return;
        }
        Set<String> set = new LinkedHashSet<>(enabledItems);
        if (enabled) {
            set.add(normalized);
        } else {
            set.remove(normalized);
        }
        enabledItems = new ArrayList<>(set);
        rebuildCaches();
    }

    public boolean isBucketItemId(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return false;
        }
        return bucketItemCache.contains(normalizeItemId(itemId));
    }

    public Set<String> getBucketItemSet() {
        return Collections.unmodifiableSet(bucketItemCache);
    }

    public RotationLogic.Mode getRotationMode() {
        return RotationLogic.Mode.fromId(rotationState);
    }

    public void setRotationMode(RotationLogic.Mode mode) {
        this.rotationState = (mode == null ? RotationLogic.Mode.AUTO : mode).id();
    }

    public GuiTheme getTheme() {
        return GuiTheme.fromId(theme);
    }

    public void setTheme(GuiTheme nextTheme) {
        this.theme = (nextTheme == null ? GuiTheme.SLATE_CYAN : nextTheme).id;
    }

    public HudCorner getHudCorner() {
        return HudCorner.fromId(hudCorner);
    }

    public void setHudCorner(HudCorner corner) {
        this.hudCorner = (corner == null ? HudCorner.TOP_LEFT : corner).id;
    }

    public SafetyProfile getProfile() {
        return SafetyProfile.fromId(activeProfile);
    }

    public boolean hasSameSettingsAs(EasyRedstoneConfig other) {
        if (other == null) {
            return false;
        }
        return enabledByDefault == other.enabledByDefault
                && easyRedstoneEnabled == other.easyRedstoneEnabled
                && rotationSpooferEnabled == other.rotationSpooferEnabled
                && smartPlacementEnabled == other.smartPlacementEnabled
                && autoAdjustRedstone == other.autoAdjustRedstone
                && autoRefillBuckets == other.autoRefillBuckets
                && allowAllBlockItems == other.allowAllBlockItems
                && showActionBarMessage == other.showActionBarMessage
                && Objects.equals(rotationState, other.rotationState)
                && Objects.equals(activeProfile, other.activeProfile)
                && Objects.equals(theme, other.theme)
                && Objects.equals(hudCorner, other.hudCorner)
                && waitBlockTicks == other.waitBlockTicks
                && waitSyncTicks == other.waitSyncTicks
                && waitVerifyTicks == other.waitVerifyTicks
                && extraClickBuffer == other.extraClickBuffer
                && sprintRestoreTicks == other.sprintRestoreTicks
                && bucketRefillCooldownTicks == other.bucketRefillCooldownTicks
                && Double.compare(rayTraceReach, other.rayTraceReach) == 0
                && Double.compare(rayTraceStep, other.rayTraceStep) == 0
                && Objects.equals(enabledItems, other.enabledItems)
                && Objects.equals(bucketItems, other.bucketItems)
                && Objects.equals(keybinds, other.keybinds);
    }

    public static String normalizeItemId(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty()) {
            return "";
        }
        return trimmed.contains(":") ? trimmed : "minecraft:" + trimmed;
    }

    public static String normalizeKeyName(String raw, String fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        return raw.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
    }

    private static List<String> normalizeIdList(List<String> input) {
        Set<String> unique = new LinkedHashSet<>();
        for (String item : input) {
            String normalized = normalizeItemId(item);
            if (!normalized.isEmpty()) {
                unique.add(normalized);
            }
        }
        return new ArrayList<>(unique);
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
