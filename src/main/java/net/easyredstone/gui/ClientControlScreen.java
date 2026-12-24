package net.easyredstone.gui;

import net.easyredstone.EasyRedstoneClient;
import net.easyredstone.compat.LitematicaBridge;
import net.easyredstone.compat.McCompat;
import net.easyredstone.core.EasyRedstoneConfig;
import net.easyredstone.core.GuiTheme;
import net.easyredstone.core.RotationLogic;
import net.easyredstone.core.SafetyProfile;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Flat, zero-blur 5-tab ClickGUI with 3-layer keybind manager, responsive Blocks sidebar,
 * 3 safety profiles with traversal-safe JSON export/import, and inline ESC unsaved prompt.
 */
public final class ClientControlScreen extends Screen {

    private static final int HEADER_H = 32;
    private static final int FOOTER_H = 30;
    private static final int SIDEBAR_TABS_W = 130;
    private static final int BLOCKS_SIDEBAR_MIN_W = 540;
    private static final int BLOCKS_RIGHT_W = 152;
    private static final int BLOCK_ROW_H = 22;

    private enum Tab {
        PLACEMENT("easyredstone.tab.placement"),
        ROTATION("easyredstone.tab.rotation"),
        BLOCKS("easyredstone.tab.blocks"),
        PROFILES("easyredstone.tab.profiles"),
        HUD_SYSTEM("easyredstone.tab.hud_system");

        final String labelKey;

        Tab(String labelKey) {
            this.labelKey = labelKey;
        }
    }

    private enum KeySlot {
        GUI("key.easyredstone.gui"),
        TOGGLE("key.easyredstone.toggle"),
        CYCLE_ROTATION("key.easyredstone.cycle_rotation"),
        CYCLE_PROFILE("key.easyredstone.cycle_profile");

        final String labelKey;

        KeySlot(String labelKey) {
            this.labelKey = labelKey;
        }
    }

    private record BlockEntry(String id, String displayName) {
    }

    private final Screen parent;
    private final EasyRedstoneConfig baseline;
    private final EasyRedstoneConfig draft;
    private final List<BlockEntry> allBlocks = new ArrayList<>();
    private final List<BlockEntry> filteredBlocks = new ArrayList<>();

    private Tab activeTab = Tab.PLACEMENT;
    private KeySlot capturingSlot;
    private boolean showUnsavedPrompt;
    private boolean searchFocused;
    private boolean profileInputFocused;
    private String searchQuery = "";
    private String profileNameInput = "custom_redstone";
    private String statusBanner = "";
    private boolean statusIsError;

    private int blockScrollOffset;
    private int enabledScrollOffset;

    public ClientControlScreen(Screen parent) {
        super(Text.translatable("title.easyredstone.config"));
        this.parent = parent;
        this.baseline = EasyRedstoneClient.getConfig().copy();
        this.draft = this.baseline.copy();

        // Reflect current MC Controls bindings into draft snapshot if user changed them natively.
        if (EasyRedstoneClient.getGuiKey() != null) {
            EasyRedstoneConfig.KeybindsSnapshot mcKeys = EasyRedstoneClient.readEffectiveKeybindsFromMc();
            this.baseline.keybinds.applyFromSnapshot(mcKeys);
            this.draft.keybinds.applyFromSnapshot(mcKeys);
        }
    }

    @Override
    protected void init() {
        super.init();
        if (allBlocks.isEmpty()) {
            loadBlockItems();
        }
        rebuildFilteredBlocks();
    }

    private void loadBlockItems() {
        allBlocks.clear();
        for (Item item : Registries.ITEM) {
            if (item instanceof BlockItem) {
                String id = McCompat.getItemId(item);
                if (!id.isEmpty()) {
                    allBlocks.add(new BlockEntry(id, item.getName().getString()));
                }
            }
        }
        allBlocks.sort(Comparator.comparing(e -> e.displayName.toLowerCase(Locale.ROOT)));
    }

    private void rebuildFilteredBlocks() {
        filteredBlocks.clear();
        String q = searchQuery.trim().toLowerCase(Locale.ROOT);
        for (BlockEntry entry : allBlocks) {
            if (q.isEmpty()
                    || entry.displayName.toLowerCase(Locale.ROOT).contains(q)
                    || entry.id.toLowerCase(Locale.ROOT).contains(q)) {
                filteredBlocks.add(entry);
            }
        }
        blockScrollOffset = Math.max(0, Math.min(blockScrollOffset, Math.max(0, filteredBlocks.size() - 1)));
    }

    private boolean isDirty() {
        return !draft.hasSameSettingsAs(baseline);
    }

    private GuiTheme theme() {
        return draft.getTheme();
    }

    private int tabsWidth() {
        return width < 460 ? 104 : SIDEBAR_TABS_W;
    }

    private int contentX() {
        return tabsWidth() + 1;
    }

    private int contentY() {
        return HEADER_H + 1;
    }

    private int contentW() {
        return Math.max(120, width - contentX());
    }

    private int contentH() {
        return Math.max(80, height - HEADER_H - FOOTER_H - 2);
    }

    private boolean showBlocksRightSidebar() {
        return activeTab == Tab.BLOCKS && width >= BLOCKS_SIDEBAR_MIN_W;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // Pure flat translucent overlay — zero blur shader.
        context.fill(0, 0, width, height, theme().bgOverlay);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        GuiTheme t = theme();
        context.fill(0, 0, width, height, t.panelBg);

        drawHeader(context, mouseX, mouseY, t);
        drawTabs(context, mouseX, mouseY, t);

        int cx = contentX();
        int cy = contentY();
        int cw = contentW();
        int ch = contentH();

        context.fill(cx, cy, cx + cw, cy + ch, t.panelBg);
        switch (activeTab) {
            case PLACEMENT -> drawPlacementTab(context, mouseX, mouseY, cx, cy, cw, t);
            case ROTATION -> drawRotationTab(context, mouseX, mouseY, cx, cy, cw, t);
            case BLOCKS -> drawBlocksTab(context, mouseX, mouseY, cx, cy, cw, ch, t);
            case PROFILES -> drawProfilesTab(context, mouseX, mouseY, cx, cy, cw, t);
            case HUD_SYSTEM -> drawHudSystemTab(context, mouseX, mouseY, cx, cy, cw, t);
        }

        drawFooter(context, mouseX, mouseY, t);

        if (showUnsavedPrompt) {
            drawUnsavedPromptBar(context, mouseX, mouseY, t);
        }
    }

    private void drawHeader(DrawContext ctx, int mx, int my, GuiTheme t) {
        ctx.fill(0, 0, width, HEADER_H, t.panelHeader);
        ctx.fill(0, HEADER_H, width, HEADER_H + 1, t.border);

        String title = EasyRedstoneClient.MOD_NAME + " v" + EasyRedstoneClient.MOD_VERSION;
        ctx.drawText(textRenderer, title, 10, 12, t.textPrimary, false);

        int xCursor = 12 + textRenderer.getWidth(title) + 10;
        boolean litOk = LitematicaBridge.isLoaded();
        int dotColor = litOk ? t.statusOk : t.statusDanger;
        ctx.fill(xCursor, 13, xCursor + 6, 19, dotColor);
        String litText = litOk ? "LIT: OK" : "LIT: OFF";
        ctx.drawText(textRenderer, litText, xCursor + 9, 12, litOk ? t.statusOk : t.textSecondary, false);

        // Right-aligned controls: Search | Keybinds jump | Master ON/OFF
        int masterW = 64;
        int masterX = width - masterW - 8;
        GuiWidgets.drawButton(
                ctx, textRenderer, masterX, 7, masterW, 18,
                draft.easyRedstoneEnabled ? "ER: ON" : "ER: OFF",
                draft.easyRedstoneEnabled,
                GuiWidgets.isInside(mx, my, masterX, 7, masterW, 18),
                t
        );

        int keyJumpW = 64;
        int keyJumpX = masterX - keyJumpW - 6;
        GuiWidgets.drawButton(
                ctx, textRenderer, keyJumpX, 7, keyJumpW, 18,
                Text.translatable("easyredstone.header.keybinds").getString(),
                activeTab == Tab.HUD_SYSTEM,
                GuiWidgets.isInside(mx, my, keyJumpX, 7, keyJumpW, 18),
                t
        );

        if (width >= 480) {
            int searchW = Math.min(132, Math.max(80, keyJumpX - (xCursor + 62)));
            int searchX = keyJumpX - searchW - 6;
            if (searchX > xCursor + 54) {
                ctx.fill(searchX, 7, searchX + searchW, 25, t.inputBg);
                GuiWidgets.drawBorder(ctx, searchX, 7, searchW, 18, searchFocused ? t.accent : t.border);
                String shown = searchQuery.isEmpty()
                        ? Text.translatable("easyredstone.search.placeholder").getString()
                        : searchQuery;
                ctx.drawText(
                        textRenderer,
                        textRenderer.trimToWidth(shown, searchW - 10),
                        searchX + 5,
                        12,
                        searchQuery.isEmpty() ? t.textMuted : t.textPrimary,
                        false
                );
            }
        }
    }

    private void drawTabs(DrawContext ctx, int mx, int my, GuiTheme t) {
        int tw = tabsWidth();
        ctx.fill(0, HEADER_H + 1, tw, height - FOOTER_H, t.sidebarBg);
        ctx.fill(tw, HEADER_H + 1, tw + 1, height - FOOTER_H, t.border);

        int y = HEADER_H + 10;
        int tabH = 26;
        for (Tab tab : Tab.values()) {
            boolean selected = tab == activeTab;
            boolean hovered = GuiWidgets.isInside(mx, my, 6, y, tw - 12, tabH);
            ctx.fill(6, y, tw - 6, y + tabH, selected ? t.cardHover : (hovered ? t.cardBg : t.sidebarBg));
            if (selected) {
                ctx.fill(6, y, 9, y + tabH, t.accent);
                GuiWidgets.drawBorder(ctx, 6, y, tw - 12, tabH, t.accent);
            }
            String label = Text.translatable(tab.labelKey).getString();
            ctx.drawText(
                    textRenderer,
                    textRenderer.trimToWidth(label, tw - 22),
                    14,
                    y + 9,
                    selected ? t.accent : t.textPrimary,
                    false
            );
            y += tabH + 4;
        }
    }

    private void drawPlacementTab(DrawContext ctx, int mx, int my, int cx, int cy, int cw, GuiTheme t) {
        int x = cx + 10;
        int y = cy + 10;
        int w = cw - 20;

        GuiWidgets.drawToggleRow(ctx, textRenderer, x, y, w, 30,
                Text.translatable("easyredstone.opt.smart_place").getString(),
                Text.translatable("easyredstone.opt.smart_place.desc").getString(),
                draft.smartPlacementEnabled, GuiWidgets.isInside(mx, my, x, y, w, 30), t);
        y += 35;

        GuiWidgets.drawToggleRow(ctx, textRenderer, x, y, w, 30,
                Text.translatable("easyredstone.opt.auto_refill").getString(),
                Text.translatable("easyredstone.opt.auto_refill.desc").getString(),
                draft.autoRefillBuckets, GuiWidgets.isInside(mx, my, x, y, w, 30), t);
        y += 35;

        GuiWidgets.drawToggleRow(ctx, textRenderer, x, y, w, 30,
                Text.translatable("easyredstone.opt.all_blocks").getString(),
                Text.translatable("easyredstone.opt.all_blocks.desc").getString(),
                draft.allowAllBlockItems, GuiWidgets.isInside(mx, my, x, y, w, 30), t);
        y += 35;

        GuiWidgets.drawIntStepper(ctx, textRenderer, x, y, w, 24,
                Text.translatable("easyredstone.opt.sprint_ticks").getString(),
                draft.sprintRestoreTicks, "t", mx, my, t);
        y += 29;

        GuiWidgets.drawIntStepper(ctx, textRenderer, x, y, w, 24,
                Text.translatable("easyredstone.opt.refill_cooldown").getString(),
                draft.bucketRefillCooldownTicks, "t", mx, my, t);
        y += 29;

        String reachNote = Text.translatable(
                "easyredstone.opt.raytrace_info",
                String.format(Locale.ROOT, "%.1f", draft.rayTraceReach),
                String.format(Locale.ROOT, "%.2f", draft.rayTraceStep)
        ).getString();
        ctx.drawText(textRenderer, textRenderer.trimToWidth(reachNote, w), x, y + 4, t.textSecondary, false);
    }

    private void drawRotationTab(DrawContext ctx, int mx, int my, int cx, int cy, int cw, GuiTheme t) {
        int x = cx + 10;
        int y = cy + 10;
        int w = cw - 20;

        GuiWidgets.drawToggleRow(ctx, textRenderer, x, y, w, 30,
                Text.translatable("easyredstone.opt.rotation_spoofer").getString(),
                Text.translatable("easyredstone.opt.rotation_spoofer.desc").getString(),
                draft.rotationSpooferEnabled, GuiWidgets.isInside(mx, my, x, y, w, 30), t);
        y += 35;

        ctx.drawText(textRenderer, Text.translatable("easyredstone.opt.rotation_mode").getString(), x, y + 2, t.textSecondary, false);
        y += 14;
        RotationLogic.Mode[] modes = RotationLogic.Mode.values();
        int gap = 4;
        int bw = Math.max(36, (w - gap * (modes.length - 1)) / modes.length);
        for (int i = 0; i < modes.length; i++) {
            RotationLogic.Mode mode = modes[i];
            int bx = x + i * (bw + gap);
            boolean active = draft.getRotationMode() == mode;
            GuiWidgets.drawButton(ctx, textRenderer, bx, y, bw, 20, mode.id(), active,
                    GuiWidgets.isInside(mx, my, bx, y, bw, 20), t);
        }
        y += 28;

        GuiWidgets.drawToggleRow(ctx, textRenderer, x, y, w, 30,
                Text.translatable("easyredstone.opt.auto_adjust").getString(),
                Text.translatable("easyredstone.opt.auto_adjust.desc").getString(),
                draft.autoAdjustRedstone, GuiWidgets.isInside(mx, my, x, y, w, 30), t);
        y += 35;

        GuiWidgets.drawIntStepper(ctx, textRenderer, x, y, w, 24,
                Text.translatable("easyredstone.opt.wait_block_ticks").getString(),
                draft.waitBlockTicks, "t", mx, my, t);
        y += 28;
        GuiWidgets.drawIntStepper(ctx, textRenderer, x, y, w, 24,
                Text.translatable("easyredstone.opt.wait_sync_ticks").getString(),
                draft.waitSyncTicks, "t", mx, my, t);
        y += 28;
        GuiWidgets.drawIntStepper(ctx, textRenderer, x, y, w, 24,
                Text.translatable("easyredstone.opt.wait_verify_ticks").getString(),
                draft.waitVerifyTicks, "t", mx, my, t);
        y += 28;
        GuiWidgets.drawIntStepper(ctx, textRenderer, x, y, w, 24,
                Text.translatable("easyredstone.opt.extra_click_buffer").getString(),
                draft.extraClickBuffer, "", mx, my, t);
    }

    private void drawBlocksTab(DrawContext ctx, int mx, int my, int cx, int cy, int cw, int ch, GuiTheme t) {
        int x = cx + 8;
        int y = cy + 8;
        boolean hasRight = showBlocksRightSidebar();
        int mainW = hasRight ? cw - BLOCKS_RIGHT_W - 20 : cw - 16;

        int allBtnW = 104;
        GuiWidgets.drawButton(
                ctx, textRenderer, x, y, allBtnW, 20,
                "All Blocks: " + (draft.allowAllBlockItems ? "ON" : "OFF"),
                draft.allowAllBlockItems,
                GuiWidgets.isInside(mx, my, x, y, allBtnW, 20),
                t
        );

        int filterX = x + allBtnW + 6;
        int filterW = Math.max(60, mainW - allBtnW - 6);
        ctx.fill(filterX, y, filterX + filterW, y + 20, t.inputBg);
        GuiWidgets.drawBorder(ctx, filterX, y, filterW, 20, searchFocused ? t.accent : t.border);
        String shown = searchQuery.isEmpty()
                ? Text.translatable("easyredstone.search.placeholder").getString()
                : searchQuery;
        ctx.drawText(textRenderer, textRenderer.trimToWidth(shown, filterW - 10), filterX + 5, y + 6,
                searchQuery.isEmpty() ? t.textMuted : t.textPrimary, false);

        y += 26;
        if (draft.allowAllBlockItems) {
            ctx.fill(x, y, x + mainW, y + 16, t.cardBg);
            GuiWidgets.drawBorder(ctx, x, y, mainW, 16, t.statusWarn);
            String warn = Text.translatable("easyredstone.blocks.all_warning").getString();
            ctx.drawText(textRenderer, textRenderer.trimToWidth(warn, mainW - 10), x + 5, y + 4, t.statusWarn, false);
            y += 20;
        }

        int listH = Math.max(40, cy + ch - y - 8);
        ctx.fill(x, y, x + mainW, y + listH, t.sidebarBg);
        GuiWidgets.drawBorder(ctx, x, y, mainW, listH, t.border);

        int visibleRows = Math.max(1, listH / BLOCK_ROW_H);
        int maxScroll = Math.max(0, filteredBlocks.size() - visibleRows);
        blockScrollOffset = Math.max(0, Math.min(blockScrollOffset, maxScroll));

        for (int i = 0; i < visibleRows; i++) {
            int idx = blockScrollOffset + i;
            if (idx >= filteredBlocks.size()) {
                break;
            }
            BlockEntry entry = filteredBlocks.get(idx);
            int ry = y + i * BLOCK_ROW_H;
            boolean enabled = draft.isItemExplicitlyEnabled(entry.id);
            boolean hov = GuiWidgets.isInside(mx, my, x + 1, ry + 1, mainW - 2, BLOCK_ROW_H - 1);
            if (hov) {
                ctx.fill(x + 1, ry + 1, x + mainW - 1, ry + BLOCK_ROW_H, t.cardHover);
            }
            ctx.drawText(textRenderer, textRenderer.trimToWidth(entry.displayName, mainW - 58), x + 6, ry + 7, t.textPrimary, false);
            GuiWidgets.drawButton(ctx, textRenderer, x + mainW - 44, ry + 3, 38, 16, enabled ? "ON" : "OFF", enabled, hov, t);
        }

        if (hasRight) {
            int rx = x + mainW + 8;
            int ry = cy + 8;
            int rh = ch - 16;
            ctx.fill(rx, ry, rx + BLOCKS_RIGHT_W, ry + rh, t.sidebarBg);
            GuiWidgets.drawBorder(ctx, rx, ry, BLOCKS_RIGHT_W, rh, t.border);
            String header = Text.translatable("easyredstone.blocks.enabled_count", draft.enabledItems.size()).getString();
            ctx.drawText(textRenderer, textRenderer.trimToWidth(header, BLOCKS_RIGHT_W - 10), rx + 6, ry + 6, t.accent, false);

            int itemY = ry + 20;
            int rowH = 18;
            int visEnabled = Math.max(1, (rh - 24) / rowH);
            int maxEnScroll = Math.max(0, draft.enabledItems.size() - visEnabled);
            enabledScrollOffset = Math.max(0, Math.min(enabledScrollOffset, maxEnScroll));

            for (int i = 0; i < visEnabled; i++) {
                int idx = enabledScrollOffset + i;
                if (idx >= draft.enabledItems.size()) {
                    break;
                }
                String id = draft.enabledItems.get(idx);
                String shortName = id.startsWith("minecraft:") ? id.substring(10) : id;
                int iy = itemY + i * rowH;
                ctx.drawText(textRenderer, textRenderer.trimToWidth(shortName, BLOCKS_RIGHT_W - 28), rx + 6, iy + 5, t.textSecondary, false);
                GuiWidgets.drawButton(ctx, textRenderer, rx + BLOCKS_RIGHT_W - 20, iy + 2, 16, 14, "x", false,
                        GuiWidgets.isInside(mx, my, rx + BLOCKS_RIGHT_W - 20, iy + 2, 16, 14), t);
            }
        }
    }

    private void drawProfilesTab(DrawContext ctx, int mx, int my, int cx, int cy, int cw, GuiTheme t) {
        int x = cx + 10;
        int y = cy + 10;
        int w = cw - 20;

        for (SafetyProfile profile : SafetyProfile.values()) {
            boolean active = draft.getProfile() == profile;
            boolean hov = GuiWidgets.isInside(mx, my, x, y, w, 38);
            ctx.fill(x, y, x + w, y + 38, active ? t.cardHover : (hov ? t.cardHover : t.cardBg));
            GuiWidgets.drawBorder(ctx, x, y, w, 38, active ? t.accent : t.border);

            String title = Text.translatable(profile.nameKey).getString();
            String desc = Text.translatable(profile.descKey).getString();
            ctx.drawText(textRenderer, textRenderer.trimToWidth(title, w - 84), x + 8, y + 7, active ? t.accent : t.textPrimary, false);
            ctx.drawText(textRenderer, textRenderer.trimToWidth(desc, w - 84), x + 8, y + 21,
                    profile.antiCheatRisk ? t.statusWarn : t.textSecondary, false);

            GuiWidgets.drawButton(ctx, textRenderer, x + w - 68, y + 10, 60, 18,
                    active ? "ACTIVE" : "APPLY", active, hov, t);
            y += 44;
        }

        // Export / Import safe JSON profiles
        ctx.drawText(textRenderer, Text.translatable("easyredstone.profiles.io_title").getString(), x, y + 4, t.textSecondary, false);
        y += 18;
        int inputW = Math.max(100, w - 150);
        ctx.fill(x, y, x + inputW, y + 20, t.inputBg);
        GuiWidgets.drawBorder(ctx, x, y, inputW, 20, profileInputFocused ? t.accent : t.border);
        ctx.drawText(textRenderer, textRenderer.trimToWidth(profileNameInput, inputW - 8), x + 5, y + 6, t.textPrimary, false);

        int exportX = x + inputW + 6;
        GuiWidgets.drawButton(ctx, textRenderer, exportX, y, 66, 20,
                Text.translatable("easyredstone.profiles.export").getString(), false,
                GuiWidgets.isInside(mx, my, exportX, y, 66, 20), t);
        int importX = exportX + 72;
        GuiWidgets.drawButton(ctx, textRenderer, importX, y, 66, 20,
                Text.translatable("easyredstone.profiles.import").getString(), false,
                GuiWidgets.isInside(mx, my, importX, y, 66, 20), t);

        if (!statusBanner.isEmpty()) {
            ctx.drawText(textRenderer, textRenderer.trimToWidth(statusBanner, w), x, y + 28,
                    statusIsError ? t.statusDanger : t.statusOk, false);
        }
        String hint = Text.translatable("easyredstone.profiles.path_hint").getString();
        ctx.drawText(textRenderer, textRenderer.trimToWidth(hint, w), x, y + 42, t.textMuted, false);
    }

    private void drawHudSystemTab(DrawContext ctx, int mx, int my, int cx, int cy, int cw, GuiTheme t) {
        int x = cx + 10;
        int y = cy + 8;
        int w = cw - 20;

        // TOP: 3-Layer Keybind Manager BEFORE MC Controls
        String keyHeader = Text.translatable("easyredstone.keybind.section_title").getString();
        ctx.drawText(textRenderer, keyHeader, x, y + 3, t.accent, false);
        int mcCtrlW = 108;
        int mcCtrlX = x + w - mcCtrlW;
        GuiWidgets.drawButton(ctx, textRenderer, mcCtrlX, y - 1, mcCtrlW, 16,
                Text.translatable("easyredstone.keybind.open_mc_controls").getString(), false,
                GuiWidgets.isInside(mx, my, mcCtrlX, y - 1, mcCtrlW, 16), t);
        y += 18;

        for (KeySlot slot : KeySlot.values()) {
            String keyValue = getDraftKey(slot);
            List<McCompat.KeyConflict> conflicts = McCompat.findKeyConflicts(
                    getMcKeyBinding(slot), keyValue, client == null ? null : client.options);
            GuiWidgets.drawKeybindRow(
                    ctx, textRenderer, x, y, w, 30,
                    Text.translatable(slot.labelKey).getString(),
                    keyValue,
                    capturingSlot == slot,
                    conflicts,
                    mx, my, t
            );
            y += 33;
        }

        // HUD corner + action bar
        y += 4;
        ctx.drawText(textRenderer, Text.translatable("easyredstone.hud.corner_label").getString(), x, y + 4, t.textSecondary, false);
        int cornerBtnW = 112;
        GuiWidgets.drawButton(ctx, textRenderer, x + w - cornerBtnW, y, cornerBtnW, 18,
                Text.translatable(draft.getHudCorner().translationKey()).getString(), false,
                GuiWidgets.isInside(mx, my, x + w - cornerBtnW, y, cornerBtnW, 18), t);
        y += 22;

        GuiWidgets.drawToggleRow(ctx, textRenderer, x, y, w, 24,
                Text.translatable("easyredstone.opt.action_bar").getString(),
                null,
                draft.showActionBarMessage,
                GuiWidgets.isInside(mx, my, x, y, w, 24), t);
        y += 29;

        // 4 flat theme swatches
        GuiTheme[] palettes = GuiTheme.values();
        int gap = 6;
        int sw = (w - gap * (palettes.length - 1)) / palettes.length;
        for (int i = 0; i < palettes.length; i++) {
            GuiTheme p = palettes[i];
            int sx = x + i * (sw + gap);
            GuiWidgets.drawThemeSwatch(ctx, textRenderer, sx, y, sw, 34, p, draft.getTheme() == p,
                    GuiWidgets.isInside(mx, my, sx, y, sw, 34), t);
        }
        y += 40;

        boolean modMenuOk = FabricLoader.getInstance().isModLoaded("modmenu");
        String info = "Litematica: " + (LitematicaBridge.isLoaded() ? "OK" : "OFF")
                + " | ModMenu: " + (modMenuOk ? "OK" : "OFF")
                + " | Schema v" + draft.schemaVersion;
        ctx.drawText(textRenderer, textRenderer.trimToWidth(info, w), x, y, t.textMuted, false);
    }

    private void drawFooter(DrawContext ctx, int mx, int my, GuiTheme t) {
        int fy = height - FOOTER_H;
        ctx.fill(0, fy, width, height, t.panelHeader);
        ctx.fill(0, fy - 1, width, fy, t.border);

        boolean dirty = isDirty();
        String saveState = Text.translatable(dirty ? "easyredstone.footer.unsaved" : "easyredstone.footer.saved").getString();
        ctx.drawText(textRenderer, saveState, 10, fy + 11, dirty ? t.statusWarn : t.statusOk, false);

        int saveW = 104;
        int cancelW = 62;
        int resetW = 102;
        int saveX = width - saveW - 8;
        int cancelX = saveX - cancelW - 6;
        int resetX = cancelX - resetW - 6;

        GuiWidgets.drawButton(ctx, textRenderer, resetX, fy + 6, resetW, 18,
                Text.translatable("easyredstone.footer.reset").getString(), false,
                GuiWidgets.isInside(mx, my, resetX, fy + 6, resetW, 18), t);
        GuiWidgets.drawButton(ctx, textRenderer, cancelX, fy + 6, cancelW, 18,
                Text.translatable("easyredstone.footer.cancel").getString(), false,
                GuiWidgets.isInside(mx, my, cancelX, fy + 6, cancelW, 18), t);
        GuiWidgets.drawButton(ctx, textRenderer, saveX, fy + 6, saveW, 18,
                Text.translatable("easyredstone.footer.save_apply").getString(), dirty,
                GuiWidgets.isInside(mx, my, saveX, fy + 6, saveW, 18), t);
    }

    private void drawUnsavedPromptBar(DrawContext ctx, int mx, int my, GuiTheme t) {
        int barH = 34;
        int barY = height - FOOTER_H - barH - 2;
        ctx.fill(8, barY, width - 8, barY + barH, t.cardBg);
        GuiWidgets.drawBorder(ctx, 8, barY, width - 16, barH, t.statusWarn);

        ctx.drawText(textRenderer, Text.translatable("easyredstone.unsaved.prompt").getString(), 18, barY + 13, t.statusWarn, false);

        int backW = 68;
        int discardW = 58;
        int saveW = 58;
        int backX = width - backW - 14;
        int discardX = backX - discardW - 6;
        int saveX = discardX - saveW - 6;

        GuiWidgets.drawButton(ctx, textRenderer, saveX, barY + 8, saveW, 18,
                Text.translatable("easyredstone.unsaved.save").getString(), true,
                GuiWidgets.isInside(mx, my, saveX, barY + 8, saveW, 18), t);
        GuiWidgets.drawButton(ctx, textRenderer, discardX, barY + 8, discardW, 18,
                Text.translatable("easyredstone.unsaved.discard").getString(), false,
                GuiWidgets.isInside(mx, my, discardX, barY + 8, discardW, 18), t);
        GuiWidgets.drawButton(ctx, textRenderer, backX, barY + 8, backW, 18,
                Text.translatable("easyredstone.unsaved.back").getString(), false,
                GuiWidgets.isInside(mx, my, backX, barY + 8, backW, 18), t);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x();
        double my = click.y();
        int button = click.button();

        if (capturingSlot != null) {
            // Support mouse side buttons (MOUSE_4 / MOUSE_5) and extra mouse buttons during capture.
            if (button >= GLFW.GLFW_MOUSE_BUTTON_4 && button <= GLFW.GLFW_MOUSE_BUTTON_8) {
                InputUtil.Key mouseKey = InputUtil.Type.MOUSE.createFromCode(button);
                setDraftKey(capturingSlot, McCompat.inputKeyToKeyName(mouseKey));
                capturingSlot = null;
                return true;
            }
            if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                capturingSlot = null;
                return true;
            }
        }

        if (showUnsavedPrompt) {
            return handleUnsavedPromptClick(mx, my);
        }

        searchFocused = false;
        profileInputFocused = false;

        // Header clicks
        if (my < HEADER_H) {
            return handleHeaderClick(mx, my);
        }

        // Footer clicks
        if (my >= height - FOOTER_H) {
            return handleFooterClick(mx, my);
        }

        // Left tabs
        int tw = tabsWidth();
        if (mx < tw) {
            int y = HEADER_H + 10;
            for (Tab tab : Tab.values()) {
                if (GuiWidgets.isInside(mx, my, 6, y, tw - 12, 26)) {
                    activeTab = tab;
                    capturingSlot = null;
                    return true;
                }
                y += 30;
            }
            return true;
        }

        int cx = contentX();
        int cy = contentY();
        int cw = contentW();
        int ch = contentH();

        return switch (activeTab) {
            case PLACEMENT -> handlePlacementClick(mx, my, cx, cy, cw);
            case ROTATION -> handleRotationClick(mx, my, cx, cy, cw);
            case BLOCKS -> handleBlocksClick(mx, my, cx, cy, cw, ch);
            case PROFILES -> handleProfilesClick(mx, my, cx, cy, cw);
            case HUD_SYSTEM -> handleHudSystemClick(mx, my, cx, cy, cw);
        };
    }

    private boolean handleHeaderClick(double mx, double my) {
        int masterW = 64;
        int masterX = width - masterW - 8;
        if (GuiWidgets.isInside(mx, my, masterX, 7, masterW, 18)) {
            draft.easyRedstoneEnabled = !draft.easyRedstoneEnabled;
            return true;
        }
        int keyJumpW = 64;
        int keyJumpX = masterX - keyJumpW - 6;
        if (GuiWidgets.isInside(mx, my, keyJumpX, 7, keyJumpW, 18)) {
            activeTab = Tab.HUD_SYSTEM;
            capturingSlot = null;
            return true;
        }
        if (width >= 480) {
            String title = EasyRedstoneClient.MOD_NAME + " v" + EasyRedstoneClient.MOD_VERSION;
            int xCursor = 12 + textRenderer.getWidth(title) + 10;
            int searchW = Math.min(132, Math.max(80, keyJumpX - (xCursor + 62)));
            int searchX = keyJumpX - searchW - 6;
            if (searchX > xCursor + 54 && GuiWidgets.isInside(mx, my, searchX, 7, searchW, 18)) {
                searchFocused = true;
                activeTab = Tab.BLOCKS;
                return true;
            }
        }
        return false;
    }

    private boolean handleFooterClick(double mx, double my) {
        int fy = height - FOOTER_H;
        int saveW = 104;
        int cancelW = 62;
        int resetW = 102;
        int saveX = width - saveW - 8;
        int cancelX = saveX - cancelW - 6;
        int resetX = cancelX - resetW - 6;

        if (GuiWidgets.isInside(mx, my, saveX, fy + 6, saveW, 18)) {
            saveAndClose();
            return true;
        }
        if (GuiWidgets.isInside(mx, my, cancelX, fy + 6, cancelW, 18)) {
            attemptClose();
            return true;
        }
        if (GuiWidgets.isInside(mx, my, resetX, fy + 6, resetW, 18)) {
            draft.applyFrom(EasyRedstoneConfig.createDefaults());
            statusBanner = Text.translatable("easyredstone.status.reset_done").getString();
            statusIsError = false;
            return true;
        }
        return false;
    }

    private boolean handleUnsavedPromptClick(double mx, double my) {
        int barH = 34;
        int barY = height - FOOTER_H - barH - 2;
        int backW = 68;
        int discardW = 58;
        int saveW = 58;
        int backX = width - backW - 14;
        int discardX = backX - discardW - 6;
        int saveX = discardX - saveW - 6;

        if (GuiWidgets.isInside(mx, my, saveX, barY + 8, saveW, 18)) {
            saveAndClose();
            return true;
        }
        if (GuiWidgets.isInside(mx, my, discardX, barY + 8, discardW, 18)) {
            closeWithoutSaving();
            return true;
        }
        if (GuiWidgets.isInside(mx, my, backX, barY + 8, backW, 18)) {
            showUnsavedPrompt = false;
            return true;
        }
        return true;
    }

    private boolean handlePlacementClick(double mx, double my, int cx, int cy, int cw) {
        int x = cx + 10;
        int y = cy + 10;
        int w = cw - 20;

        if (GuiWidgets.isInside(mx, my, x, y, w, 30)) {
            draft.smartPlacementEnabled = !draft.smartPlacementEnabled;
            return true;
        }
        y += 35;
        if (GuiWidgets.isInside(mx, my, x, y, w, 30)) {
            draft.autoRefillBuckets = !draft.autoRefillBuckets;
            return true;
        }
        y += 35;
        if (GuiWidgets.isInside(mx, my, x, y, w, 30)) {
            draft.allowAllBlockItems = !draft.allowAllBlockItems;
            return true;
        }
        y += 35;
        int step = checkStepperClick(mx, my, x, y, w, 24);
        if (step != 0) {
            draft.sprintRestoreTicks = Math.max(0, Math.min(40, draft.sprintRestoreTicks + step));
            return true;
        }
        y += 29;
        step = checkStepperClick(mx, my, x, y, w, 24);
        if (step != 0) {
            draft.bucketRefillCooldownTicks = Math.max(0, Math.min(20, draft.bucketRefillCooldownTicks + step));
            return true;
        }
        return false;
    }

    private boolean handleRotationClick(double mx, double my, int cx, int cy, int cw) {
        int x = cx + 10;
        int y = cy + 10;
        int w = cw - 20;

        if (GuiWidgets.isInside(mx, my, x, y, w, 30)) {
            draft.rotationSpooferEnabled = !draft.rotationSpooferEnabled;
            return true;
        }
        y += 49;
        RotationLogic.Mode[] modes = RotationLogic.Mode.values();
        int gap = 4;
        int bw = Math.max(36, (w - gap * (modes.length - 1)) / modes.length);
        for (int i = 0; i < modes.length; i++) {
            int bx = x + i * (bw + gap);
            if (GuiWidgets.isInside(mx, my, bx, y, bw, 20)) {
                draft.setRotationMode(modes[i]);
                return true;
            }
        }
        y += 28;
        if (GuiWidgets.isInside(mx, my, x, y, w, 30)) {
            draft.autoAdjustRedstone = !draft.autoAdjustRedstone;
            return true;
        }
        y += 35;
        int step = checkStepperClick(mx, my, x, y, w, 24);
        if (step != 0) {
            draft.waitBlockTicks = Math.max(5, Math.min(200, draft.waitBlockTicks + step * 5));
            return true;
        }
        y += 28;
        step = checkStepperClick(mx, my, x, y, w, 24);
        if (step != 0) {
            draft.waitSyncTicks = Math.max(0, Math.min(40, draft.waitSyncTicks + step));
            return true;
        }
        y += 28;
        step = checkStepperClick(mx, my, x, y, w, 24);
        if (step != 0) {
            draft.waitVerifyTicks = Math.max(1, Math.min(40, draft.waitVerifyTicks + step));
            return true;
        }
        y += 28;
        step = checkStepperClick(mx, my, x, y, w, 24);
        if (step != 0) {
            draft.extraClickBuffer = Math.max(0, Math.min(12, draft.extraClickBuffer + step));
            return true;
        }
        return false;
    }

    private boolean handleBlocksClick(double mx, double my, int cx, int cy, int cw, int ch) {
        int x = cx + 8;
        int y = cy + 8;
        boolean hasRight = showBlocksRightSidebar();
        int mainW = hasRight ? cw - BLOCKS_RIGHT_W - 20 : cw - 16;

        int allBtnW = 104;
        if (GuiWidgets.isInside(mx, my, x, y, allBtnW, 20)) {
            draft.allowAllBlockItems = !draft.allowAllBlockItems;
            return true;
        }
        int filterX = x + allBtnW + 6;
        int filterW = Math.max(60, mainW - allBtnW - 6);
        if (GuiWidgets.isInside(mx, my, filterX, y, filterW, 20)) {
            searchFocused = true;
            return true;
        }

        y += 26;
        if (draft.allowAllBlockItems) {
            y += 20;
        }
        int listH = Math.max(40, cy + ch - y - 8);
        int visibleRows = Math.max(1, listH / BLOCK_ROW_H);

        if (GuiWidgets.isInside(mx, my, x, y, mainW, listH)) {
            int row = (int) ((my - y) / BLOCK_ROW_H);
            int idx = blockScrollOffset + row;
            if (idx >= 0 && idx < filteredBlocks.size() && row < visibleRows) {
                BlockEntry entry = filteredBlocks.get(idx);
                draft.setItemEnabled(entry.id, !draft.isItemExplicitlyEnabled(entry.id));
                return true;
            }
        }

        if (hasRight) {
            int rx = x + mainW + 8;
            int ry = cy + 8;
            int rh = ch - 16;
            int itemY = ry + 20;
            int rowH = 18;
            int visEnabled = Math.max(1, (rh - 24) / rowH);
            for (int i = 0; i < visEnabled; i++) {
                int idx = enabledScrollOffset + i;
                if (idx >= draft.enabledItems.size()) {
                    break;
                }
                int iy = itemY + i * rowH;
                if (GuiWidgets.isInside(mx, my, rx + BLOCKS_RIGHT_W - 20, iy + 2, 16, 14)) {
                    draft.setItemEnabled(draft.enabledItems.get(idx), false);
                    return true;
                }
            }
        }
        return false;
    }

    private boolean handleProfilesClick(double mx, double my, int cx, int cy, int cw) {
        int x = cx + 10;
        int y = cy + 10;
        int w = cw - 20;

        for (SafetyProfile profile : SafetyProfile.values()) {
            if (GuiWidgets.isInside(mx, my, x, y, w, 38)) {
                profile.applyTo(draft);
                statusBanner = Text.translatable("easyredstone.profiles.applied", Text.translatable(profile.nameKey)).getString();
                statusIsError = false;
                return true;
            }
            y += 44;
        }

        y += 18;
        int inputW = Math.max(100, w - 150);
        if (GuiWidgets.isInside(mx, my, x, y, inputW, 20)) {
            profileInputFocused = true;
            return true;
        }
        int exportX = x + inputW + 6;
        if (GuiWidgets.isInside(mx, my, exportX, y, 66, 20)) {
            boolean ok = SafetyProfile.exportProfile(EasyRedstoneClient.getConfigDir(), profileNameInput, draft);
            statusBanner = Text.translatable(ok ? "easyredstone.profiles.export_ok" : "easyredstone.profiles.io_error").getString();
            statusIsError = !ok;
            return true;
        }
        int importX = exportX + 72;
        if (GuiWidgets.isInside(mx, my, importX, y, 66, 20)) {
            boolean ok = SafetyProfile.importProfile(EasyRedstoneClient.getConfigDir(), profileNameInput, draft);
            statusBanner = Text.translatable(ok ? "easyredstone.profiles.import_ok" : "easyredstone.profiles.io_error").getString();
            statusIsError = !ok;
            return true;
        }
        return false;
    }

    private boolean handleHudSystemClick(double mx, double my, int cx, int cy, int cw) {
        int x = cx + 10;
        int y = cy + 8;
        int w = cw - 20;

        int mcCtrlW = 108;
        int mcCtrlX = x + w - mcCtrlW;
        if (GuiWidgets.isInside(mx, my, mcCtrlX, y - 1, mcCtrlW, 16)) {
            McCompat.openMcControlsScreen(client, this);
            return true;
        }
        y += 18;

        for (KeySlot slot : KeySlot.values()) {
            int keyBtnW = 108;
            int clearW = 20;
            int clearX = x + w - clearW - 6;
            int keyBtnX = clearX - keyBtnW - 4;
            int by = y + (30 - 18) / 2;

            if (GuiWidgets.isInside(mx, my, clearX, by, clearW, 18)) {
                setDraftKey(slot, "NONE");
                capturingSlot = null;
                return true;
            }
            if (GuiWidgets.isInside(mx, my, keyBtnX, by, keyBtnW, 18)) {
                capturingSlot = (capturingSlot == slot) ? null : slot;
                return true;
            }
            y += 33;
        }

        y += 4;
        int cornerBtnW = 112;
        if (GuiWidgets.isInside(mx, my, x + w - cornerBtnW, y, cornerBtnW, 18)) {
            draft.setHudCorner(draft.getHudCorner().next());
            return true;
        }
        y += 22;
        if (GuiWidgets.isInside(mx, my, x, y, w, 24)) {
            draft.showActionBarMessage = !draft.showActionBarMessage;
            return true;
        }
        y += 29;
        GuiTheme[] palettes = GuiTheme.values();
        int gap = 6;
        int sw = (w - gap * (palettes.length - 1)) / palettes.length;
        for (int i = 0; i < palettes.length; i++) {
            int sx = x + i * (sw + gap);
            if (GuiWidgets.isInside(mx, my, sx, y, sw, 34)) {
                draft.setTheme(palettes[i]);
                return true;
            }
        }
        return false;
    }

    private static int checkStepperClick(double mx, double my, int x, int y, int w, int h) {
        int btnSize = 18;
        int by = y + (h - btnSize) / 2;
        int plusX = x + w - btnSize - 6;
        int valW = 44;
        int valX = plusX - valW - 2;
        int minusX = valX - btnSize - 2;
        if (GuiWidgets.isInside(mx, my, minusX, by, btnSize, btnSize)) {
            return -1;
        }
        if (GuiWidgets.isInside(mx, my, plusX, by, btnSize, btnSize)) {
            return 1;
        }
        return 0;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (activeTab == Tab.BLOCKS) {
            int delta = verticalAmount > 0 ? -2 : 2;
            if (showBlocksRightSidebar() && mouseX >= width - BLOCKS_RIGHT_W - 12) {
                enabledScrollOffset = Math.max(0, enabledScrollOffset + delta);
            } else {
                blockScrollOffset = Math.max(0, blockScrollOffset + delta);
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int keyCode = input.key();

        if (capturingSlot != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                capturingSlot = null;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE || keyCode == GLFW.GLFW_KEY_DELETE) {
                setDraftKey(capturingSlot, "NONE");
                capturingSlot = null;
                return true;
            }
            InputUtil.Key pressed = InputUtil.Type.KEYSYM.createFromCode(keyCode);
            String keyName = McCompat.inputKeyToKeyName(pressed);
            if (!"NONE".equals(keyName)) {
                setDraftKey(capturingSlot, keyName);
            }
            capturingSlot = null;
            return true;
        }

        if (searchFocused) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) {
                searchFocused = false;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !searchQuery.isEmpty()) {
                searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
                rebuildFilteredBlocks();
                return true;
            }
            return true;
        }

        if (profileInputFocused) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) {
                profileInputFocused = false;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !profileNameInput.isEmpty()) {
                profileNameInput = profileNameInput.substring(0, profileNameInput.length() - 1);
                return true;
            }
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (showUnsavedPrompt) {
                showUnsavedPrompt = false;
            } else {
                attemptClose();
            }
            return true;
        }

        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        int codepoint = input.codepoint();
        if (searchFocused && codepoint >= 32 && searchQuery.length() < 48) {
            searchQuery += (char) codepoint;
            rebuildFilteredBlocks();
            return true;
        }
        if (profileInputFocused && profileNameInput.length() < 48) {
            char ch = (char) codepoint;
            if ((ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z')
                    || (ch >= '0' && ch <= '9') || ch == '_' || ch == '-') {
                profileNameInput += ch;
                return true;
            }
        }
        return super.charTyped(input);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private String getDraftKey(KeySlot slot) {
        return switch (slot) {
            case GUI -> draft.keybinds.guiKey;
            case TOGGLE -> draft.keybinds.toggleKey;
            case CYCLE_ROTATION -> draft.keybinds.cycleRotationKey;
            case CYCLE_PROFILE -> draft.keybinds.cycleProfileKey;
        };
    }

    private void setDraftKey(KeySlot slot, String keyName) {
        String normalized = EasyRedstoneConfig.normalizeKeyName(keyName, "NONE");
        switch (slot) {
            case GUI -> draft.keybinds.guiKey = normalized;
            case TOGGLE -> draft.keybinds.toggleKey = normalized;
            case CYCLE_ROTATION -> draft.keybinds.cycleRotationKey = normalized;
            case CYCLE_PROFILE -> draft.keybinds.cycleProfileKey = normalized;
        }
    }

    private KeyBinding getMcKeyBinding(KeySlot slot) {
        return switch (slot) {
            case GUI -> EasyRedstoneClient.getGuiKey();
            case TOGGLE -> EasyRedstoneClient.getToggleKey();
            case CYCLE_ROTATION -> EasyRedstoneClient.getCycleRotationKey();
            case CYCLE_PROFILE -> EasyRedstoneClient.getCycleProfileKey();
        };
    }

    private void attemptClose() {
        if (isDirty()) {
            showUnsavedPrompt = true;
        } else {
            closeWithoutSaving();
        }
    }

    private void saveAndClose() {
        boolean keysChanged = !draft.keybinds.equals(baseline.keybinds);
        EasyRedstoneClient.applyAndSaveConfig(client, draft, keysChanged);
        showUnsavedPrompt = false;
        if (client != null) {
            client.setScreen(parent);
        }
    }

    private void closeWithoutSaving() {
        showUnsavedPrompt = false;
        if (client != null) {
            client.setScreen(parent);
        }
    }
}
