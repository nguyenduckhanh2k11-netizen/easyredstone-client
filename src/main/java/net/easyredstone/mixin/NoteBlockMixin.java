package net.easyredstone.mixin;

import net.easyredstone.EasyRedstoneClient;
import net.easyredstone.compat.McCompat;
import net.easyredstone.core.EasyRedstoneConfig;
import net.easyredstone.runtime.RedstoneAdjuster;
import net.minecraft.block.BlockState;
import net.minecraft.block.ComparatorBlock;
import net.minecraft.block.NoteBlock;
import net.minecraft.block.RepeaterBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * NOTE: NoteBlock, RepeaterBlock, and ComparatorBlock are shared client/server classes in singleplayer.
 * Yields default click handling to block placement only when holding a configured target item.
 */
@Mixin({NoteBlock.class, RepeaterBlock.class, ComparatorBlock.class})
public abstract class NoteBlockMixin {

    @Inject(method = "onUseWithItem", at = @At("HEAD"), cancellable = true)
    private void easyredstone$skipBlockInteractionForTargetItems(
            ItemStack stack,
            BlockState state,
            World world,
            BlockPos pos,
            PlayerEntity player,
            Hand hand,
            BlockHitResult hit,
            CallbackInfoReturnable<ActionResult> cir
    ) {
        if (!EasyRedstoneClient.isEnabled() || RedstoneAdjuster.isAdjustingTick()) {
            return;
        }
        if (stack == null || stack.isEmpty() || !McCompat.isNoteOrRedstoneClickBlock(state.getBlock())) {
            return;
        }
        EasyRedstoneConfig cfg = EasyRedstoneClient.getConfig();
        if (cfg.isTargetItemId(McCompat.getItemId(stack.getItem()), stack.getItem() instanceof BlockItem)) {
            cir.setReturnValue(ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION);
        }
    }
}
