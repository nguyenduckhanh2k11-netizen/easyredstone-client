package net.easyredstone.runtime;

import net.easyredstone.EasyRedstoneClient;
import net.easyredstone.compat.McCompat;
import net.easyredstone.core.BucketRefillLogic;
import net.easyredstone.core.EasyRedstoneConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

import java.util.Optional;

/**
 * Automatically swaps a matching full bucket into the main hand after emptying one.
 */
public final class AutoRefillHandler {

    private static final BucketRefillLogic LOGIC = new BucketRefillLogic();

    private AutoRefillHandler() {
    }

    public static void reset() {
        LOGIC.reset();
    }

    public static void onClientTick(MinecraftClient client) {
        if (client == null || client.player == null || !EasyRedstoneClient.isEnabled()) {
            LOGIC.reset();
            return;
        }
        EasyRedstoneConfig cfg = EasyRedstoneClient.getConfig();
        if (!cfg.smartPlacementEnabled || !cfg.autoRefillBuckets) {
            LOGIC.reset();
            return;
        }
        String currentId = McCompat.getItemId(client.player.getMainHandStack().getItem());
        Optional<String> refillId = LOGIC.tick(
                currentId,
                cfg.getBucketItemSet(),
                cfg.bucketRefillCooldownTicks
        );
        refillId.ifPresent(id -> {
            Item bucketItem = McCompat.findItemById(id);
            if (bucketItem != Items.AIR) {
                SmartPlacer.autoSwapToItem(client, bucketItem);
            }
        });
    }
}
