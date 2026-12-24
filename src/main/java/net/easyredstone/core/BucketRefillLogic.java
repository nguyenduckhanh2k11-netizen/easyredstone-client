package net.easyredstone.core;

import java.util.Optional;
import java.util.Set;

/**
 * Pure Java detector for bucket depletion transitions (full bucket -> minecraft:bucket).
 */
public final class BucketRefillLogic {

    public static final String EMPTY_BUCKET_ID = "minecraft:bucket";

    private String lastMainHandItemId = "";
    private int cooldownTicks;

    public Optional<String> tick(String currentMainHandItemId, Set<String> trackedBuckets, int refillCooldownTicks) {
        String current = currentMainHandItemId == null ? "" : currentMainHandItemId;
        if (cooldownTicks > 0) {
            cooldownTicks--;
            lastMainHandItemId = current;
            return Optional.empty();
        }

        Optional<String> refillTarget = Optional.empty();
        if (!lastMainHandItemId.isEmpty()
                && EMPTY_BUCKET_ID.equals(current)
                && trackedBuckets != null
                && trackedBuckets.contains(lastMainHandItemId)) {
            refillTarget = Optional.of(lastMainHandItemId);
            cooldownTicks = Math.max(0, refillCooldownTicks);
        }

        lastMainHandItemId = current;
        return refillTarget;
    }

    public void reset() {
        lastMainHandItemId = "";
        cooldownTicks = 0;
    }
}
