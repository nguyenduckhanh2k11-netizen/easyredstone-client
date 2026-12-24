package net.easyredstone;

import net.easyredstone.compat.LitematicaBridge;
import net.easyredstone.compat.McCompat;
import net.easyredstone.core.EasyRedstoneConfig;
import net.easyredstone.core.RotationLogic;
import net.easyredstone.core.SafetyProfile;
import net.easyredstone.gui.ClientControlScreen;
import net.easyredstone.gui.HudOverlay;
import net.easyredstone.runtime.AutoRefillHandler;
import net.easyredstone.runtime.PlacementSpoofer;
import net.easyredstone.runtime.RedstoneAdjuster;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/**
 * Clean client entrypoint for Easy Redstone.
 * Wires config loading, 3-layer keybind sync, END_CLIENT_TICK handlers, and thin HUD rendering.
 */
public final class EasyRedstoneClient implements ClientModInitializer {

    public static final String MOD_ID = "easyredstone";
    public static final String MOD_NAME = "Easy Redstone";
    public static final String MOD_VERSION = "2.0.0";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static Path configDir;
    private static EasyRedstoneConfig config;
    private static volatile boolean enabled = true;
    private static int sprintRestoreTicksRemaining;
    private static boolean initialKeySyncDone;

    private static KeyBinding.Category keyCategory;
    private static KeyBinding guiKey;
    private static KeyBinding toggleKey;
    private static KeyBinding cycleRotationKey;
    private static KeyBinding cycleProfileKey;

    @Override
    public void onInitializeClient() {
        configDir = FabricLoader.getInstance().getConfigDir();
        config = EasyRedstoneConfig.load(configDir);
        enabled = config.enabledByDefault && config.easyRedstoneEnabled;
        config.easyRedstoneEnabled = enabled;

        keyCategory = McCompat.createKeyCategory(Identifier.of(MOD_ID, "main"));

        guiKey = registerConfiguredKey("key.easyredstone.gui", config.keybinds.guiKey);
        toggleKey = registerConfiguredKey("key.easyredstone.toggle", config.keybinds.toggleKey);
        cycleRotationKey = registerConfiguredKey("key.easyredstone.cycle_rotation", config.keybinds.cycleRotationKey);
        cycleProfileKey = registerConfiguredKey("key.easyredstone.cycle_profile", config.keybinds.cycleProfileKey);

        ClientTickEvents.END_CLIENT_TICK.register(EasyRedstoneClient::onEndClientTick);
        HudRenderCallback.EVENT.register(HudOverlay::render);

        LOGGER.info(
                "Easy Redstone {} ready ({} items, Litematica: {}, GUI: {}, Toggle: {}).",
                MOD_VERSION,
                config.enabledItems.size(),
                LitematicaBridge.isLoaded() ? "OK" : "OFF",
                config.keybinds.guiKey,
                config.keybinds.toggleKey
        );
    }

    private static KeyBinding registerConfiguredKey(String translationKey, String keyName) {
        InputUtil.Key parsed = McCompat.keyNameToInputKey(keyName);
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(
                translationKey,
                parsed.getCategory(),
                parsed.getCode(),
                keyCategory
        ));
    }

    private static void onEndClientTick(MinecraftClient client) {
        if (client == null) {
            return;
        }
        if (!initialKeySyncDone && client.options != null) {
            initialKeySyncDone = true;
            syncKeybindsFromJsonIfEdited(client);
        }

        while (guiKey.wasPressed()) {
            if (client.currentScreen == null) {
                client.setScreen(new ClientControlScreen(null));
            }
        }
        while (toggleKey.wasPressed()) {
            toggleEnabled(client);
        }
        while (cycleRotationKey.wasPressed()) {
            cycleRotation(client);
        }
        while (cycleProfileKey.wasPressed()) {
            cycleProfile(client);
        }

        if (client.player != null && sprintRestoreTicksRemaining > 0) {
            sprintRestoreTicksRemaining--;
            if (!client.player.isSneaking() && client.options.sprintKey.isPressed()) {
                client.player.setSprinting(true);
            }
        }

        PlacementSpoofer.endTick(client);
        RedstoneAdjuster.onClientTick(client);
        AutoRefillHandler.onClientTick(client);
    }

    /**
     * Layer 3 two-way sync:
     * Only pushes JSON keybinds into Minecraft KeyBinding/options.txt when the user edited
     * easyredstone.json relative to lastSyncedKeybinds. Otherwise respects MC Controls changes.
     */
    private static void syncKeybindsFromJsonIfEdited(MinecraftClient client) {
        EasyRedstoneConfig.KeybindsSnapshot currentJson = config.keybinds.asSnapshot();
        EasyRedstoneConfig.KeybindsSnapshot lastSynced = config.keybinds.lastSyncedKeybinds;
        if (!currentJson.equals(lastSynced)) {
            pushKeybindsToMinecraft(client, currentJson);
            config.keybinds.markSynced();
            config.save(configDir);
        }
    }

    public static void pushKeybindsToMinecraft(MinecraftClient client, EasyRedstoneConfig.KeybindsSnapshot snap) {
        if (client == null || client.options == null || snap == null) {
            return;
        }
        McCompat.applyKeybindToMc(guiKey, snap.guiKey, client.options, false);
        McCompat.applyKeybindToMc(toggleKey, snap.toggleKey, client.options, false);
        McCompat.applyKeybindToMc(cycleRotationKey, snap.cycleRotationKey, client.options, false);
        McCompat.applyKeybindToMc(cycleProfileKey, snap.cycleProfileKey, client.options, true);
    }

    public static EasyRedstoneConfig.KeybindsSnapshot readEffectiveKeybindsFromMc() {
        return new EasyRedstoneConfig.KeybindsSnapshot(
                McCompat.getCurrentKeyName(guiKey),
                McCompat.getCurrentKeyName(toggleKey),
                McCompat.getCurrentKeyName(cycleRotationKey),
                McCompat.getCurrentKeyName(cycleProfileKey)
        );
    }

    public static void applyAndSaveConfig(MinecraftClient client, EasyRedstoneConfig draft, boolean syncKeybinds) {
        if (draft == null) {
            return;
        }
        config.applyFrom(draft);
        enabled = config.easyRedstoneEnabled;
        if (!enabled) {
            PlacementSpoofer.reset();
            RedstoneAdjuster.reset();
            AutoRefillHandler.reset();
        }
        if (syncKeybinds && client != null) {
            pushKeybindsToMinecraft(client, config.keybinds.asSnapshot());
            config.keybinds.markSynced();
        }
        config.save(configDir);
    }

    public static void toggleEnabled(MinecraftClient client) {
        enabled = !enabled;
        config.easyRedstoneEnabled = enabled;
        if (!enabled) {
            PlacementSpoofer.reset();
            RedstoneAdjuster.reset();
            AutoRefillHandler.reset();
        }
        config.save(configDir);
        if (config.showActionBarMessage) {
            Text state = Text.translatable(enabled ? "message.easyredstone.on" : "message.easyredstone.off");
            McCompat.sendActionBar(client, Text.translatable("message.easyredstone.status", state));
        }
    }

    public static void cycleRotation(MinecraftClient client) {
        RotationLogic.Mode next = config.getRotationMode().next();
        config.setRotationMode(next);
        config.save(configDir);
        if (config.showActionBarMessage) {
            McCompat.sendActionBar(client, Text.translatable(
                    "message.easyredstone.rotation_changed",
                    Text.translatable(next.translationKey())
            ));
        }
    }

    public static void cycleProfile(MinecraftClient client) {
        SafetyProfile next = config.getProfile().next();
        next.applyTo(config);
        enabled = config.easyRedstoneEnabled;
        config.save(configDir);
        if (config.showActionBarMessage) {
            McCompat.sendActionBar(client, Text.translatable(
                    "message.easyredstone.profile_changed",
                    Text.translatable(next.nameKey)
            ));
        }
    }

    public static void requestSprintRestore(int ticks) {
        sprintRestoreTicksRemaining = Math.max(sprintRestoreTicksRemaining, Math.max(0, ticks));
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static EasyRedstoneConfig getConfig() {
        if (config == null) {
            config = EasyRedstoneConfig.createDefaults();
        }
        return config;
    }

    public static Path getConfigDir() {
        if (configDir == null) {
            configDir = FabricLoader.getInstance().getConfigDir();
        }
        return configDir;
    }

    public static KeyBinding getGuiKey() {
        return guiKey;
    }

    public static KeyBinding getToggleKey() {
        return toggleKey;
    }

    public static KeyBinding getCycleRotationKey() {
        return cycleRotationKey;
    }

    public static KeyBinding getCycleProfileKey() {
        return cycleProfileKey;
    }
}
