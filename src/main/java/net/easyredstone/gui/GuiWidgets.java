package net.easyredstone.gui;

import net.easyredstone.compat.McCompat;
import net.easyredstone.core.GuiTheme;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.List;

/**
 * Lightweight flat widgets drawn purely with DrawContext (zero blur, zero external UI libs).
 */
public final class GuiWidgets {

    private GuiWidgets() {
    }

    public static boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public static void drawBorder(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }

    public static void drawButton(
            DrawContext ctx,
            TextRenderer tr,
            int x,
            int y,
            int w,
            int h,
            String label,
            boolean active,
            boolean hovered,
            GuiTheme theme
    ) {
        int bg = active ? theme.accent : (hovered ? theme.cardHover : theme.cardBg);
        int fg = active ? theme.accentText : theme.textPrimary;
        ctx.fill(x, y, x + w, y + h, bg);
        drawBorder(ctx, x, y, w, h, active ? theme.accentHover : theme.border);
        String clipped = tr.trimToWidth(label, Math.max(8, w - 8));
        int tw = tr.getWidth(clipped);
        ctx.drawText(tr, clipped, x + (w - tw) / 2, y + (h - 8) / 2, fg, false);
    }

    public static void drawToggleRow(
            DrawContext ctx,
            TextRenderer tr,
            int x,
            int y,
            int w,
            int h,
            String title,
            String subtitle,
            boolean value,
            boolean hovered,
            GuiTheme theme
    ) {
        ctx.fill(x, y, x + w, y + h, hovered ? theme.cardHover : theme.cardBg);
        drawBorder(ctx, x, y, w, h, theme.border);

        int maxTextW = Math.max(20, w - 64);
        ctx.drawText(tr, tr.trimToWidth(title, maxTextW), x + 8, y + (subtitle == null ? (h - 8) / 2 : 5), theme.textPrimary, false);
        if (subtitle != null && !subtitle.isEmpty()) {
            ctx.drawText(tr, tr.trimToWidth(subtitle, maxTextW), x + 8, y + 17, theme.textSecondary, false);
        }

        int pillW = 40;
        int pillH = 16;
        int px = x + w - pillW - 8;
        int py = y + (h - pillH) / 2;
        ctx.fill(px, py, px + pillW, py + pillH, value ? theme.toggleOn : theme.toggleOff);
        drawBorder(ctx, px, py, pillW, pillH, theme.border);
        String pillLabel = value ? "ON" : "OFF";
        int pw = tr.getWidth(pillLabel);
        ctx.drawText(tr, pillLabel, px + (pillW - pw) / 2, py + 4, 0xFFFFFFFF, false);
    }

    public static int drawIntStepper(
            DrawContext ctx,
            TextRenderer tr,
            int x,
            int y,
            int w,
            int h,
            String label,
            int value,
            String unit,
            double mx,
            double my,
            GuiTheme theme
    ) {
        ctx.fill(x, y, x + w, y + h, theme.cardBg);
        drawBorder(ctx, x, y, w, h, theme.border);
        int textMax = Math.max(20, w - 98);
        ctx.drawText(tr, tr.trimToWidth(label, textMax), x + 8, y + (h - 8) / 2, theme.textPrimary, false);

        int btnSize = 18;
        int by = y + (h - btnSize) / 2;
        int plusX = x + w - btnSize - 6;
        int valW = 44;
        int valX = plusX - valW - 2;
        int minusX = valX - btnSize - 2;

        drawButton(ctx, tr, minusX, by, btnSize, btnSize, "-", false, isInside(mx, my, minusX, by, btnSize, btnSize), theme);
        ctx.fill(valX, by, valX + valW, by + btnSize, theme.inputBg);
        drawBorder(ctx, valX, by, valW, btnSize, theme.border);
        String valText = unit == null || unit.isEmpty() ? String.valueOf(value) : value + unit;
        int vw = tr.getWidth(valText);
        ctx.drawText(tr, valText, valX + (valW - vw) / 2, by + 5, theme.accent, false);
        drawButton(ctx, tr, plusX, by, btnSize, btnSize, "+", false, isInside(mx, my, plusX, by, btnSize, btnSize), theme);

        return minusX;
    }

    public static void drawKeybindRow(
            DrawContext ctx,
            TextRenderer tr,
            int x,
            int y,
            int w,
            int h,
            String actionLabel,
            String keyLabel,
            boolean capturing,
            List<McCompat.KeyConflict> conflicts,
            double mx,
            double my,
            GuiTheme theme
    ) {
        ctx.fill(x, y, x + w, y + h, theme.cardBg);
        drawBorder(ctx, x, y, w, h, capturing ? theme.accent : theme.border);

        int keyBtnW = 108;
        int keyBtnH = 18;
        int clearW = 20;
        int clearX = x + w - clearW - 6;
        int keyBtnX = clearX - keyBtnW - 4;
        int by = y + (h - keyBtnH) / 2;

        int maxLabelW = Math.max(20, keyBtnX - x - 12);
        ctx.drawText(tr, tr.trimToWidth(actionLabel, maxLabelW), x + 8, y + 5, theme.textPrimary, false);

        if (conflicts != null && !conflicts.isEmpty()) {
            boolean critical = false;
            StringBuilder names = new StringBuilder();
            for (int i = 0; i < conflicts.size(); i++) {
                McCompat.KeyConflict c = conflicts.get(i);
                if (c.critical()) {
                    critical = true;
                }
                if (i > 0) {
                    names.append(", ");
                }
                names.append(c.displayName());
            }
            int warnColor = critical ? theme.statusDanger : theme.statusWarn;
            String prefix = Text.translatable(
                    critical ? "easyredstone.keybind.conflict_critical" : "easyredstone.keybind.conflict_warn",
                    names.toString()
            ).getString();
            ctx.drawText(tr, tr.trimToWidth(prefix, maxLabelW), x + 8, y + 17, warnColor, false);
        } else {
            ctx.drawText(tr, tr.trimToWidth(Text.translatable("easyredstone.keybind.no_conflict").getString(), maxLabelW), x + 8, y + 17, theme.statusOk, false);
        }

        String btnText = capturing
                ? Text.translatable("easyredstone.keybind.press_any").getString()
                : McCompat.formatKeyLabel(keyLabel);
        drawButton(ctx, tr, keyBtnX, by, keyBtnW, keyBtnH, btnText, capturing, isInside(mx, my, keyBtnX, by, keyBtnW, keyBtnH), theme);
        drawButton(ctx, tr, clearX, by, clearW, keyBtnH, "X", false, isInside(mx, my, clearX, by, clearW, keyBtnH), theme);
    }

    public static void drawThemeSwatch(
            DrawContext ctx,
            TextRenderer tr,
            int x,
            int y,
            int w,
            int h,
            GuiTheme palette,
            boolean selected,
            boolean hovered,
            GuiTheme activeTheme
    ) {
        ctx.fill(x, y, x + w, y + h, hovered ? activeTheme.cardHover : activeTheme.cardBg);
        drawBorder(ctx, x, y, w, h, selected ? activeTheme.accent : activeTheme.border);

        int barY = y + 6;
        int sw = (w - 16) / 3;
        ctx.fill(x + 6, barY, x + 6 + sw, barY + 10, palette.panelBg);
        ctx.fill(x + 8 + sw, barY, x + 8 + sw * 2, barY + 10, palette.accent);
        ctx.fill(x + 10 + sw * 2, barY, x + w - 6, barY + 10, palette.statusOk);

        String name = Text.translatable(palette.translationKey).getString();
        ctx.drawText(tr, tr.trimToWidth(name, w - 12), x + 6, y + 20, selected ? activeTheme.accent : activeTheme.textPrimary, false);
    }
}
