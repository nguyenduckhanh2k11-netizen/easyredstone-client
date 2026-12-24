package net.easyredstone.mixin;

import net.easyredstone.EasyRedstoneClient;
import net.easyredstone.compat.McCompat;
import net.easyredstone.core.EasyRedstoneConfig;
import net.easyredstone.runtime.RedstoneAdjuster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * NOTE: PlayerEntity is a shared client/server class in singleplayer integrated servers.
 * Only forces secondary-use bypass when Easy Redstone is enabled and not inside RedstoneAdjuster.
 */
@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {

    @Inject(method = "shouldCancelInteraction", at = @At("HEAD"), cancellable = true)
    private void easyredstone$forceSecondaryUseForTargetItems(CallbackInfoReturnable<Boolean> cir) {
        if (!EasyRedstoneClient.isEnabled() || RedstoneAdjuster.isAdjustingTick()) {
            return;
        }
        PlayerEntity self = (PlayerEntity) (Object) this;
        EasyRedstoneConfig cfg = EasyRedstoneClient.getConfig();
        if (easyredstone$isTargetStack(self.getMainHandStack(), cfg)
                || easyredstone$isTargetStack(self.getOffHandStack(), cfg)) {
            cir.setReturnValue(true);
        }
    }

    private static boolean easyredstone$isTargetStack(ItemStack stack, EasyRedstoneConfig cfg) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return cfg.isTargetItemId(McCompat.getItemId(stack.getItem()), stack.getItem() instanceof BlockItem);
    }
}
