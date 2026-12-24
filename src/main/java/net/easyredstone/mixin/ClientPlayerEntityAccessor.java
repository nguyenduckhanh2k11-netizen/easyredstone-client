package net.easyredstone.mixin;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.PlayerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Reads the player's last sent movement input so fake sneak packets preserve movement keys.
 */
@Mixin(ClientPlayerEntity.class)
public interface ClientPlayerEntityAccessor {

    @Accessor("lastPlayerInput")
    PlayerInput easyredstone$getLastPlayerInput();
}
