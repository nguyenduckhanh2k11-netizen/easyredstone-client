package net.easyredstone.mixin;

import net.easyredstone.EasyRedstoneClient;
import net.easyredstone.compat.LitematicaBridge;
import net.easyredstone.compat.McCompat;
import net.easyredstone.core.EasyRedstoneConfig;
import net.easyredstone.core.RotationLogic;
import net.easyredstone.runtime.PlacementSpoofer;
import net.easyredstone.runtime.RedstoneAdjuster;
import net.easyredstone.runtime.SmartPlacer;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Client-side interaction hook for smart placement, rotation spoofing, and fake-sneak bypass.
 */
@Mixin(ClientPlayerInteractionManager.class)
public abstract class ClientPlayerInteractionManagerMixin {

    @Shadow
    @Final
    private MinecraftClient client;

    @Unique
    private boolean easyredstone$fakeSneaking;

    @Unique
    private boolean easyredstone$wasSprinting;

    @Inject(method = "interactBlock", at = @At("HEAD"), cancellable = true)
    private void easyredstone$onInteractBlockHead(
            ClientPlayerEntity player,
            Hand hand,
            BlockHitResult hitResult,
            CallbackInfoReturnable<ActionResult> cir
    ) {
        easyredstone$fakeSneaking = false;
        easyredstone$wasSprinting = false;

        if (!EasyRedstoneClient.isEnabled()
                || player == null
                || hitResult == null
                || client.world == null
                || RedstoneAdjuster.isAdjustingTick()
                || PlacementSpoofer.isPlacingNow()) {
            return;
        }

        EasyRedstoneConfig cfg = EasyRedstoneClient.getConfig();
        BlockPos clickedPos = hitResult.getBlockPos();
        BlockState clickedState = client.world.getBlockState(clickedPos);
        BlockPos placePos = McCompat.isReplaceable(clickedState)
                ? clickedPos
                : clickedPos.offset(hitResult.getSide());

        if (cfg.smartPlacementEnabled && LitematicaBridge.isLoaded()) {
            Optional<ItemStack> required = LitematicaBridge.getRequiredItem(placePos);
            if (required.isPresent()) {
                SmartPlacer.autoSwapToItem(client, required.get().getItem());
            }
        }

        ItemStack stack = player.getStackInHand(hand);
        boolean isBlockItem = stack.getItem() instanceof BlockItem;
        String itemId = McCompat.getItemId(stack.getItem());
        boolean isTargetItem = cfg.isTargetItemId(itemId, isBlockItem);

        if (cfg.rotationSpooferEnabled && isBlockItem && !stack.isEmpty()) {
            RotationLogic.Mode schematicDir = LitematicaBridge.isLoaded()
                    ? LitematicaBridge.getRotationFromSchematic(placePos).orElse(RotationLogic.Mode.AUTO)
                    : RotationLogic.Mode.AUTO;
            Block placingBlock = ((BlockItem) stack.getItem()).getBlock();
            boolean isObserver = McCompat.isObserverBlock(placingBlock);
            RotationLogic.Mode effectiveDir = RotationLogic.resolveEffectiveDirection(
                    cfg.getRotationMode(), schematicDir, isObserver);

            if (effectiveDir != RotationLogic.Mode.AUTO) {
                RotationLogic.SpoofAngles angles = RotationLogic.computeSpoofAngles(
                        effectiveDir, player.getYaw(), player.getPitch());
                boolean needSneak = isTargetItem
                        && !player.isSneaking()
                        && McCompat.isInteractiveBlock(clickedState.getBlock());
                PlacementSpoofer.queue(
                        hand,
                        hitResult,
                        placePos,
                        angles.yaw(),
                        angles.pitch(),
                        needSneak,
                        player.isSprinting()
                );
                cir.setReturnValue(ActionResult.SUCCESS);
                return;
            }
        }

        if (isTargetItem
                && !player.isSneaking()
                && !player.isSpectator()
                && McCompat.isInteractiveBlock(clickedState.getBlock())) {
            easyredstone$fakeSneaking = true;
            easyredstone$wasSprinting = player.isSprinting();
            McCompat.sendSneakInput(player, true);
        }
    }

    @Inject(method = "interactBlock", at = @At("RETURN"))
    private void easyredstone$onInteractBlockReturn(
            ClientPlayerEntity player,
            Hand hand,
            BlockHitResult hitResult,
            CallbackInfoReturnable<ActionResult> cir
    ) {
        if (!easyredstone$fakeSneaking) {
            return;
        }
        easyredstone$fakeSneaking = false;
        boolean restoreSprint = easyredstone$wasSprinting;
        easyredstone$wasSprinting = false;

        if (player != null) {
            McCompat.restorePlayerInput(player);
            if (restoreSprint) {
                EasyRedstoneClient.requestSprintRestore(EasyRedstoneClient.getConfig().sprintRestoreTicks);
            }
        }
    }
}
