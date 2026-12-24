package net.easyredstone.compat;

import net.easyredstone.core.RotationLogic;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Optional;

/**
 * Soft-linked facade for Litematica.
 * Contains zero Litematica imports so Easy Redstone never crashes when Litematica is missing.
 */
public final class LitematicaBridge {

    private static final String MOD_ID = "litematica";
    private static Boolean cachedLoaded;

    private LitematicaBridge() {
    }

    public static boolean isLoaded() {
        if (cachedLoaded == null) {
            cachedLoaded = FabricLoader.getInstance().isModLoaded(MOD_ID);
        }
        return cachedLoaded;
    }

    public static boolean hasSchematicWorld() {
        if (!isLoaded()) {
            return false;
        }
        return LitematicaImpl.hasSchematicWorld();
    }

    public static Optional<BlockHitResult> rayTraceSchematic(
            ClientPlayerEntity player,
            World realWorld,
            double reach,
            double step
    ) {
        if (!isLoaded() || player == null || realWorld == null) {
            return Optional.empty();
        }
        return LitematicaImpl.rayTraceSchematic(player, realWorld, reach, step);
    }

    public static Optional<ItemStack> getRequiredItem(BlockPos pos) {
        if (!isLoaded() || pos == null) {
            return Optional.empty();
        }
        return LitematicaImpl.getRequiredItem(pos);
    }

    public static Optional<RotationLogic.Mode> getRotationFromSchematic(BlockPos pos) {
        if (!isLoaded() || pos == null) {
            return Optional.empty();
        }
        return LitematicaImpl.getRotationFromSchematic(pos);
    }

    public static int getRequiredAdjustClicks(BlockPos pos, World realWorld) {
        if (!isLoaded() || pos == null || realWorld == null) {
            return 0;
        }
        return LitematicaImpl.getRequiredAdjustClicks(pos, realWorld);
    }

    public static boolean matchesSchematicState(BlockPos pos, World realWorld) {
        if (!isLoaded() || pos == null || realWorld == null) {
            return true;
        }
        return LitematicaImpl.matchesSchematicState(pos, realWorld);
    }
}
