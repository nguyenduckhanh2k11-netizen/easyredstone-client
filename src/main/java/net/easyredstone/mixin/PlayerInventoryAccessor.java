package net.easyredstone.mixin;

import net.minecraft.entity.player.PlayerInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Direct hotbar slot accessor used by SmartPlacer and AutoRefillHandler.
 */
@Mixin(PlayerInventory.class)
public interface PlayerInventoryAccessor {

    @Accessor("selectedSlot")
    int easyredstone$getSelectedSlot();

    @Accessor("selectedSlot")
    void easyredstone$setSelectedSlot(int slot);
}
