package net.easyredstone.runtime;

import net.easyredstone.compat.McCompat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

/**
 * Swaps required placement items from hotbar (0..8) or main inventory (9..35).
 */
public final class SmartPlacer {

    private SmartPlacer() {
    }

    public static boolean autoSwapToItem(MinecraftClient client, Item targetItem) {
        if (client == null || client.player == null || client.interactionManager == null
                || targetItem == null || targetItem == Items.AIR) {
            return false;
        }
        ClientPlayerEntity player = client.player;
        if (player.getMainHandStack().isOf(targetItem)) {
            return false;
        }

        // First search hotbar slots 0..8
        for (int slot = 0; slot < 9; slot++) {
            if (player.getInventory().getStack(slot).isOf(targetItem)) {
                McCompat.setSelectedHotbarSlot(player, slot);
                return true;
            }
        }

        // Then search main inventory slots 9..35 and swap into currently selected hotbar slot
        int selectedHotbar = McCompat.getSelectedHotbarSlot(player);
        for (int invSlot = 9; invSlot < 36; invSlot++) {
            if (player.getInventory().getStack(invSlot).isOf(targetItem)) {
                client.interactionManager.clickSlot(
                        player.playerScreenHandler.syncId,
                        invSlot,
                        selectedHotbar,
                        SlotActionType.SWAP,
                        player
                );
                return true;
            }
        }
        return false;
    }
}
