package com.exteragram.messenger.ios.chatlist;

/**
 * Metrics and font sizes ported 1:1 (in iOS points == Android dp) from Telegram-iOS release-13.5.
 *
 * Sources:
 *   submodules/ChatListUI/Sources/Node/ChatListItem.swift               (asyncLayout apply block, L2870-3100, L4450-4500, L5000-5100, L5220-5240, L5920-5935)
 *   submodules/ChatListUI/Sources/Node/ChatListBadgeNode.swift          (badge width / height)
 *   submodules/TelegramUI/Components/Stories/StoryPeerListComponent/Sources/StoryPeerListItemComponent.swift
 *   submodules/TelegramUI/Components/Stories/StoryPeerListComponent/Sources/StoryPeerListComponent.swift
 *   submodules/TelegramUI/Components/Stories/StoryPeerListComponent/Sources/StoryPeerListTitleLayout.swift
 *   submodules/TelegramUI/Components/NavigationBarComponent/Sources/NavigationBarComponent.swift (44pt capsule)
 */
public final class IosChatMetrics {
    private IosChatMetrics() {}

    // ---- Chat row (ChatListItem.swift) ----
    /** item.presentationData.fontSize.baseDisplaySize default. L2874 */
    public static final float BASE_DISPLAY_SIZE = 17f;
    /** itemListBaseFontSize default. L2601-2605 */
    public static final float ITEM_LIST_BASE_FONT_SIZE = 17f;

    public static final float AVATAR_MAX = 60f;            // min(60, floor(baseDisplaySize * 60 / 17))
    public static final float AVATAR_LEFT_EDGE_INSET = 16f; // avatarLeftEdgeInset L2875
    public static final float AVATAR_LEFT_EXTRA = 24f;      // avatarLeftInset = 24 + avatarDiameter L2881
    public static final float CONTENT_X_PADDING = 2f;       // rawContentRect.origin.x = 2 L4477
    public static final float CONTENT_RIGHT_PADDING = 18f;  // rawContentWidth = width - left - right - 18 L4066
    public static final float CONTENT_TOP_MIN = 8f;         // floor(itemListBaseFontSize * 8 / 17) L4477
    public static final float CONTENT_HEIGHT_SUB = 12f + 9f;// itemHeight - 12 - 9 L4477
    public static final float TITLE_SPACING = -1f;          // L4457
    public static final float AUTHOR_SPACING = -3f;         // L4458
    public static final float TITLE_EXTRA_HEIGHT = 1f;      // 8*2 + 1
    public static final float TITLE_HEIGHT_SUB = 21f;       // -21
    public static final float DATE_TOP = 2f;                // dateFrame y = contentRect.y + 2 L5009
    public static final float DATE_HEIGHT = 14f;            // dateFont = regular(14) L2604
    public static final float TITLE_TEXT_OFFSET_X = -1f;    // textNodeFrame x = contentRect.x - 1 L5231
    public static final float TITLE_DATE_SPACING = 6f;      // reserve between title and date (drawn layout)
    public static final float BADGE_GAP = 6f;               // nextBadgeX -= width + 6 L5089
    public static final float BADGE_HEIGHT_RATIO = 20f;     // badgeDiameter = floor(base * 20 / 17) L2896
    public static final float AVATAR_BADGE_RATIO = 22f;     // avatarBadgeDiameter L2897
    public static final float AVATAR_TIMER_BADGE_RATIO = 24f;// avatarTimerBadgeDiameter L2898
    public static final float RIGHT_ACCESSORY_OFFSET = -4f; // floor(-4 * min(1, font/17)) L5085

    // fonts (floor(itemListBaseFontSize * x / 17)) L2601-2605
    public static final float TITLE_FONT_RATIO = 16f;
    public static final float TEXT_FONT_RATIO = 15f;
    public static final float DATE_FONT_RATIO = 14f;
    public static final float BADGE_FONT_RATIO = 12f;
    public static final float AVATAR_BADGE_FONT_RATIO = 16f;

    /** Story ring around the chat-list avatar (AvatarNode story overlay, same geometry as the strip). */
    public static final float STORY_RING_INSET = 8f;        // indicatorFrame = avatarFrame.insetBy(-8) StoryPeerListItemComponent L745
    public static final float STORY_RING_LINE_UNSEEN = 2.33f;// baseLineUnseenWidth L747
    public static final float STORY_RING_LINE_SEEN = 1.33f;  // baseLineSeenWidth L748

    // ---- Stories strip (StoryPeerListItemComponent / StoryPeerListComponent) ----
    public static final float STORY_ITEM_WIDTH = 60f;        // StoryPeerListComponent L1893
    public static final float STORY_ITEM_HEIGHT = 77f;       // L1893
    /** Expanded strip container height = ChatListNavigationBar.storiesScrollHeight (96pt, ChatListNavigationBar.swift L21). */
    public static final float STORY_STRIP_HEIGHT = 96f;
    /** scrollView is placed at y = -4 (L1906) and items are laid out at containerInsets.top = 16 (L1891) -> 12pt. */
    public static final float STORY_ITEM_TOP = 12f;
    public static final float STORY_MAX_CENTERED_SPACING = 100f; // spacing = min(100.0, spacing) L221
    public static final float STORY_ITEM_SPACING = 14f;      // L1894
    public static final float STORY_AVATAR_SIZE = 52f;       // avatarSize 52x52 L726
    public static final float STORY_AVATAR_TOP = 4f;         // avatarFrame y = 4 L740
    public static final float STORY_AVATAR_BG_INSET = 5f;    // avatarBackgroundView insetBy(-3 - 2px) L743
    public static final float STORY_RING_MINIMIZED_LINE = 4.3f; // minimizedLineWidth L750
    public static final float STORY_ADD_BADGE_SIZE = 16f;    // badgeSize 16x16 L791
    public static final float STORY_ADD_BADGE_RIGHT = 1f;    // x = avatarFrame.width - 1 - badgeSize.width L813
    public static final float STORY_ADD_BADGE_BOTTOM = 2f;   // y = avatarFrame.height - 2 - badgeSize.height L813
    public static final float STORY_ADD_BADGE_LINE = 9f;     // lineSize = 9 + pixel L802
    public static final float STORY_TITLE_FONT = 11f;        // Font.regular(11.0) L1040
    public static final float STORY_TITLE_TOP_GAP = 2f;      // y = indicatorFrame.midY + (h * 0.5 + 2) L1095
    public static final float STORY_TITLE_SEEN_ALPHA = 0.5f; // itemPrimaryTextColor.withMultipliedAlpha(0.5) L1040
    public static final float STORY_LIVE_FONT = 10f;         // Font.semibold(10.0) L854
    public static final float STORY_LIVE_PADDING_H = 4f;     // liveBadgeSize width = text + 4*2 L856
    public static final float STORY_LIVE_PADDING_V = 2f;     // height = text + 2*2 L856
    public static final int STORY_LIVE_COLOR = 0xFFFF2D55;   // UIColor(rgb: 0xFF2D55) L863
    public static final float STORY_COLLAPSED_ITEM_WIDTH = 24f;    // collapsedItemWidth L864
    public static final float STORY_COLLAPSED_ITEM_DISTANCE = 14f; // collapsedItemDistance L865
    public static final float STORY_COLLAPSED_CONTAINER = 22f;     // containerSize 22x22 L1525
    public static final float STORY_COLLAPSED_BUTTON_HEIGHT = 44f; // collapsed button 44 L1486
    public static final float STORY_RING_OUTSET = 0.66f;     // StoryPeerListRowLayout.ringOutset
    public static final float STORY_MAXIMUM_SLIVER = 4f;     // StoryPeerListRowLayout.maximumSliverWidth
    public static final float STORY_TITLE_LEADING_MARGIN = 4f;   // StoryPeerListTitleLayout.leadingMargin
    public static final float STORY_TITLE_TRAILING_MARGIN = 4f;  // StoryPeerListTitleLayout.trailingMargin
    public static final float STORY_TITLE_BALANCE_RAMP = 20f;    // StoryPeerListTitleLayout.balanceRamp

    // ---- Header / buttons ----
    public static final float NAV_BUTTON_CONTAINER_HEIGHT = 44f; // NavigationBarComponent L850
    public static final float NAV_BUTTON_CORNER_RADIUS = 22f;    // cornerRadius = height * 0.5 L850
    public static final float HEADER_TITLE_FONT = 17f;           // Font.semibold(17.0) StoryPeerListComponent L1841
    public static final float ROW_TOP_INSET_FIRST_WITH_HEADER = 29f; // insets(firstWithHeader) L4057

    /** Separator thickness: 1.0 / UIScreen.main.scale (ChatListItem.swift L1129). 3x devices -> 0.333pt. */
    public static final float HAIRLINE = 1f / 3f;

    /**
     * iOS UIFont.systemFont(ofSize:).lineHeight for SF Pro. The ratio lineHeight/size is ~1.19336 for the
     * 10-17pt range (17pt -> 20.2871, 16pt -> 19.0938, 15pt -> 17.9004, 14pt -> 16.7070, 12pt -> 14.3203).
     */
    public static float iosLineHeight(float fontSize) {
        return Math.round(fontSize * 1.19336f * 10000f) / 10000f;
    }

    public static float scale(float baseDisplaySize) {
        return baseDisplaySize / BASE_DISPLAY_SIZE;
    }

    public static float titleFontSize(float baseDisplaySize) {
        return (float) Math.floor(scale(baseDisplaySize) * TITLE_FONT_RATIO);
    }

    public static float textFontSize(float baseDisplaySize) {
        return (float) Math.floor(scale(baseDisplaySize) * TEXT_FONT_RATIO);
    }

    public static float dateFontSize(float baseDisplaySize) {
        return (float) Math.floor(scale(baseDisplaySize) * DATE_FONT_RATIO);
    }

    public static float badgeFontSize(float baseDisplaySize) {
        return (float) Math.floor(scale(baseDisplaySize) * BADGE_FONT_RATIO);
    }

    public static float avatarDiameter(float baseDisplaySize) {
        return Math.min(AVATAR_MAX, (float) Math.floor(baseDisplaySize * AVATAR_MAX / 17f));
    }

    public static float badgeDiameter(float baseDisplaySize) {
        return (float) Math.floor(baseDisplaySize * BADGE_HEIGHT_RATIO / 17f);
    }

    public static float avatarBadgeDiameter(float baseDisplaySize) {
        return (float) Math.floor(Math.floor(baseDisplaySize * AVATAR_BADGE_RATIO / 17f));
    }

    public static float avatarTimerBadgeDiameter(float baseDisplaySize) {
        return (float) Math.floor(Math.floor(baseDisplaySize * AVATAR_TIMER_BADGE_RATIO / 17f));
    }

    public static float rightAccessoryVerticalOffset(float baseDisplaySize) {
        return (float) Math.floor(RIGHT_ACCESSORY_OFFSET * Math.min(1f, baseDisplaySize / 17f));
    }

    /**
     * Port of ChatListBadgeNode.asyncLayout badge width (ChatListBadgeNode.swift L96-100):
     * badgeWidth = max(imageWidth, measureWidth + imageWidth / 2.0),
     * where the measured string has its last character replaced with "8" (measureString, L25-32).
     */
    public static float badgeWidth(CharSequence text, float imageWidth, TextMeasurer measurer) {
        if (text == null || text.length() == 0) return imageWidth;
        String measured = measureString(text.toString());
        float w = measurer.measure(measured);
        return Math.max(imageWidth, w + imageWidth / 2f);
    }

    /** Port of ChatListBadgeNode measureString: string.count < 2 ? "8" : drop last char + "8". */
    public static String measureString(String string) {
        if (string.length() < 2) return "8";
        return string.substring(0, string.length() - 1) + "8";
    }

    /** Text measuring abstraction so layout math stays pure Java and unit-testable. */
    public interface TextMeasurer {
        float measure(String text);
    }
}
