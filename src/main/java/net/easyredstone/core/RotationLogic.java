package net.easyredstone.core;

import java.util.Locale;

/**
 * Pure Java direction & spoof-angle rules for placement orientation.
 * No Minecraft API imports are used here so logic stays version-independent.
 */
public final class RotationLogic {

    private RotationLogic() {
    }

    public enum Mode {
        AUTO("AUTO", "A"),
        DOWN("DOWN", "D"),
        UP("UP", "U"),
        NORTH("NORTH", "N"),
        SOUTH("SOUTH", "S"),
        WEST("WEST", "W"),
        EAST("EAST", "E");

        private final String id;
        private final String shortLabel;

        Mode(String id, String shortLabel) {
            this.id = id;
            this.shortLabel = shortLabel;
        }

        public String id() {
            return id;
        }

        public String shortLabel() {
            return shortLabel;
        }

        public String translationKey() {
            return "easyredstone.rotation." + id.toLowerCase(Locale.ROOT);
        }

        public Mode next() {
            Mode[] values = values();
            return values[(ordinal() + 1) % values.length];
        }

        public Mode previous() {
            Mode[] values = values();
            return values[(ordinal() - 1 + values.length) % values.length];
        }

        public boolean isFixedDirection() {
            return this != AUTO;
        }

        public static Mode fromId(String raw) {
            if (raw == null || raw.isBlank()) {
                return AUTO;
            }
            String normalized = raw.trim().toUpperCase(Locale.ROOT);
            for (Mode mode : values()) {
                if (mode.id.equals(normalized)) {
                    return mode;
                }
            }
            return AUTO;
        }
    }

    public record SpoofAngles(float yaw, float pitch, boolean overrideYaw, boolean overridePitch) {
    }

    public static Mode getOpposite(Mode mode) {
        if (mode == null) {
            return Mode.AUTO;
        }
        return switch (mode) {
            case NORTH -> Mode.SOUTH;
            case SOUTH -> Mode.NORTH;
            case WEST -> Mode.EAST;
            case EAST -> Mode.WEST;
            case UP -> Mode.DOWN;
            case DOWN -> Mode.UP;
            case AUTO -> Mode.AUTO;
        };
    }

    /**
     * Resolves the placement direction from config or schematic, inverting for Observer blocks.
     */
    public static Mode resolveEffectiveDirection(Mode configured, Mode schematicDirection, boolean isObserver) {
        Mode base = (configured == null || configured == Mode.AUTO) ? schematicDirection : configured;
        if (base == null || base == Mode.AUTO) {
            return Mode.AUTO;
        }
        return isObserver ? getOpposite(base) : base;
    }

    /**
     * Computes spoof yaw/pitch from the opposite facing direction so placed directional blocks
     * point toward the requested direction without snapping the visible camera.
     */
    public static SpoofAngles computeSpoofAngles(Mode desiredFacing, float currentYaw, float currentPitch) {
        if (desiredFacing == null || desiredFacing == Mode.AUTO) {
            return new SpoofAngles(currentYaw, currentPitch, false, false);
        }
        Mode opposite = getOpposite(desiredFacing);
        return switch (opposite) {
            case NORTH -> new SpoofAngles(180.0f, 0.0f, true, true);
            case SOUTH -> new SpoofAngles(0.0f, 0.0f, true, true);
            case WEST -> new SpoofAngles(90.0f, 0.0f, true, true);
            case EAST -> new SpoofAngles(-90.0f, 0.0f, true, true);
            case UP -> new SpoofAngles(currentYaw, -90.0f, false, true);
            case DOWN -> new SpoofAngles(currentYaw, 90.0f, false, true);
            case AUTO -> new SpoofAngles(currentYaw, currentPitch, false, false);
        };
    }

    /**
     * Hoppers derive facing from the clicked block face rather than player look yaw/pitch.
     */
    public static boolean shouldIgnoreProperty(String propertyName) {
        if (propertyName == null) {
            return false;
        }
        String normalized = propertyName.trim().toLowerCase(Locale.ROOT);
        return normalized.equals("hopper_facing");
    }

    /**
     * Parses direction names or compound orientation prefixes (for example "east_up" -> EAST).
     */
    public static Mode parseDirection(String raw) {
        if (raw == null || raw.isBlank()) {
            return Mode.AUTO;
        }
        String token = raw.trim().toLowerCase(Locale.ROOT);
        int sep = token.indexOf('_');
        if (sep > 0) {
            token = token.substring(0, sep);
        }
        return switch (token) {
            case "down" -> Mode.DOWN;
            case "up" -> Mode.UP;
            case "north" -> Mode.NORTH;
            case "south" -> Mode.SOUTH;
            case "west" -> Mode.WEST;
            case "east" -> Mode.EAST;
            default -> Mode.AUTO;
        };
    }
}
