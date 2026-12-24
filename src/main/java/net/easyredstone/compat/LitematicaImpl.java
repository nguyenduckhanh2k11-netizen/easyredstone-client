package net.easyredstone.compat;

import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import net.easyredstone.core.RotationLogic;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ComparatorBlock;
import net.minecraft.block.RepeaterBlock;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.state.property.Properties;
import net.minecraft.state.property.Property;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Optional;

/**
 * Isolated Litematica implementation class.
 * Only loaded by LitematicaBridge after FabricLoader confirms "litematica" is present.
 */
final class LitematicaImpl {

    private LitematicaImpl() {
    }

    static boolean hasSchematicWorld() {
        try {
            return SchematicWorldHandler.getSchematicWorld() != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static WorldSchematic getSchematicWorld() {
        try {
            return SchematicWorldHandler.getSchematicWorld();
        } catch (Throwable ignored) {
            return null;
        }
    }

    static Optional<BlockHitResult> rayTraceSchematic(
            ClientPlayerEntity player,
            World realWorld,
            double reach,
            double step
    ) {
        WorldSchematic schematic = getSchematicWorld();
        if (schematic == null) {
            return Optional.empty();
        }
        double safeStep = Math.max(0.05, step);
        Vec3d start = player.getEyePos();
        Vec3d look = player.getRotationVec(1.0f);
        BlockPos lastChecked = null;

        for (double dist = safeStep; dist <= reach; dist += safeStep) {
            Vec3d sample = start.add(look.multiply(dist));
            BlockPos pos = BlockPos.ofFloored(sample);
            if (pos.equals(lastChecked)) {
                continue;
            }
            lastChecked = pos;

            BlockState schematicState = schematic.getBlockState(pos);
            if (schematicState == null || schematicState.isAir()) {
                continue;
            }
            BlockState realState = realWorld.getBlockState(pos);
            if (McCompat.isReplaceable(realState)) {
                Vec3d center = Vec3d.ofCenter(pos);
                return Optional.of(new BlockHitResult(center, Direction.UP, pos, false));
            }
        }
        return Optional.empty();
    }

    static Optional<ItemStack> getRequiredItem(BlockPos pos) {
        WorldSchematic schematic = getSchematicWorld();
        if (schematic == null) {
            return Optional.empty();
        }
        BlockState state = schematic.getBlockState(pos);
        if (state == null || state.isAir()) {
            return Optional.empty();
        }
        if (state.getFluidState().isOf(Fluids.WATER)) {
            return Optional.of(new ItemStack(Items.WATER_BUCKET));
        }
        if (state.getFluidState().isOf(Fluids.LAVA)) {
            return Optional.of(new ItemStack(Items.LAVA_BUCKET));
        }
        Block block = state.getBlock();
        if (block == Blocks.WATER) {
            return Optional.of(new ItemStack(Items.WATER_BUCKET));
        }
        if (block == Blocks.LAVA) {
            return Optional.of(new ItemStack(Items.LAVA_BUCKET));
        }
        ItemStack stack = new ItemStack(block.asItem());
        return stack.isEmpty() ? Optional.empty() : Optional.of(stack);
    }

    static Optional<RotationLogic.Mode> getRotationFromSchematic(BlockPos pos) {
        WorldSchematic schematic = getSchematicWorld();
        if (schematic == null) {
            return Optional.empty();
        }
        BlockState state = schematic.getBlockState(pos);
        if (state == null || state.isAir()) {
            return Optional.empty();
        }

        // Explicitly skip hopper facing (derived from clicked face, not player rotation).
        if (state.contains(Properties.HOPPER_FACING) && RotationLogic.shouldIgnoreProperty("hopper_facing")) {
            return Optional.empty();
        }
        if (state.contains(Properties.FACING)) {
            return Optional.of(RotationLogic.parseDirection(state.get(Properties.FACING).asString()));
        }
        if (state.contains(Properties.HORIZONTAL_FACING)) {
            return Optional.of(RotationLogic.parseDirection(state.get(Properties.HORIZONTAL_FACING).asString()));
        }
        for (Property<?> property : state.getProperties()) {
            if ("orientation".equals(property.getName())) {
                Object value = state.get(property);
                if (value != null) {
                    RotationLogic.Mode parsed = RotationLogic.parseDirection(value.toString());
                    if (parsed != RotationLogic.Mode.AUTO) {
                        return Optional.of(parsed);
                    }
                }
            }
        }
        return Optional.empty();
    }

    static int getRequiredAdjustClicks(BlockPos pos, World realWorld) {
        WorldSchematic schematic = getSchematicWorld();
        if (schematic == null) {
            return 0;
        }
        BlockState target = schematic.getBlockState(pos);
        if (target == null || target.isAir()) {
            return 0;
        }

        if (target.getBlock() instanceof RepeaterBlock) {
            int wantedDelay = target.get(RepeaterBlock.DELAY);
            BlockState actual = realWorld.getBlockState(pos);
            int currentDelay = (actual.getBlock() instanceof RepeaterBlock) ? actual.get(RepeaterBlock.DELAY) : 1;
            return (wantedDelay - currentDelay + 4) % 4;
        }

        if (target.getBlock() instanceof ComparatorBlock) {
            ComparatorMode wantedMode = target.get(ComparatorBlock.MODE);
            BlockState actual = realWorld.getBlockState(pos);
            ComparatorMode currentMode = (actual.getBlock() instanceof ComparatorBlock)
                    ? actual.get(ComparatorBlock.MODE)
                    : ComparatorMode.COMPARE;
            return wantedMode == currentMode ? 0 : 1;
        }

        return 0;
    }

    static boolean matchesSchematicState(BlockPos pos, World realWorld) {
        WorldSchematic schematic = getSchematicWorld();
        if (schematic == null) {
            return true;
        }
        BlockState target = schematic.getBlockState(pos);
        BlockState actual = realWorld.getBlockState(pos);
        if (target == null || target.isAir()) {
            return true;
        }
        if (target.getBlock() instanceof RepeaterBlock && actual.getBlock() instanceof RepeaterBlock) {
            return target.get(RepeaterBlock.DELAY).equals(actual.get(RepeaterBlock.DELAY));
        }
        if (target.getBlock() instanceof ComparatorBlock && actual.getBlock() instanceof ComparatorBlock) {
            return target.get(ComparatorBlock.MODE).equals(actual.get(ComparatorBlock.MODE));
        }
        return target.getBlock() == actual.getBlock();
    }
}
