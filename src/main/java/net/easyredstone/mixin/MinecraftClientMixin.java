package net.easyredstone.mixin;

import net.easyredstone.EasyRedstoneClient;
import net.easyredstone.compat.LitematicaBridge;
import net.easyredstone.core.EasyRedstoneConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

/**
 * Ray-traces into the Litematica schematic world when right-clicking empty space.
 */
@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {

    @Shadow
    public HitResult crosshairTarget;

    @Shadow
    public ClientPlayerEntity player;

    @Shadow
    public ClientWorld world;

    @Inject(method = "doItemUse", at = @At("HEAD"))
    private void easyredstone$onDoItemUseHead(CallbackInfo ci) {
        if (!EasyRedstoneClient.isEnabled() || player == null || world == null) {
            return;
        }
        EasyRedstoneConfig cfg = EasyRedstoneClient.getConfig();
        if (!cfg.smartPlacementEnabled || !LitematicaBridge.isLoaded()) {
            return;
        }
        if (crosshairTarget != null && crosshairTarget.getType() != HitResult.Type.MISS) {
            return;
        }
        Optional<BlockHitResult> hit = LitematicaBridge.rayTraceSchematic(
                player, world, cfg.rayTraceReach, cfg.rayTraceStep);
        hit.ifPresent(result -> crosshairTarget = result);
    }
}
