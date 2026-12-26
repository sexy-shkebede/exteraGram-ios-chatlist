package com.exteragram.messenger.ios.chatlist;

/**
 * Pure layout math for one chat row, ported line-by-line from
 * Telegram-iOS release-13.5: submodules/ChatListUI/Sources/Node/ChatListItem.swift
 * (asyncLayout apply block). All values are in iOS points == Android dp, origin at the row's top-left.
 *
 * iOS lines referenced in comments; keep this class free of Android imports so it can be unit-tested on the JVM.
 */
public final class IosChatRowLayout {
    // ---- inputs ----
    public float width = 375f;                 // params.width
    public float baseDisplaySize = IosChatMetrics.BASE_DISPLAY_SIZE;
    public float leftInset = 0f;               // params.leftInset (safe area / editing offset)
    public float rightInset = 0f;              // params.rightInset
    public boolean appearsPinned = false;      // item.appearsPinned
    public boolean nextIsPinned = false;       // nextIsPinned
    public boolean last = false;               // last
    public boolean firstWithHeader = false;    // firstWithHeader (top inset 29)
    public boolean authorShown = false;        // authorLayout.height.isZero == false (group/channel author prefix line)

    // ---- outputs (dp) ----
    public float itemHeight;
    public float topInset;
    public float contentInset;                 // insets.top (L4057)
    public float avatarDiameter;
    public float avatarLeftInset;              // 24 + avatarDiameter (L2881)
    public float titleFontSize, textFontSize, dateFontSize, badgeFontSize, badgeDiameter;
    public float titleLineHeight, textLineHeight, dateLineHeight;
    public final float[] avatarFrame = new float[4];   // x, y, w, h
    public final float[] contentRect = new float[4];   // x, y, w, h
    public final float[] titleFrame = new float[4];    // origin part only (size depends on text)
    public final float[] textFrame = new float[4];     // origin part only
    public final float[] dateFrameY = new float[2];    // y, height (x = contentRect.maxX - dateWidth)
    public float badgeY;
    public float rightAccessoryVerticalOffset;
    public final float[] separatorFrame = new float[4];

    public IosChatRowLayout compute() {
        final float scale = baseDisplaySize / 17f;

        // L2874: avatarDiameter = min(60.0, floor(baseDisplaySize * 60.0 / 17.0))
        avatarDiameter = Math.min(IosChatMetrics.AVATAR_MAX, (float) Math.floor(baseDisplaySize * 60f / 17f));
        // L2872-2883 (standard chat list branch, non-inline, non-community)
        if (leftInset >= 50f && false) { /* unused branch kept out: inline/side list modes are not part of the chat list */ }
        avatarLeftInset = IosChatMetrics.AVATAR_LEFT_EXTRA + avatarDiameter; // 24 + avatarDiameter
        final float leftInsetTotal = leftInset + avatarLeftInset;

        // L2896
        badgeDiameter = (float) Math.floor(baseDisplaySize * 20f / 17f);

        // L2601-2605 fonts
        titleFontSize = (float) Math.floor(scale * 16f);
        textFontSize = (float) Math.floor(scale * 15f);
        dateFontSize = (float) Math.floor(scale * 14f);
        badgeFontSize = (float) Math.floor(scale * 12f);

        // line heights of the SF fonts
        titleLineHeight = IosChatMetrics.iosLineHeight(titleFontSize);
        textLineHeight = IosChatMetrics.iosLineHeight(textFontSize);
        dateLineHeight = IosChatMetrics.iosLineHeight(dateFontSize);

        // L4457-4472:
        // var itemHeight = 8*2 + 1; itemHeight -= 21;
        // itemHeight += titleLayout.size.height;                    // title line height
        // itemHeight += measureLayout.size.height * 3.0;            // measure " " with titleFont => titleLineHeight
        // itemHeight += titleSpacing (-1); itemHeight += authorSpacing (-3);
        itemHeight = 8f * 2f + 1f - 21f + titleLineHeight + titleLineHeight * 3f
                + IosChatMetrics.TITLE_SPACING + IosChatMetrics.AUTHOR_SPACING;

        // L4057: insets(first:last:firstWithHeader:) -> top 29 when firstWithHeader
        topInset = firstWithHeader ? IosChatMetrics.ROW_TOP_INSET_FIRST_WITH_HEADER : 0f;
        contentInset = topInset;

        // L4066: rawContentWidth = params.width - leftInset - params.rightInset - 18.0 - editingOffset
        final float rawContentWidth = width - leftInsetTotal - rightInset - IosChatMetrics.CONTENT_RIGHT_PADDING;

        // L4477: rawContentRect = (2.0, layoutOffset + floor(itemListBaseFontSize * 8 / 17), rawContentWidth, itemHeight - 12 - 9)
        final float contentX = leftInsetTotal + IosChatMetrics.CONTENT_X_PADDING;
        final float contentY = (float) Math.floor(baseDisplaySize * 8f / 17f);
        final float contentW = rawContentWidth;
        final float contentH = itemHeight - IosChatMetrics.CONTENT_HEIGHT_SUB;
        contentRect[0] = contentX; contentRect[1] = contentY; contentRect[2] = contentW; contentRect[3] = contentH;

        // L4642: avatarFrame = (leftInset - avatarLeftInset + editingOffset + avatarLeftEdgeInset, floor((itemHeight - avatarDiameter) / 2), avatarDiameter, avatarDiameter)
        avatarFrame[0] = leftInset + IosChatMetrics.AVATAR_LEFT_EDGE_INSET;
        avatarFrame[1] = (float) Math.floor((itemHeight - avatarDiameter) / 2f);
        avatarFrame[2] = avatarDiameter;
        avatarFrame[3] = avatarDiameter;

        // L5226: titleFrame = (contentRect.origin.x + titleOffset, contentRect.origin.y + UIScreenPixel, titleLayout.size)
        titleFrame[0] = contentX;
        titleFrame[1] = contentY + IosChatMetrics.HAIRLINE;

        // L5231: textNodeFrame = (contentRect.origin.x - 1.0,
        //     contentRect.minY + titleLayout.size.height - 2.0 + (authorLayout.height.isZero ? 0 : authorLayout.height - 3.0), ...)
        textFrame[0] = contentX + IosChatMetrics.TITLE_TEXT_OFFSET_X;
        textFrame[1] = contentY + titleLineHeight - 2f + (authorShown ? (textLineHeight - 3f) : 0f);

        // L5009: dateFrame = (contentRect.maxX - dateLayout.size.width, contentRect.origin.y + 2.0, ...)
        dateFrameY[0] = contentY + IosChatMetrics.DATE_TOP;
        dateFrameY[1] = dateLineHeight;

        // L5085: rightAccessoryVerticalOffset = floor(-4.0 * min(1.0, itemListBaseFontSize / 17.0))
        rightAccessoryVerticalOffset = (float) Math.floor(-4f * Math.min(1f, baseDisplaySize / 17f));
        // L5086: badgeFrame.y = contentRect.maxY - badgeLayout.height + rightAccessoryVerticalOffset
        badgeY = contentY + contentH - badgeDiameter + rightAccessoryVerticalOffset;

        // L5907-5932 separator
        final float sepHeight = IosChatMetrics.HAIRLINE;
        final float contentRightSeparatorInset = rightInset + 16f;
        final float fullWidthRightSeparatorInset = rightInset == 0f ? 0f : contentRightSeparatorInset;
        final float leftSeparatorInset;
        final float rightSeparatorInset;
        if ((!nextIsPinned && appearsPinned) || last) {
            leftSeparatorInset = leftInset;
            rightSeparatorInset = fullWidthRightSeparatorInset;
        } else {
            leftSeparatorInset = leftInsetTotal + IosChatMetrics.CONTENT_X_PADDING;
            rightSeparatorInset = contentRightSeparatorInset;
        }
        separatorFrame[0] = leftSeparatorInset;
        separatorFrame[1] = itemHeight - sepHeight;
        separatorFrame[2] = width - leftSeparatorInset - rightSeparatorInset;
        separatorFrame[3] = sepHeight;
        return this;
    }

    /** Row height formula only (L4457-4472), for RecyclerView/ListView measurement before text is known. */
    public static float itemHeightFor(float baseDisplaySize) {
        float titleFont = (float) Math.floor((baseDisplaySize / 17f) * 16f);
        float lh = IosChatMetrics.iosLineHeight(titleFont);
        return 8f * 2f + 1f - 21f + lh + lh * 3f - 4f;
    }

    /** Convenience: x where the date starts when its measured width is known (L5009). */
    public float dateX(float dateWidth) {
        return contentRect[0] + contentRect[2] - dateWidth;
    }

    /** Convenience: x where a right accessory (badge / pin) starts when its width is known (L5086-5116). */
    public float accessoryX(float accessoryWidth, float cumulativeSpacing) {
        return contentRect[0] + contentRect[2] - cumulativeSpacing - accessoryWidth;
    }
}
