package com.exteragram.messenger.ios.login;

/**
 * Exact port of the parts of {@code PresentationThemeList} used by the iOS 13.5 phone-entry screen.
 *
 * Source (Telegram-iOS release-13.5):
 *   submodules/TelegramPresentationData/Sources/PresentationTheme.swift
 *   submodules/TelegramPresentationData/Sources/DefaultDayPresentationTheme.swift  (list L472-509)
 *   submodules/TelegramPresentationData/Sources/DefaultDarkPresentationTheme.swift (list L416-453)
 *   submodules/PresentationDataUtils/Sources/SolidRoundedButtonNode.swift           (SolidRoundedButtonTheme(theme:))
 */
public final class IosLoginTheme {
    public final int plainBackgroundColor;
    public final int itemPrimaryTextColor;
    public final int itemAccentColor;
    public final int itemDisabledTextColor;
    public final int itemPlaceholderTextColor;
    public final int itemBlocksBackgroundColor;
    public final int itemHighlightedBackgroundColor;
    public final int itemPlainSeparatorColor;
    public final int disclosureArrowColor;
    public final int switchFrameColor;
    public final int switchHandleColor;
    public final int switchContentColor;
    public final int itemCheckFillColor;
    public final int itemCheckForegroundColor;

    private IosLoginTheme(
            int plainBackgroundColor,
            int itemPrimaryTextColor,
            int itemAccentColor,
            int itemDisabledTextColor,
            int itemPlaceholderTextColor,
            int itemBlocksBackgroundColor,
            int itemHighlightedBackgroundColor,
            int itemPlainSeparatorColor,
            int disclosureArrowColor,
            int switchFrameColor,
            int switchHandleColor,
            int switchContentColor,
            int itemCheckFillColor,
            int itemCheckForegroundColor) {
        this.plainBackgroundColor = plainBackgroundColor;
        this.itemPrimaryTextColor = itemPrimaryTextColor;
        this.itemAccentColor = itemAccentColor;
        this.itemDisabledTextColor = itemDisabledTextColor;
        this.itemPlaceholderTextColor = itemPlaceholderTextColor;
        this.itemBlocksBackgroundColor = itemBlocksBackgroundColor;
        this.itemHighlightedBackgroundColor = itemHighlightedBackgroundColor;
        this.itemPlainSeparatorColor = itemPlainSeparatorColor;
        this.disclosureArrowColor = disclosureArrowColor;
        this.switchFrameColor = switchFrameColor;
        this.switchHandleColor = switchHandleColor;
        this.switchContentColor = switchContentColor;
        this.itemCheckFillColor = itemCheckFillColor;
        this.itemCheckForegroundColor = itemCheckForegroundColor;
    }

    /** UIColor(rgb: 0x545458, alpha: 0.55) and UIColor(rgb: 0xffffff, alpha: 0.28) premultiplied to ARGB. */
    private static final IosLoginTheme DAY = new IosLoginTheme(
            0xFFFFFFFF, // plainBackgroundColor
            0xFF000000, // itemPrimaryTextColor
            0xFF0088FF, // itemAccentColor (defaultDayAccentColor)
            0xFF8E8E93, // itemDisabledTextColor
            0xFFC8C8CE, // itemPlaceholderTextColor
            0xFFFFFFFF, // itemBlocksBackgroundColor
            0xFFE5E5EA, // itemHighlightedBackgroundColor
            0xFFC8C7CC, // itemPlainSeparatorColor
            0xFFBAB9BE, // disclosureArrowColor
            0xFFE9E9EA, // switchColors.frameColor
            0xFFFFFFFF, // switchColors.handleColor
            0xFF35C759, // switchColors.contentColor
            0xFF0088FF, // itemCheckColors.fillColor
            0xFFFFFFFF  // itemCheckColors.foregroundColor
    );

    private static final IosLoginTheme DARK = new IosLoginTheme(
            0xFF000000, // plainBackgroundColor
            0xFFFFFFFF, // itemPrimaryTextColor
            0xFFFFFFFF, // itemAccentColor
            0xFF8F8F8F, // itemDisabledTextColor
            0xFF4D4D4D, // itemPlaceholderTextColor
            0xFF1C1C1D, // itemBlocksBackgroundColor
            0xFF313135, // itemHighlightedBackgroundColor
            0x8C545458, // itemPlainSeparatorColor (0x545458 @ 0.55)
            0x47FFFFFF, // disclosureArrowColor (0xffffff @ 0.28)
            0xFF39393D, // switchColors.frameColor
            0xFF121212, // switchColors.handleColor
            0xFF67CE67, // switchColors.contentColor
            0xFFFFFFFF, // itemCheckColors.fillColor
            0xFF000000  // itemCheckColors.foregroundColor
    );

    /** PresentationTheme list colors for the current app theme. */
    public static IosLoginTheme current() {
        return of(org.telegram.ui.ActionBar.Theme.isCurrentThemeDark());
    }

    public static IosLoginTheme day() {
        return DAY;
    }

    public static IosLoginTheme dark() {
        return DARK;
    }

    public static IosLoginTheme of(boolean dark) {
        return dark ? DARK : DAY;
    }

    private static int mix(int background, int foreground, float alpha) {
        int br = (background >> 16) & 0xFF;
        int bg = (background >> 8) & 0xFF;
        int bb = background & 0xFF;
        int fr = (foreground >> 16) & 0xFF;
        int fg = (foreground >> 8) & 0xFF;
        int fb = foreground & 0xFF;
        int r = Math.round(br + (fr - br) * alpha);
        int g = Math.round(bg + (fg - bg) * alpha);
        int b = Math.round(bb + (fb - bb) * alpha);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** SolidRoundedButtonTheme(theme:) — PresentationDataUtils/Sources/SolidRoundedButtonNode.swift L7-9. */
    public int buttonBackgroundColor() {
        return itemCheckFillColor;
    }

    public int buttonForegroundColor() {
        return itemCheckForegroundColor;
    }

    public int buttonDisabledBackgroundColor() {
        return mix(plainBackgroundColor, itemDisabledTextColor, 0.15f);
    }

    public int buttonDisabledForegroundColor() {
        return itemDisabledTextColor;
    }

    /** UIColor(white: 0.0, alpha: 0.4) — PhoneConfirmationController.Node.dimNode. */
    public static final int DIM_COLOR = 0x66000000;
    /** ManagedPhoneAnimationNode.plateNode.backgroundColor = UIColor(rgb: 0xc30023). */
    public static final int PHONE_PLATE_COLOR = 0xFFC30023;
}
