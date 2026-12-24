package net.easyredstone.runtime;

import net.easyredstone.EasyRedstoneClient;
import net.easyredstone.compat.LitematicaBridge;
import net.easyredstone.compat.McCompat;
import net.easyredstone.core.AdjustStateMachine;
import net.easyredstone.core.EasyRedstoneConfig;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Executes non-blocking Repeater delay / Comparator mode adjustment driven by AdjustStateMachine.
 */
public final class RedstoneAdjuster {

    private static final AdjustStateMachine MACHINE = new AdjustStateMachine();
    private static BlockPos targetPos;

    private RedstoneAdjuster() {
    }

    public static void queueAdjustment(BlockPos pos, int requiredClicks) {
        if (pos == null || requiredClicks <= 0) {
            return;
        }
        EasyRedstoneConfig cfg = EasyRedstoneClient.getConfig();
        targetPos = pos.toImmutable();
        MACHINE.start(requiredClicks, cfg.extraClickBuffer);
    }

    public static boolean isAdjustingTick() {
        return MACHINE.isAdjusting();
    }

    public static void reset() {
        MACHINE.reset();
        targetPos = null;
    }

    public static void onClientTick(MinecraftClient client) {
        if (!MACHINE.isActive()) {
            return;
        }
        if (client == null || client.player == null || client.world == null || client.interactionManager == null
                || !EasyRedstoneClient.isEnabled() || targetPos == null) {
            if (MACHINE.isAdjusting() && client != null && client.player != null) {
                McCompat.restorePlayerInput(client.player);
            }
            reset();
            return;
        }

        EasyRedstoneConfig cfg = EasyRedstoneClient.getConfig();
        BlockState state = client.world.getBlockState(targetPos);
        boolean blockPresent = state != null && !state.isAir();
        boolean matches = blockPresent && LitematicaBridge.matchesSchematicState(targetPos, client.world);

        AdjustStateMachine.StepAction action = MACHINE.tick(
                blockPresent,
                matches,
                cfg.waitBlockTicks,
                cfg.waitSyncTicks,
                cfg.waitVerifyTicks
        );

        switch (action) {
            case REQUEST_DISABLE_SNEAK -> McCompat.sendSneakInput(client.player, false);
            case SEND_RIGHT_CLICK -> {
                Vec3d hitVec = Vec3d.ofCenter(targetPos).add(0.0, 0.5, 0.0);
                BlockHitResult hit = new BlockHitResult(hitVec, Direction.UP, targetPos, false);
                client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, hit);
            }
            case RESTORE_INPUT_AND_FINISH -> {
                McCompat.restorePlayerInput(client.player);
                targetPos = null;
            }
            case NONE -> {
                if (!MACHINE.isActive()) {
                    targetPos = null;
                }
            }
        }
    }
}
