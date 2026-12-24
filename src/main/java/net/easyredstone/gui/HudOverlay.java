package net.easyredstone.gui;

import net.easyredstone.EasyRedstoneClient;
import net.easyredstone.compat.LitematicaBridge;
import net.easyredstone.core.EasyRedstoneConfig;
import net.easyredstone.core.GuiTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

/**
 * Ultra-thin single-line HUD overlay anchored to one of 4 corners (or disabled).
 * Never draws near the crosshair.
 */
public final class HudOverlay {

    private static final int MARGIN = 6;
    private static final int PAD_X = 6;
    private static final int BAR_H = 14;

    private HudOverlay() {
    }

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || client.options == null || client.options.hudHidden) {
            return;
        }
        EasyRedstoneConfig cfg = EasyRedstoneClient.getConfig();
        EasyRedstoneConfig.HudCorner corner = cfg.getHudCorner();
        if (corner == EasyRedstoneConfig.HudCorner.OFF) {
            return;
        }

        GuiTheme theme = cfg.getTheme();
        TextRenderer tr = client.textRenderer;
        boolean on = EasyRedstoneClient.isEnabled();
        String status = on ? "ON" : "OFF";
        String dir = cfg.getRotationMode().id();
        String lit = LitematicaBridge.isLoaded() ? "OK" : "OFF";
        String profile = cfg.getProfile().shortTag;
        String text = "[ER: " + status + " | " + dir + " | LIT: " + lit + " | " + profile + "]";

        int width = tr.getWidth(text) + PAD_X * 2;
        int screenW = client.getWindow().getScaledWidth();
        int screenH = client.getWindow().getScaledHeight();

        int x = switch (corner) {
            case TOP_RIGHT, BOTTOM_RIGHT -> screenW - width - MARGIN;
            default -> MARGIN;
        };
        int y = switch (corner) {
            case BOTTOM_LEFT, BOTTOM_RIGHT -> screenH - BAR_H - MARGIN;
            default -> MARGIN;
        };

        context.fill(x, y, x + width, y + BAR_H, theme.panelBg);
        GuiWidgets.drawBorder(context, x, y, width, BAR_H, on ? theme.accent : theme.border);
        context.drawText(tr, text, x + PAD_X, y + 3, on ? theme.textPrimary : theme.textMuted, false);
    }
}
