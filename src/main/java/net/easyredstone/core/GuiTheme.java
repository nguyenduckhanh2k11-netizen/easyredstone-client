package net.easyredstone.core;

import java.util.Locale;

/**
 * Four flat, high-contrast color palettes for ClickGUI and HUD.
 * Intentionally avoids blur and heavy shadows to stay fast on low-end CPUs/iGPUs.
 */
public enum GuiTheme {
    SLATE_CYAN(
            "SLATE_CYAN",
            "easyredstone.theme.slate_cyan",
            0x9A0D131A,
            0xF0151D26,
            0xF81B2531,
            0xEE111820,
            0xEE1E2936,
            0xFF263445,
            0xFF314459,
            0xFF22D3EE,
            0xFF67E8F9,
            0xFF06131A,
            0xFFEAF2F8,
            0xFF9FB3C8,
            0xFF6A7E94,
            0xFF22C55E,
            0xFFFACC15,
            0xFFF87171,
            0xFF16A34A,
            0xFF334155,
            0xFF0F161E
    ),
    VICE_PINK(
            "VICE_PINK",
            "easyredstone.theme.vice_pink",
            0x9A150D1C,
            0xF01F1429,
            0xF8281936,
            0xEE180F21,
            0xEE2A1C38,
            0xFF38254A,
            0xFF4F3466,
            0xFFF472B6,
            0xFFF9A8D4,
            0xFF1E0816,
            0xFFFDF2F8,
            0xFFC4B5D4,
            0xFF8C7AA3,
            0xFF34D399,
            0xFFFBBF24,
            0xFFFB7185,
            0xFFDB2777,
            0xFF3E2D4D,
            0xFF150C1C
    ),
    AMBER_INDUSTRIAL(
            "AMBER_INDUSTRIAL",
            "easyredstone.theme.amber_industrial",
            0x9A14120F,
            0xF01E1B16,
            0xF827221B,
            0xEE171410,
            0xEE29241D,
            0xFF362F26,
            0xFF4D4234,
            0xFFF59E0B,
            0xFFFBBF24,
            0xFF1A1102,
            0xFFFAF5EC,
            0xFFC7B9A3,
            0xFF8C7E69,
            0xFF4ADE80,
            0xFFFDE047,
            0xFFEF4444,
            0xFFD97706,
            0xFF3D352B,
            0xFF13110D
    ),
    EMERALD_MONO(
            "EMERALD_MONO",
            "easyredstone.theme.emerald_mono",
            0x9A0B1410,
            0xF0111F19,
            0xF8162920,
            0xEE0D1914,
            0xEE192D24,
            0xFF213B2F,
            0xFF2E5442,
            0xFF10B981,
            0xFF34D399,
            0xFF051A12,
            0xFFECFDF5,
            0xFF9AC5B2,
            0xFF638A78,
            0xFF4ADE80,
            0xFFFACC15,
            0xFFF87171,
            0xFF059669,
            0xFF283D34,
            0xFF0B1410
    );

    public final String id;
    public final String translationKey;
    public final int bgOverlay;
    public final int panelBg;
    public final int panelHeader;
    public final int sidebarBg;
    public final int cardBg;
    public final int cardHover;
    public final int border;
    public final int accent;
    public final int accentHover;
    public final int accentText;
    public final int textPrimary;
    public final int textSecondary;
    public final int textMuted;
    public final int statusOk;
    public final int statusWarn;
    public final int statusDanger;
    public final int toggleOn;
    public final int toggleOff;
    public final int inputBg;

    GuiTheme(
            String id,
            String translationKey,
            int bgOverlay,
            int panelBg,
            int panelHeader,
            int sidebarBg,
            int cardBg,
            int cardHover,
            int border,
            int accent,
            int accentHover,
            int accentText,
            int textPrimary,
            int textSecondary,
            int textMuted,
            int statusOk,
            int statusWarn,
            int statusDanger,
            int toggleOn,
            int toggleOff,
            int inputBg
    ) {
        this.id = id;
        this.translationKey = translationKey;
        this.bgOverlay = bgOverlay;
        this.panelBg = panelBg;
        this.panelHeader = panelHeader;
        this.sidebarBg = sidebarBg;
        this.cardBg = cardBg;
        this.cardHover = cardHover;
        this.border = border;
        this.accent = accent;
        this.accentHover = accentHover;
        this.accentText = accentText;
        this.textPrimary = textPrimary;
        this.textSecondary = textSecondary;
        this.textMuted = textMuted;
        this.statusOk = statusOk;
        this.statusWarn = statusWarn;
        this.statusDanger = statusDanger;
        this.toggleOn = toggleOn;
        this.toggleOff = toggleOff;
        this.inputBg = inputBg;
    }

    public GuiTheme next() {
        GuiTheme[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public static GuiTheme fromId(String raw) {
        if (raw == null || raw.isBlank()) {
            return SLATE_CYAN;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        for (GuiTheme theme : values()) {
            if (theme.id.equals(normalized)) {
                return theme;
            }
        }
        return SLATE_CYAN;
    }
}
