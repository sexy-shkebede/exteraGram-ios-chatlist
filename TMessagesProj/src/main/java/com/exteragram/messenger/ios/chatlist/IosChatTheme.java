package com.exteragram.messenger.ios.chatlist;

/**
 * Port of iOS 13.5 {@code PresentationThemeChatList} + the parts of {@code PresentationThemeList}
 * that the chat list reads.
 *
 * Source (Telegram-iOS release-13.5):
 *   submodules/TelegramPresentationData/Sources/PresentationTheme.swift            (PresentationThemeChatList, L578-680)
 *   submodules/TelegramPresentationData/Sources/DefaultDayPresentationTheme.swift  (chatList block L539-600, list L472+)
 *   submodules/TelegramPresentationData/Sources/DefaultDarkPresentationTheme.swift (chatList block, list)
 *   submodules/TelegramPresentationData/Sources/DefaultDayPresentationTheme.swift  (customizeDefaultDayTheme accent L122-127)
 *
 * Field names are kept identical to the Swift struct so the mapping stays 1:1.
 */
public final class IosChatTheme {
    public static final int DEFAULT_DAY_ACCENT = 0xFF0088FF;

    // --- PresentationThemeChatList ---
    public final int backgroundColor;
    public final int itemSeparatorColor;
    public final int itemBackgroundColor;
    public final int pinnedItemBackgroundColor;
    public final int itemHighlightedBackgroundColor;
    public final int pinnedItemHighlightedBackgroundColor;
    public final int itemSelectedBackgroundColor;
    public final int titleColor;
    public final int secretTitleColor;
    public final int dateTextColor;
    public final int authorNameColor;
    public final int messageTextColor;
    public final int messageHighlightedTextColor;
    public final int messageDraftTextColor;
    public final int checkmarkColor;
    public final int pendingIndicatorColor;
    public final int failedFillColor;
    public final int failedForegroundColor;
    public final int muteIconColor;
    public final int unreadBadgeActiveBackgroundColor;
    public final int unreadBadgeActiveTextColor;
    public final int unreadBadgeInactiveBackgroundColor;
    public final int unreadBadgeInactiveTextColor;
    public final int reactionBadgeActiveBackgroundColor;
    public final int pinnedBadgeColor;
    public final int pinnedSearchBarColor;
    public final int regularSearchBarColor;
    public final int sectionHeaderFillColor;
    public final int sectionHeaderTextColor;
    public final int verifiedIconFillColor;
    public final int verifiedIconForegroundColor;
    public final int secretIconColor;
    public final int pinnedArchiveAvatarTopColor;
    public final int pinnedArchiveAvatarBottomColor;
    public final int pinnedArchiveAvatarForegroundColor;
    public final int unpinnedArchiveAvatarTopColor;
    public final int unpinnedArchiveAvatarBottomColor;
    public final int unpinnedArchiveAvatarForegroundColor;
    public final int onlineDotColor;
    public final int storyUnseenTopColor;
    public final int storyUnseenBottomColor;
    public final int storyUnseenPrivateTopColor;
    public final int storyUnseenPrivateBottomColor;
    public final int storySeenTopColor;
    public final int storySeenBottomColor;

    // --- PresentationThemeList (what chat list rows and the stories strip read) ---
    public final int itemPrimaryTextColor;
    public final int itemSecondaryTextColor;
    public final int itemAccentColor;
    public final int itemCheckFillColor;
    public final int itemCheckForegroundColor;
    public final int mediaPlaceholderColor;
    public final int navigationBarOpaqueBackgroundColor;

    /** Whether the base theme is the light "Day" one (day == true in customizeDefaultDayTheme). */
    public final boolean day;
    public final boolean dark;

    private IosChatTheme(Builder b) {
        backgroundColor = b.backgroundColor;
        itemSeparatorColor = b.itemSeparatorColor;
        itemBackgroundColor = b.itemBackgroundColor;
        pinnedItemBackgroundColor = b.pinnedItemBackgroundColor;
        itemHighlightedBackgroundColor = b.itemHighlightedBackgroundColor;
        pinnedItemHighlightedBackgroundColor = b.pinnedItemHighlightedBackgroundColor;
        itemSelectedBackgroundColor = b.itemSelectedBackgroundColor;
        titleColor = b.titleColor;
        secretTitleColor = b.secretTitleColor;
        dateTextColor = b.dateTextColor;
        authorNameColor = b.authorNameColor;
        messageTextColor = b.messageTextColor;
        messageHighlightedTextColor = b.messageHighlightedTextColor;
        messageDraftTextColor = b.messageDraftTextColor;
        checkmarkColor = b.checkmarkColor;
        pendingIndicatorColor = b.pendingIndicatorColor;
        failedFillColor = b.failedFillColor;
        failedForegroundColor = b.failedForegroundColor;
        muteIconColor = b.muteIconColor;
        unreadBadgeActiveBackgroundColor = b.unreadBadgeActiveBackgroundColor;
        unreadBadgeActiveTextColor = b.unreadBadgeActiveTextColor;
        unreadBadgeInactiveBackgroundColor = b.unreadBadgeInactiveBackgroundColor;
        unreadBadgeInactiveTextColor = b.unreadBadgeInactiveTextColor;
        reactionBadgeActiveBackgroundColor = b.reactionBadgeActiveBackgroundColor;
        pinnedBadgeColor = b.pinnedBadgeColor;
        pinnedSearchBarColor = b.pinnedSearchBarColor;
        regularSearchBarColor = b.regularSearchBarColor;
        sectionHeaderFillColor = b.sectionHeaderFillColor;
        sectionHeaderTextColor = b.sectionHeaderTextColor;
        verifiedIconFillColor = b.verifiedIconFillColor;
        verifiedIconForegroundColor = b.verifiedIconForegroundColor;
        secretIconColor = b.secretIconColor;
        pinnedArchiveAvatarTopColor = b.pinnedArchiveAvatarTopColor;
        pinnedArchiveAvatarBottomColor = b.pinnedArchiveAvatarBottomColor;
        pinnedArchiveAvatarForegroundColor = b.pinnedArchiveAvatarForegroundColor;
        unpinnedArchiveAvatarTopColor = b.unpinnedArchiveAvatarTopColor;
        unpinnedArchiveAvatarBottomColor = b.unpinnedArchiveAvatarBottomColor;
        unpinnedArchiveAvatarForegroundColor = b.unpinnedArchiveAvatarForegroundColor;
        onlineDotColor = b.onlineDotColor;
        storyUnseenTopColor = b.storyUnseenTopColor;
        storyUnseenBottomColor = b.storyUnseenBottomColor;
        storyUnseenPrivateTopColor = b.storyUnseenPrivateTopColor;
        storyUnseenPrivateBottomColor = b.storyUnseenPrivateBottomColor;
        storySeenTopColor = b.storySeenTopColor;
        storySeenBottomColor = b.storySeenBottomColor;
        itemPrimaryTextColor = b.itemPrimaryTextColor;
        itemSecondaryTextColor = b.itemSecondaryTextColor;
        itemAccentColor = b.itemAccentColor;
        itemCheckFillColor = b.itemCheckFillColor;
        itemCheckForegroundColor = b.itemCheckForegroundColor;
        mediaPlaceholderColor = b.mediaPlaceholderColor;
        navigationBarOpaqueBackgroundColor = b.navigationBarOpaqueBackgroundColor;
        day = b.day;
        dark = b.dark;
    }

    /**
     * Port of {@code customizeDefaultDayTheme} / {@code customizeDefaultDarkPresentationTheme} accent block
     * (DefaultDayPresentationTheme.swift L122-127):
     *   checkmarkColor = day ? accent : nil
     *   unreadBadgeActiveBackgroundColor = accent
     *   verifiedIconFillColor = day ? accent : nil
     * plus list.itemAccentColor and itemCheckColors.fillColor, which the same block sets.
     */
    public IosChatTheme withAccent(int accent) {
        Builder b = new Builder();
        b.copyFrom(this);
        b.checkmarkColor = day ? accent : checkmarkColor;
        b.unreadBadgeActiveBackgroundColor = accent;
        b.verifiedIconFillColor = day ? accent : verifiedIconFillColor;
        b.itemAccentColor = accent;
        b.itemCheckFillColor = accent;
        return new IosChatTheme(b);
    }

    /** DefaultDayPresentationTheme "Day" (blue accent 0x0088ff). */
    public static IosChatTheme day() {
        return DAY;
    }

    /** DefaultDarkPresentationTheme "Night". */
    public static IosChatTheme dark() {
        return DARK;
    }

    public static IosChatTheme of(boolean dark) {
        return dark ? DARK : DAY;
    }

    private static final IosChatTheme DAY;
    private static final IosChatTheme DARK;

    static {
        Builder b = new Builder();
        b.day = true;
        b.dark = false;
        b.backgroundColor = 0xFFFFFFFF;
        b.itemSeparatorColor = 0xFFC8C7CC;
        b.itemBackgroundColor = 0xFFFFFFFF;
        b.pinnedItemBackgroundColor = 0xFFF7F7F7;
        b.itemHighlightedBackgroundColor = 0xFFE5E5EA;
        b.pinnedItemHighlightedBackgroundColor = 0xFFE5E5EA;
        b.itemSelectedBackgroundColor = 0xFFE9F0FA;
        b.titleColor = 0xFF000000;
        b.secretTitleColor = 0xFF00B12C;
        b.dateTextColor = 0xFF8E8E93;
        b.authorNameColor = 0xFF000000;
        b.messageTextColor = 0xFF8E8E93;
        b.messageHighlightedTextColor = 0xFF000000;
        b.messageDraftTextColor = 0xFFDD4B39;
        b.checkmarkColor = DEFAULT_DAY_ACCENT;
        b.pendingIndicatorColor = 0xFF8E8E93;
        b.failedFillColor = 0xFFFF3B30;
        b.failedForegroundColor = 0xFFFFFFFF;
        b.muteIconColor = 0xFFA7A7AD;
        b.unreadBadgeActiveBackgroundColor = DEFAULT_DAY_ACCENT;
        b.unreadBadgeActiveTextColor = 0xFFFFFFFF;
        b.unreadBadgeInactiveBackgroundColor = 0xFFB6B6BB;
        b.unreadBadgeInactiveTextColor = 0xFFFFFFFF;
        b.reactionBadgeActiveBackgroundColor = 0xFFFF2D55;
        b.pinnedBadgeColor = 0xFFB6B6BB;
        b.pinnedSearchBarColor = 0xFFE5E5E5;
        b.regularSearchBarColor = 0xFFE9E9E9;
        b.sectionHeaderFillColor = 0xFFFFFFFF;
        b.sectionHeaderTextColor = 0xFF6D6D72;
        b.verifiedIconFillColor = DEFAULT_DAY_ACCENT;
        b.verifiedIconForegroundColor = 0xFFFFFFFF;
        b.secretIconColor = 0xFF00B12C;
        b.pinnedArchiveAvatarTopColor = 0xFF72D5FD;
        b.pinnedArchiveAvatarBottomColor = 0xFF2A9EF1;
        b.pinnedArchiveAvatarForegroundColor = 0xFFFFFFFF;
        b.unpinnedArchiveAvatarTopColor = 0xFFDEDEE5;
        b.unpinnedArchiveAvatarBottomColor = 0xFFC5C6CC;
        b.unpinnedArchiveAvatarForegroundColor = 0xFFFFFFFF;
        b.onlineDotColor = 0xFF4CC91F;
        b.storyUnseenTopColor = 0xFF34C76F;
        b.storyUnseenBottomColor = 0xFF3DA1FD;
        b.storyUnseenPrivateTopColor = 0xFF7CD636;
        b.storyUnseenPrivateBottomColor = 0xFF26B470;
        b.storySeenTopColor = 0xFFD8D8E1;
        b.storySeenBottomColor = 0xFFD8D8E1;
        b.itemPrimaryTextColor = 0xFF000000;
        b.itemSecondaryTextColor = 0xFF8E8E93;
        b.itemAccentColor = DEFAULT_DAY_ACCENT;
        b.itemCheckFillColor = DEFAULT_DAY_ACCENT;
        b.itemCheckForegroundColor = 0xFFFFFFFF;
        b.mediaPlaceholderColor = 0xFFEFEFF4;
        b.navigationBarOpaqueBackgroundColor = 0xFFFFFFFF;
        DAY = new IosChatTheme(b);

        b = new Builder();
        b.day = false;
        b.dark = true;
        b.backgroundColor = 0xFF000000;
        b.itemSeparatorColor = 0x8C545458; // 0x545458 @ 0.55 alpha
        b.itemBackgroundColor = 0xFF000000;
        b.pinnedItemBackgroundColor = 0xFF1C1C1D;
        b.itemHighlightedBackgroundColor = 0xFF121212;
        b.pinnedItemHighlightedBackgroundColor = 0xFF2B2B2C;
        b.itemSelectedBackgroundColor = 0xFF191919;
        b.titleColor = 0xFFFFFFFF;
        b.secretTitleColor = 0xFF00B12C;
        b.dateTextColor = 0xFF8D8E93;
        b.authorNameColor = 0xFFFFFFFF;
        b.messageTextColor = 0xFF8D8E93;
        b.messageHighlightedTextColor = 0xFFFFFFFF;
        b.messageDraftTextColor = 0xFFDD4B39;
        b.checkmarkColor = 0xFFFFFFFF;
        b.pendingIndicatorColor = 0xFFFFFFFF;
        b.failedFillColor = 0xFFEB5545;
        b.failedForegroundColor = 0xFFFFFFFF;
        b.muteIconColor = 0xFF8D8E93;
        b.unreadBadgeActiveBackgroundColor = 0xFFFFFFFF;
        b.unreadBadgeActiveTextColor = 0xFF000000;
        b.unreadBadgeInactiveBackgroundColor = 0xFF666666;
        b.unreadBadgeInactiveTextColor = 0xFF000000;
        b.reactionBadgeActiveBackgroundColor = 0xFFFF2D55;
        b.pinnedBadgeColor = 0xFF767677;
        b.pinnedSearchBarColor = 0xFF272728;
        b.regularSearchBarColor = 0xFF272728;
        b.sectionHeaderFillColor = 0xFF000000;
        b.sectionHeaderTextColor = 0xFF8D8E93;
        b.verifiedIconFillColor = 0xFFFFFFFF;
        b.verifiedIconForegroundColor = 0xFF000000;
        b.secretIconColor = 0xFF00B12C;
        b.pinnedArchiveAvatarTopColor = 0xFF72D5FD;
        b.pinnedArchiveAvatarBottomColor = 0xFF2A9EF1;
        b.pinnedArchiveAvatarForegroundColor = 0xFFFFFFFF;
        b.unpinnedArchiveAvatarTopColor = 0xFF666666;
        b.unpinnedArchiveAvatarBottomColor = 0xFF666666;
        b.unpinnedArchiveAvatarForegroundColor = 0xFF000000;
        b.onlineDotColor = 0xFF4CC91F;
        b.storyUnseenTopColor = 0xFF34C76F;
        b.storyUnseenBottomColor = 0xFF3DA1FD;
        b.storyUnseenPrivateTopColor = 0xFF7CD636;
        b.storyUnseenPrivateBottomColor = 0xFF26B470;
        b.storySeenTopColor = 0xFF48484A;
        b.storySeenBottomColor = 0xFF48484A;
        b.itemPrimaryTextColor = 0xFFFFFFFF;
        b.itemSecondaryTextColor = 0xFF98989E;
        b.itemAccentColor = 0xFFFFFFFF;
        b.itemCheckFillColor = 0xFFFFFFFF;
        b.itemCheckForegroundColor = 0xFF000000;
        b.mediaPlaceholderColor = 0xFF333334; // white.mixedWith(0x1c1c1d, alpha: 0.9)
        b.navigationBarOpaqueBackgroundColor = 0xFF000000;
        DARK = new IosChatTheme(b);
    }

    private static final class Builder {
        boolean day, dark;
        int backgroundColor, itemSeparatorColor, itemBackgroundColor, pinnedItemBackgroundColor,
                itemHighlightedBackgroundColor, pinnedItemHighlightedBackgroundColor, itemSelectedBackgroundColor,
                titleColor, secretTitleColor, dateTextColor, authorNameColor, messageTextColor,
                messageHighlightedTextColor, messageDraftTextColor, checkmarkColor, pendingIndicatorColor,
                failedFillColor, failedForegroundColor, muteIconColor, unreadBadgeActiveBackgroundColor,
                unreadBadgeActiveTextColor, unreadBadgeInactiveBackgroundColor, unreadBadgeInactiveTextColor,
                reactionBadgeActiveBackgroundColor, pinnedBadgeColor, pinnedSearchBarColor, regularSearchBarColor,
                sectionHeaderFillColor, sectionHeaderTextColor, verifiedIconFillColor, verifiedIconForegroundColor,
                secretIconColor, pinnedArchiveAvatarTopColor, pinnedArchiveAvatarBottomColor,
                pinnedArchiveAvatarForegroundColor, unpinnedArchiveAvatarTopColor, unpinnedArchiveAvatarBottomColor,
                unpinnedArchiveAvatarForegroundColor, onlineDotColor, storyUnseenTopColor, storyUnseenBottomColor,
                storyUnseenPrivateTopColor, storyUnseenPrivateBottomColor, storySeenTopColor, storySeenBottomColor,
                itemPrimaryTextColor, itemSecondaryTextColor, itemAccentColor, itemCheckFillColor,
                itemCheckForegroundColor, mediaPlaceholderColor, navigationBarOpaqueBackgroundColor;

        void copyFrom(IosChatTheme t) {
            day = t.day; dark = t.dark;
            backgroundColor = t.backgroundColor; itemSeparatorColor = t.itemSeparatorColor;
            itemBackgroundColor = t.itemBackgroundColor; pinnedItemBackgroundColor = t.pinnedItemBackgroundColor;
            itemHighlightedBackgroundColor = t.itemHighlightedBackgroundColor;
            pinnedItemHighlightedBackgroundColor = t.pinnedItemHighlightedBackgroundColor;
            itemSelectedBackgroundColor = t.itemSelectedBackgroundColor; titleColor = t.titleColor;
            secretTitleColor = t.secretTitleColor; dateTextColor = t.dateTextColor;
            authorNameColor = t.authorNameColor; messageTextColor = t.messageTextColor;
            messageHighlightedTextColor = t.messageHighlightedTextColor; messageDraftTextColor = t.messageDraftTextColor;
            checkmarkColor = t.checkmarkColor; pendingIndicatorColor = t.pendingIndicatorColor;
            failedFillColor = t.failedFillColor; failedForegroundColor = t.failedForegroundColor;
            muteIconColor = t.muteIconColor; unreadBadgeActiveBackgroundColor = t.unreadBadgeActiveBackgroundColor;
            unreadBadgeActiveTextColor = t.unreadBadgeActiveTextColor;
            unreadBadgeInactiveBackgroundColor = t.unreadBadgeInactiveBackgroundColor;
            unreadBadgeInactiveTextColor = t.unreadBadgeInactiveTextColor;
            reactionBadgeActiveBackgroundColor = t.reactionBadgeActiveBackgroundColor;
            pinnedBadgeColor = t.pinnedBadgeColor; pinnedSearchBarColor = t.pinnedSearchBarColor;
            regularSearchBarColor = t.regularSearchBarColor; sectionHeaderFillColor = t.sectionHeaderFillColor;
            sectionHeaderTextColor = t.sectionHeaderTextColor; verifiedIconFillColor = t.verifiedIconFillColor;
            verifiedIconForegroundColor = t.verifiedIconForegroundColor; secretIconColor = t.secretIconColor;
            pinnedArchiveAvatarTopColor = t.pinnedArchiveAvatarTopColor;
            pinnedArchiveAvatarBottomColor = t.pinnedArchiveAvatarBottomColor;
            pinnedArchiveAvatarForegroundColor = t.pinnedArchiveAvatarForegroundColor;
            unpinnedArchiveAvatarTopColor = t.unpinnedArchiveAvatarTopColor;
            unpinnedArchiveAvatarBottomColor = t.unpinnedArchiveAvatarBottomColor;
            unpinnedArchiveAvatarForegroundColor = t.unpinnedArchiveAvatarForegroundColor;
            onlineDotColor = t.onlineDotColor; storyUnseenTopColor = t.storyUnseenTopColor;
            storyUnseenBottomColor = t.storyUnseenBottomColor;
            storyUnseenPrivateTopColor = t.storyUnseenPrivateTopColor;
            storyUnseenPrivateBottomColor = t.storyUnseenPrivateBottomColor;
            storySeenTopColor = t.storySeenTopColor; storySeenBottomColor = t.storySeenBottomColor;
            itemPrimaryTextColor = t.itemPrimaryTextColor; itemSecondaryTextColor = t.itemSecondaryTextColor;
            itemAccentColor = t.itemAccentColor; itemCheckFillColor = t.itemCheckFillColor;
            itemCheckForegroundColor = t.itemCheckForegroundColor; mediaPlaceholderColor = t.mediaPlaceholderColor;
            navigationBarOpaqueBackgroundColor = t.navigationBarOpaqueBackgroundColor;
        }
    }
}
