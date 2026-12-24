package net.easyredstone.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Three one-click safety profiles plus traversal-safe JSON export/import under config/easyredstone/profiles/.
 */
public enum SafetyProfile {
    SINGLEPLAYER(
            "SINGLEPLAYER",
            "SP",
            "easyredstone.profile.singleplayer",
            "easyredstone.profile.singleplayer.desc",
            false
    ),
    LITEMATICA_BUILD(
            "LITEMATICA_BUILD",
            "LIT",
            "easyredstone.profile.litematica_build",
            "easyredstone.profile.litematica_build.desc",
            true
    ),
    SAFE_SERVER(
            "SAFE_SERVER",
            "SAFE",
            "easyredstone.profile.safe_server",
            "easyredstone.profile.safe_server.desc",
            false
    );

    public static final String PROFILES_SUBDIR = "easyredstone/profiles";
    private static final Pattern SAFE_NAME = Pattern.compile("^[a-zA-Z0-9_-]{1,48}$");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public final String id;
    public final String shortTag;
    public final String nameKey;
    public final String descKey;
    public final boolean antiCheatRisk;

    SafetyProfile(String id, String shortTag, String nameKey, String descKey, boolean antiCheatRisk) {
        this.id = id;
        this.shortTag = shortTag;
        this.nameKey = nameKey;
        this.descKey = descKey;
        this.antiCheatRisk = antiCheatRisk;
    }

    public SafetyProfile next() {
        SafetyProfile[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public void applyTo(EasyRedstoneConfig config) {
        if (config == null) {
            return;
        }
        config.activeProfile = this.id;
        switch (this) {
            case SINGLEPLAYER -> {
                config.easyRedstoneEnabled = true;
                config.rotationSpooferEnabled = true;
                config.smartPlacementEnabled = true;
                config.autoAdjustRedstone = true;
                config.autoRefillBuckets = true;
                config.waitBlockTicks = 40;
                config.waitSyncTicks = 3;
                config.waitVerifyTicks = 2;
                config.extraClickBuffer = 3;
                config.sprintRestoreTicks = 5;
            }
            case LITEMATICA_BUILD -> {
                config.easyRedstoneEnabled = true;
                config.rotationSpooferEnabled = true;
                config.smartPlacementEnabled = true;
                config.autoAdjustRedstone = true;
                config.autoRefillBuckets = true;
                config.setRotationMode(RotationLogic.Mode.AUTO);
                config.waitBlockTicks = 40;
                config.waitSyncTicks = 3;
                config.waitVerifyTicks = 2;
                config.extraClickBuffer = 3;
                config.sprintRestoreTicks = 5;
            }
            case SAFE_SERVER -> {
                // Disables rotation spoof, rapid auto-click repeat, and automatic inventory swap.
                config.rotationSpooferEnabled = false;
                config.autoAdjustRedstone = false;
                config.smartPlacementEnabled = false;
                config.autoRefillBuckets = false;
                config.setRotationMode(RotationLogic.Mode.AUTO);
            }
        }
        config.sanitize();
    }

    public static SafetyProfile fromId(String raw) {
        if (raw == null || raw.isBlank()) {
            return SINGLEPLAYER;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        for (SafetyProfile profile : values()) {
            if (profile.id.equals(normalized)) {
                return profile;
            }
        }
        return SINGLEPLAYER;
    }

    public static boolean isSafeProfileName(String name) {
        if (name == null) {
            return false;
        }
        String trimmed = name.trim();
        if (trimmed.isEmpty() || trimmed.contains("..") || trimmed.contains("/") || trimmed.contains("\\")) {
            return false;
        }
        return SAFE_NAME.matcher(trimmed).matches();
    }

    /**
     * Resolves a profile JSON file strictly inside config/easyredstone/profiles/ (blocks path traversal).
     */
    public static Path resolveSafeProfilePath(Path configDir, String name) {
        if (configDir == null || !isSafeProfileName(name)) {
            return null;
        }
        Path profilesDir = configDir.toAbsolutePath().normalize().resolve("easyredstone").resolve("profiles").normalize();
        Path target = profilesDir.resolve(name.trim() + ".json").normalize();
        if (!target.startsWith(profilesDir) || !target.getParent().equals(profilesDir)) {
            return null;
        }
        return target;
    }

    public static final class ProfilePayload {
        public int schemaVersion = EasyRedstoneConfig.CURRENT_SCHEMA_VERSION;
        public String activeProfile = SINGLEPLAYER.id;
        public boolean easyRedstoneEnabled = true;
        public boolean rotationSpooferEnabled = true;
        public boolean smartPlacementEnabled = true;
        public boolean autoAdjustRedstone = true;
        public boolean autoRefillBuckets = true;
        public boolean allowAllBlockItems = false;
        public String rotationState = RotationLogic.Mode.AUTO.id();
        public int waitBlockTicks = 40;
        public int waitSyncTicks = 3;
        public int waitVerifyTicks = 2;
        public int extraClickBuffer = 3;
        public int sprintRestoreTicks = 5;
        public double rayTraceReach = 5.0;
        public double rayTraceStep = 0.1;
        public List<String> enabledItems = new ArrayList<>();

        static ProfilePayload fromConfig(EasyRedstoneConfig cfg) {
            ProfilePayload p = new ProfilePayload();
            p.schemaVersion = cfg.schemaVersion;
            p.activeProfile = cfg.activeProfile;
            p.easyRedstoneEnabled = cfg.easyRedstoneEnabled;
            p.rotationSpooferEnabled = cfg.rotationSpooferEnabled;
            p.smartPlacementEnabled = cfg.smartPlacementEnabled;
            p.autoAdjustRedstone = cfg.autoAdjustRedstone;
            p.autoRefillBuckets = cfg.autoRefillBuckets;
            p.allowAllBlockItems = cfg.allowAllBlockItems;
            p.rotationState = cfg.rotationState;
            p.waitBlockTicks = cfg.waitBlockTicks;
            p.waitSyncTicks = cfg.waitSyncTicks;
            p.waitVerifyTicks = cfg.waitVerifyTicks;
            p.extraClickBuffer = cfg.extraClickBuffer;
            p.sprintRestoreTicks = cfg.sprintRestoreTicks;
            p.rayTraceReach = cfg.rayTraceReach;
            p.rayTraceStep = cfg.rayTraceStep;
            p.enabledItems = new ArrayList<>(cfg.enabledItems);
            return p;
        }

        void applyTo(EasyRedstoneConfig cfg) {
            cfg.activeProfile = this.activeProfile;
            cfg.easyRedstoneEnabled = this.easyRedstoneEnabled;
            cfg.rotationSpooferEnabled = this.rotationSpooferEnabled;
            cfg.smartPlacementEnabled = this.smartPlacementEnabled;
            cfg.autoAdjustRedstone = this.autoAdjustRedstone;
            cfg.autoRefillBuckets = this.autoRefillBuckets;
            cfg.allowAllBlockItems = this.allowAllBlockItems;
            cfg.rotationState = this.rotationState;
            cfg.waitBlockTicks = this.waitBlockTicks;
            cfg.waitSyncTicks = this.waitSyncTicks;
            cfg.waitVerifyTicks = this.waitVerifyTicks;
            cfg.extraClickBuffer = this.extraClickBuffer;
            cfg.sprintRestoreTicks = this.sprintRestoreTicks;
            cfg.rayTraceReach = this.rayTraceReach;
            cfg.rayTraceStep = this.rayTraceStep;
            if (this.enabledItems != null) {
                cfg.enabledItems = new ArrayList<>(this.enabledItems);
            }
            cfg.sanitize();
        }
    }

    public static boolean exportProfile(Path configDir, String name, EasyRedstoneConfig source) {
        if (source == null) {
            return false;
        }
        Path target = resolveSafeProfilePath(configDir, name);
        if (target == null) {
            return false;
        }
        try {
            Files.createDirectories(target.getParent());
            try (Writer writer = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
                GSON.toJson(ProfilePayload.fromConfig(source), writer);
            }
            return true;
        } catch (IOException ex) {
            return false;
        }
    }

    public static boolean importProfile(Path configDir, String name, EasyRedstoneConfig targetConfig) {
        if (targetConfig == null) {
            return false;
        }
        Path file = resolveSafeProfilePath(configDir, name);
        if (file == null || !Files.isRegularFile(file)) {
            return false;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            ProfilePayload payload = GSON.fromJson(reader, ProfilePayload.class);
            if (payload == null) {
                return false;
            }
            payload.applyTo(targetConfig);
            return true;
        } catch (IOException | JsonParseException ex) {
            return false;
        }
    }

    public static List<String> listProfiles(Path configDir) {
        if (configDir == null) {
            return Collections.emptyList();
        }
        Path profilesDir = configDir.toAbsolutePath().normalize().resolve("easyredstone").resolve("profiles").normalize();
        if (!Files.isDirectory(profilesDir)) {
            return Collections.emptyList();
        }
        List<String> names = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(profilesDir, "*.json")) {
            for (Path entry : stream) {
                String filename = entry.getFileName().toString();
                if (filename.endsWith(".json")) {
                    String base = filename.substring(0, filename.length() - 5);
                    if (isSafeProfileName(base)) {
                        names.add(base);
                    }
                }
            }
        } catch (IOException ignored) {
            return Collections.emptyList();
        }
        Collections.sort(names);
        return names;
    }
}
