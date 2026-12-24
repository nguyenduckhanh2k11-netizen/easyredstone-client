package net.easyredstone.runtime;

import net.easyredstone.EasyRedstoneClient;
import net.easyredstone.compat.LitematicaBridge;
import net.easyredstone.compat.McCompat;
import net.easyredstone.core.EasyRedstoneConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;

/**
 * Single-entry deferred placement queue coordinating rotation spoofing and follow-up redstone adjustment.
 */
public final class PlacementSpoofer {

    private static final int MAX_WAIT_TICKS = 4;

    private static boolean pending;
    private static boolean spoofSent;
    private static boolean placingNow;
    private static int pendingTicks;

    private static Hand pendingHand;
    private static BlockHitResult pendingHit;
    private static BlockPos pendingPlacePos;
    private static float spoofYaw;
    private static float spoofPitch;
    private static boolean needsFakeSneak;
    private static boolean wasSprinting;

    private PlacementSpoofer() {
    }

    public static void queue(
            Hand hand,
            BlockHitResult hit,
            BlockPos placePos,
            float yaw,
            float pitch,
            boolean fakeSneak,
            boolean sprinting
    ) {
        pendingHand = hand;
        pendingHit = hit;
        pendingPlacePos = placePos == null ? null : placePos.toImmutable();
        spoofYaw = yaw;
        spoofPitch = pitch;
        needsFakeSneak = fakeSneak;
        wasSprinting = sprinting;
        pendingTicks = 0;
        spoofSent = false;
        pending = true;
    }

    public static boolean hasPendingSpoof() {
        return pending && !spoofSent;
    }

    public static float getSpoofYaw() {
        return spoofYaw;
    }

    public static float getSpoofPitch() {
        return spoofPitch;
    }

    public static void markSpoofSent() {
        if (pending) {
            spoofSent = true;
        }
    }

    public static boolean isPlacingNow() {
        return placingNow;
    }

    public static void reset() {
        pending = false;
        spoofSent = false;
        placingNow = false;
        pendingTicks = 0;
        pendingHand = null;
        pendingHit = null;
        pendingPlacePos = null;
        needsFakeSneak = false;
        wasSprinting = false;
    }

    public static void endTick(MinecraftClient client) {
        if (!pending) {
            return;
        }
        if (client == null || client.player == null || client.world == null || client.interactionManager == null
                || !EasyRedstoneClient.isEnabled()) {
            reset();
            return;
        }

        pendingTicks++;
        if (!spoofSent && pendingTicks < MAX_WAIT_TICKS) {
            return;
        }

        Hand hand = pendingHand;
        BlockHitResult hit = pendingHit;
        BlockPos placePos = pendingPlacePos;
        boolean doSneak = needsFakeSneak
                && !client.player.isSneaking()
                && McCompat.isInteractiveBlock(client.world.getBlockState(hit.getBlockPos()).getBlock());
        boolean restoreSprint = wasSprinting;

        // Clear queue before re-entering interactBlock.
        reset();

        placingNow = true;
        try {
            if (doSneak) {
                McCompat.sendSneakInput(client.player, true);
            }
            client.interactionManager.interactBlock(client.player, hand, hit);
            client.player.swingHand(hand);
        } finally {
            if (doSneak) {
                McCompat.restorePlayerInput(client.player);
                if (restoreSprint) {
                    EasyRedstoneClient.requestSprintRestore(EasyRedstoneClient.getConfig().sprintRestoreTicks);
                }
            }
            placingNow = false;
        }

        EasyRedstoneConfig cfg = EasyRedstoneClient.getConfig();
        if (cfg.autoAdjustRedstone && placePos != null && LitematicaBridge.isLoaded()) {
            int requiredClicks = LitematicaBridge.getRequiredAdjustClicks(placePos, client.world);
            if (requiredClicks > 0) {
                RedstoneAdjuster.queueAdjustment(placePos, requiredClicks);
            }
        }
    }
}
