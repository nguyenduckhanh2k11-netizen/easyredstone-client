package net.easyredstone.compat;

import net.easyredstone.mixin.ClientPlayerEntityAccessor;
import net.easyredstone.mixin.PlayerInventoryAccessor;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.AnvilBlock;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.BeaconBlock;
import net.minecraft.block.BellBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BrewingStandBlock;
import net.minecraft.block.ButtonBlock;
import net.minecraft.block.CartographyTableBlock;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.ChiseledBookshelfBlock;
import net.minecraft.block.ComparatorBlock;
import net.minecraft.block.CrafterBlock;
import net.minecraft.block.CraftingTableBlock;
import net.minecraft.block.DecoratedPotBlock;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.EnchantingTableBlock;
import net.minecraft.block.EnderChestBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.GrindstoneBlock;
import net.minecraft.block.HopperBlock;
import net.minecraft.block.JukeboxBlock;
import net.minecraft.block.LecternBlock;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.LoomBlock;
import net.minecraft.block.NoteBlock;
import net.minecraft.block.ObserverBlock;
import net.minecraft.block.RepeaterBlock;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.block.SmithingTableBlock;
import net.minecraft.block.StonecutterBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.KeybindsScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInputC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.PlayerInput;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Centralizes all Minecraft 1.21.11 version-sensitive APIs, packets, keybind conversion,
 * and the single shared isInteractiveBlock() helper used across the entire mod.
 */
public final class McCompat {

    private static final Set<String> CRITICAL_VANILLA_KEYS = Set.of(
            "key.forward",
            "key.back",
            "key.left",
            "key.right",
            "key.jump",
            "key.sneak",
            "key.sprint",
            "key.attack",
            "key.use",
            "key.inventory",
            "key.drop"
    );

    private static final Map<String, Integer> SPECIAL_KEY_CODES = Map.ofEntries(
            Map.entry("SPACE", GLFW.GLFW_KEY_SPACE),
            Map.entry("TAB", GLFW.GLFW_KEY_TAB),
            Map.entry("ENTER", GLFW.GLFW_KEY_ENTER),
            Map.entry("BACKSPACE", GLFW.GLFW_KEY_BACKSPACE),
            Map.entry("DELETE", GLFW.GLFW_KEY_DELETE),
            Map.entry("INSERT", GLFW.GLFW_KEY_INSERT),
            Map.entry("HOME", GLFW.GLFW_KEY_HOME),
            Map.entry("END", GLFW.GLFW_KEY_END),
            Map.entry("PAGE_UP", GLFW.GLFW_KEY_PAGE_UP),
            Map.entry("PAGE_DOWN", GLFW.GLFW_KEY_PAGE_DOWN),
            Map.entry("LEFT_SHIFT", GLFW.GLFW_KEY_LEFT_SHIFT),
            Map.entry("RIGHT_SHIFT", GLFW.GLFW_KEY_RIGHT_SHIFT),
            Map.entry("LEFT_CONTROL", GLFW.GLFW_KEY_LEFT_CONTROL),
            Map.entry("RIGHT_CONTROL", GLFW.GLFW_KEY_RIGHT_CONTROL),
            Map.entry("LEFT_ALT", GLFW.GLFW_KEY_LEFT_ALT),
            Map.entry("RIGHT_ALT", GLFW.GLFW_KEY_RIGHT_ALT),
            Map.entry("CAPS_LOCK", GLFW.GLFW_KEY_CAPS_LOCK),
            Map.entry("GRAVE", GLFW.GLFW_KEY_GRAVE_ACCENT),
            Map.entry("MINUS", GLFW.GLFW_KEY_MINUS),
            Map.entry("EQUAL", GLFW.GLFW_KEY_EQUAL),
            Map.entry("LEFT_BRACKET", GLFW.GLFW_KEY_LEFT_BRACKET),
            Map.entry("RIGHT_BRACKET", GLFW.GLFW_KEY_RIGHT_BRACKET),
            Map.entry("BACKSLASH", GLFW.GLFW_KEY_BACKSLASH),
            Map.entry("SEMICOLON", GLFW.GLFW_KEY_SEMICOLON),
            Map.entry("APOSTROPHE", GLFW.GLFW_KEY_APOSTROPHE),
            Map.entry("COMMA", GLFW.GLFW_KEY_COMMA),
            Map.entry("PERIOD", GLFW.GLFW_KEY_PERIOD),
            Map.entry("SLASH", GLFW.GLFW_KEY_SLASH),
            Map.entry("UP", GLFW.GLFW_KEY_UP),
            Map.entry("DOWN", GLFW.GLFW_KEY_DOWN),
            Map.entry("LEFT", GLFW.GLFW_KEY_LEFT),
            Map.entry("RIGHT", GLFW.GLFW_KEY_RIGHT)
    );

    public record KeyConflict(String translationKey, String displayName, boolean critical) {
    }

    private McCompat() {
    }

    /**
     * Single source of truth for interactive blocks across the whole mod.
     * Replaces duplicated lists from older code.
     */
    public static boolean isInteractiveBlock(Block block) {
        if (block == null) {
            return false;
        }
        return block instanceof ChestBlock
                || block instanceof EnderChestBlock
                || block instanceof BarrelBlock
                || block instanceof ShulkerBoxBlock
                || block instanceof HopperBlock
                || block instanceof DispenserBlock
                || block instanceof CraftingTableBlock
                || block instanceof AbstractFurnaceBlock
                || block instanceof AnvilBlock
                || block instanceof EnchantingTableBlock
                || block instanceof BrewingStandBlock
                || block instanceof LoomBlock
                || block instanceof CartographyTableBlock
                || block instanceof GrindstoneBlock
                || block instanceof SmithingTableBlock
                || block instanceof StonecutterBlock
                || block instanceof LecternBlock
                || block instanceof BeaconBlock
                || block instanceof RepeaterBlock
                || block instanceof ComparatorBlock
                || block instanceof NoteBlock
                || block instanceof DoorBlock
                || block instanceof TrapdoorBlock
                || block instanceof FenceGateBlock
                || block instanceof LeverBlock
                || block instanceof ButtonBlock
                || block instanceof JukeboxBlock
                || block instanceof DecoratedPotBlock
                || block instanceof ChiseledBookshelfBlock
                || block instanceof CrafterBlock
                || block instanceof BellBlock;
    }

    /**
     * Blocks whose onUseWithItem must yield to block placement when holding a target item.
     */
    public static boolean isNoteOrRedstoneClickBlock(Block block) {
        return block instanceof NoteBlock
                || block instanceof RepeaterBlock
                || block instanceof ComparatorBlock;
    }

    public static boolean isObserverBlock(Block block) {
        return block instanceof ObserverBlock;
    }

    public static boolean isReplaceable(BlockState state) {
        return state != null && state.isReplaceable();
    }

    public static void sendSneakInput(ClientPlayerEntity player, boolean sneaking) {
        if (player == null || player.networkHandler == null) {
            return;
        }
        PlayerInput current = ((ClientPlayerEntityAccessor) player).easyredstone$getLastPlayerInput();
        PlayerInput modified = new PlayerInput(
                current.forward(),
                current.backward(),
                current.left(),
                current.right(),
                current.jump(),
                sneaking,
                current.sprint()
        );
        player.networkHandler.sendPacket(new PlayerInputC2SPacket(modified));
    }

    public static void restorePlayerInput(ClientPlayerEntity player) {
        if (player == null || player.networkHandler == null) {
            return;
        }
        PlayerInput current = ((ClientPlayerEntityAccessor) player).easyredstone$getLastPlayerInput();
        player.networkHandler.sendPacket(new PlayerInputC2SPacket(current));
    }

    public static void setSelectedHotbarSlot(ClientPlayerEntity player, int slot) {
        if (player == null || slot < 0 || slot > 8) {
            return;
        }
        ((PlayerInventoryAccessor) player.getInventory()).easyredstone$setSelectedSlot(slot);
        if (player.networkHandler != null) {
            player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(slot));
        }
    }

    public static int getSelectedHotbarSlot(ClientPlayerEntity player) {
        if (player == null) {
            return 0;
        }
        return ((PlayerInventoryAccessor) player.getInventory()).easyredstone$getSelectedSlot();
    }

    /**
     * MC 1.21.11 KeyBinding.Category factory wrapper.
     */
    public static KeyBinding.Category createKeyCategory(Identifier id) {
        return KeyBinding.Category.create(id);
    }

    public static InputUtil.Key keyNameToInputKey(String rawKeyName) {
        if (rawKeyName == null || rawKeyName.isBlank()) {
            return InputUtil.UNKNOWN_KEY;
        }
        String name = rawKeyName.trim().toUpperCase(Locale.ROOT);
        if (name.equals("NONE") || name.equals("UNBOUND") || name.equals("UNKNOWN")) {
            return InputUtil.UNKNOWN_KEY;
        }
        if (name.startsWith("MOUSE_")) {
            try {
                int mouseNumber = Integer.parseInt(name.substring("MOUSE_".length()));
                int glfwButton = mouseNumber - 1;
                if (glfwButton >= GLFW.GLFW_MOUSE_BUTTON_1 && glfwButton <= GLFW.GLFW_MOUSE_BUTTON_8) {
                    return InputUtil.Type.MOUSE.createFromCode(glfwButton);
                }
            } catch (NumberFormatException ignored) {
                return InputUtil.UNKNOWN_KEY;
            }
        }
        if (name.length() == 1) {
            char ch = name.charAt(0);
            if (ch >= 'A' && ch <= 'Z') {
                return InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_A + (ch - 'A'));
            }
            if (ch >= '0' && ch <= '9') {
                return InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_0 + (ch - '0'));
            }
        }
        if (name.startsWith("F") && name.length() <= 3) {
            try {
                int fn = Integer.parseInt(name.substring(1));
                if (fn >= 1 && fn <= 12) {
                    return InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_F1 + (fn - 1));
                }
            } catch (NumberFormatException ignored) {
                return InputUtil.UNKNOWN_KEY;
            }
        }
        Integer special = SPECIAL_KEY_CODES.get(name);
        if (special != null) {
            return InputUtil.Type.KEYSYM.createFromCode(special);
        }
        return InputUtil.UNKNOWN_KEY;
    }

    public static String inputKeyToKeyName(InputUtil.Key key) {
        if (key == null || key.equals(InputUtil.UNKNOWN_KEY)) {
            return "NONE";
        }
        if (key.getCategory() == InputUtil.Type.MOUSE) {
            int buttonNumber = key.getCode() + 1;
            if (buttonNumber >= 1 && buttonNumber <= 8) {
                return "MOUSE_" + buttonNumber;
            }
            return "NONE";
        }
        int code = key.getCode();
        if (code >= GLFW.GLFW_KEY_A && code <= GLFW.GLFW_KEY_Z) {
            return String.valueOf((char) ('A' + (code - GLFW.GLFW_KEY_A)));
        }
        if (code >= GLFW.GLFW_KEY_0 && code <= GLFW.GLFW_KEY_9) {
            return String.valueOf((char) ('0' + (code - GLFW.GLFW_KEY_0)));
        }
        if (code >= GLFW.GLFW_KEY_F1 && code <= GLFW.GLFW_KEY_F12) {
            return "F" + (code - GLFW.GLFW_KEY_F1 + 1);
        }
        for (Map.Entry<String, Integer> entry : SPECIAL_KEY_CODES.entrySet()) {
            if (entry.getValue() == code) {
                return entry.getKey();
            }
        }
        return "NONE";
    }

    public static String formatKeyLabel(String keyName) {
        if (keyName == null || keyName.isBlank() || keyName.equalsIgnoreCase("NONE")) {
            return "NONE";
        }
        return keyName.trim().toUpperCase(Locale.ROOT);
    }

    public static void applyKeybindToMc(KeyBinding binding, String keyName, GameOptions options, boolean writeOptions) {
        if (binding == null) {
            return;
        }
        InputUtil.Key key = keyNameToInputKey(keyName);
        binding.setBoundKey(key);
        KeyBinding.updateKeysByCode();
        if (writeOptions && options != null) {
            options.write();
        }
    }

    public static String getCurrentKeyName(KeyBinding binding) {
        if (binding == null) {
            return "NONE";
        }
        return inputKeyToKeyName(InputUtil.fromTranslationKey(binding.getBoundKeyTranslationKey()));
    }

    public static List<KeyConflict> findKeyConflicts(KeyBinding self, String candidateKeyName, GameOptions options) {
        if (options == null || options.allKeys == null) {
            return Collections.emptyList();
        }
        InputUtil.Key candidate = keyNameToInputKey(candidateKeyName);
        if (candidate.equals(InputUtil.UNKNOWN_KEY)) {
            return Collections.emptyList();
        }
        String candidateTranslation = candidate.getTranslationKey();
        List<KeyConflict> conflicts = new ArrayList<>();
        for (KeyBinding other : options.allKeys) {
            if (other == self) {
                continue;
            }
            if (candidateTranslation.equals(other.getBoundKeyTranslationKey())) {
                String id = other.getId();
                boolean critical = CRITICAL_VANILLA_KEYS.contains(id);
                String label = Text.translatable(id).getString();
                conflicts.add(new KeyConflict(id, label, critical));
            }
        }
        return conflicts;
    }

    public static void openMcControlsScreen(MinecraftClient client, Screen parent) {
        if (client == null) {
            return;
        }
        client.setScreen(new KeybindsScreen(parent, client.options));
    }

    public static void sendActionBar(MinecraftClient client, Text message) {
        if (client == null || client.player == null || message == null) {
            return;
        }
        client.player.sendMessage(message, true);
    }

    public static String getItemId(Item item) {
        if (item == null || item == Items.AIR) {
            return "";
        }
        return Registries.ITEM.getId(item).toString();
    }

    public static Item findItemById(String id) {
        if (id == null || id.isBlank()) {
            return Items.AIR;
        }
        Identifier identifier = Identifier.tryParse(id);
        if (identifier == null) {
            return Items.AIR;
        }
        return Registries.ITEM.get(identifier);
    }
}
