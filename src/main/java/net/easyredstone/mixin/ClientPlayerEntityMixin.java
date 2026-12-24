package net.easyredstone.mixin;

import net.easyredstone.runtime.PlacementSpoofer;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Temporarily overrides player yaw/pitch strictly while sending movement packets for queued placement.
 */
@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {

    @Unique
    private boolean easyredstone$spoofing;

    @Unique
    private float easyredstone$savedYaw;

    @Unique
    private float easyredstone$savedPitch;

    @Inject(method = "sendMovementPackets", at = @At("HEAD"))
    private void easyredstone$beforeSendMovementPackets(CallbackInfo ci) {
        easyredstone$spoofing = false;
        if (!PlacementSpoofer.hasPendingSpoof()) {
            return;
        }
        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;
        easyredstone$savedYaw = self.getYaw();
        easyredstone$savedPitch = self.getPitch();
        self.setYaw(PlacementSpoofer.getSpoofYaw());
        self.setPitch(PlacementSpoofer.getSpoofPitch());
        easyredstone$spoofing = true;
    }

    @Inject(method = "sendMovementPackets", at = @At("RETURN"))
    private void easyredstone$afterSendMovementPackets(CallbackInfo ci) {
        if (!easyredstone$spoofing) {
            return;
        }
        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;
        self.setYaw(easyredstone$savedYaw);
        self.setPitch(easyredstone$savedPitch);
        easyredstone$spoofing = false;
        PlacementSpoofer.markSpoofSent();
    }
}
