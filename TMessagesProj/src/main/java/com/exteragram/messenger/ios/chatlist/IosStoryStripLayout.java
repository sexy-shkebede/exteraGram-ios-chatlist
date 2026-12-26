package com.exteragram.messenger.ios.chatlist;

/**
 * Pure layout math for the chat list stories strip and the collapsed header avatars.
 * Ported 1:1 from Telegram-iOS release-13.5:
 *   submodules/TelegramUI/Components/Stories/StoryPeerListComponent/Sources/StoryPeerListRowLayout.swift
 *   submodules/TelegramUI/Components/Stories/StoryPeerListComponent/Sources/StoryPeerListTitleLayout.swift
 *   submodules/TelegramUI/Components/Stories/StoryPeerListComponent/Sources/StoryPeerListComponent.swift (L1893-1894)
 */
public final class IosStoryStripLayout {
    private IosStoryStripLayout() {}

    /**
     * StoryPeerListRowLayout.itemSpacing(containerWidth:leadingInset:itemWidth:baseSpacing:itemCount:)
     * (StoryPeerListRowLayout.swift L16-34): grows the spacing only when the edge cuts a sliver of a ring
     * (0 < peek <= 4pt) and at least two avatars are visible.
     */
    public static float itemSpacing(float containerWidth, float leadingInset, float itemWidth, float baseSpacing, int itemCount) {
        final float pitch = itemWidth + baseSpacing;
        int cutIndex = 0;
        while (leadingInset + cutIndex * pitch + itemWidth <= containerWidth) {
            cutIndex++;
        }
        if (cutIndex < 2 || cutIndex >= itemCount) {
            return baseSpacing;
        }
        final float visibleItemWidth = containerWidth - (leadingInset + cutIndex * pitch);
        final float peekWidth = visibleItemWidth + IosChatMetrics.STORY_RING_OUTSET;
        if (peekWidth <= 0f || peekWidth >= IosChatMetrics.STORY_MAXIMUM_SLIVER) {
            return baseSpacing;
        }
        final float previousVisibleWidth = visibleItemWidth + pitch;
        return baseSpacing + (float) Math.floor((previousVisibleWidth - itemWidth * 0.5f) / (cutIndex - 1));
    }

    /**
     * StoryPeerListTitleLayout.collapsedAvatarCount(itemCount:availableWidth:itemWidth:itemDistance:)
     * (StoryPeerListTitleLayout.swift L47-49).
     */
    public static int collapsedAvatarCount(int itemCount, float availableWidth, float itemWidth, float itemDistance) {
        return Math.min(Math.max(0, itemCount), 1 + (int) Math.floor(Math.max(0f, availableWidth - itemWidth) / itemDistance));
    }

    /**
     * StoryPeerListTitleLayout.contentOrigin(naturalOrigin:contentWidth:minX:maxX:) (L29-38): centered while clear of
     * both sides, balanced between them when not, smoothstep on the 20pt ramp between.
     */
    public static float contentOrigin(float naturalOrigin, float contentWidth, float minX, float maxX) {
        final float lowerBound = minX + IosChatMetrics.STORY_TITLE_LEADING_MARGIN;
        final float upperBound = maxX - IosChatMetrics.STORY_TITLE_TRAILING_MARGIN;
        final float centred = naturalOrigin;
        final float balanced = (lowerBound + upperBound - contentWidth) * 0.5f;
        final float closestGap = Math.min(centred - lowerBound, upperBound - (centred + contentWidth));
        final float x = Math.max(0f, Math.min(1f, 1f - closestGap / IosChatMetrics.STORY_TITLE_BALANCE_RAMP));
        final float fraction = x * x * (3f - 2f * x);
        return centred + (balanced - centred) * fraction;
    }

    /** StoryPeerListTitleLayout.contentOrigin(containerWidth:contentWidth:minX:maxX:) (L23-25). */
    public static float titleContentOrigin(float containerWidth, float contentWidth, float minX, float maxX) {
        return contentOrigin((containerWidth - contentWidth) * 0.5f, contentWidth, minX, maxX);
    }

    /** StoryPeerListTitleLayout.expandedTitleOrigin (L41-43). */
    public static float expandedTitleOrigin(float containerWidth, float titleWidth, float minX, float maxX) {
        return titleContentOrigin(containerWidth, titleWidth, minX, maxX);
    }

    /** StoryPeerListTitleLayout.showsTitleText (L52-54). */
    public static boolean showsTitleText(float contentWidth, float minX, float maxX) {
        return contentWidth <= availableContentWidth(minX, maxX);
    }

    /** StoryPeerListTitleLayout.availableContentWidth (L58-60). */
    public static float availableContentWidth(float minX, float maxX) {
        return Math.max(0f, maxX - IosChatMetrics.STORY_TITLE_TRAILING_MARGIN - (minX + IosChatMetrics.STORY_TITLE_LEADING_MARGIN));
    }

    /**
     * Port of {@code StoryPeerListComponent.ItemLayout.init} (StoryPeerListComponent.swift L185-209): the row scrolls
     * only when its content at the base spacing is at least as wide as the container; in that case the spacing is
     * passed through {@link #itemSpacing}; otherwise the designed 14pt spacing stays.
     */
    public static float resolvedSpacing(float containerWidth, float leftInset, float rightInset, int itemCount, float baseSpacing) {
        final float left = leftInset - 4f;
        final float right = rightInset - 4f;
        final float baseContentWidth = left + right + itemCount * IosChatMetrics.STORY_ITEM_WIDTH
                + Math.max(0, itemCount - 1) * baseSpacing;
        if (itemCount > 1 && baseContentWidth >= containerWidth) {
            return itemSpacing(containerWidth, left, IosChatMetrics.STORY_ITEM_WIDTH, baseSpacing, itemCount);
        }
        return baseSpacing;
    }

    /** ItemLayout.contentSize.width (StoryPeerListComponent.swift L207). */
    public static float expandedContentWidth(float leftInset, float rightInset, int itemCount, float resolvedSpacing) {
        return (leftInset - 4f) + (rightInset - 4f) + itemCount * IosChatMetrics.STORY_ITEM_WIDTH
                + Math.max(0, itemCount - 1) * resolvedSpacing;
    }

    /**
     * ItemLayout of the expanded strip (StoryPeerListComponent.swift L185-231):
     * containerInsets = (top: 16, left: leftInset - 4, bottom: 0, right: rightInset - 4),
     * itemSize = 60x77, itemSpacing = 14 (see {@link #resolvedSpacing}).
     *
     * frame(at:):
     *  - itemCount <= 1: centred in the usable width, floored;
     *  - content narrower than the container: spacing = min(100, floor((usableWidth - 60*count) / (count + 1))),
     *    the block is centred;
     *  - otherwise: left + index * (60 + spacing).
     * Fills {@code outSpacing[0]} with the resolved spacing and {@code outSpacing[1]} with the content width.
     */
    public static float[] expandedItemXs(float containerWidth, float leftInset, float rightInset, int itemCount, float[] outSpacing) {
        final float left = leftInset - 4f;
        final float right = rightInset - 4f;
        final float spacing = resolvedSpacing(containerWidth, leftInset, rightInset, itemCount, IosChatMetrics.STORY_ITEM_SPACING);
        final float contentWidth = expandedContentWidth(leftInset, rightInset, itemCount, spacing);
        if (outSpacing != null && outSpacing.length > 0) outSpacing[0] = spacing;
        if (outSpacing != null && outSpacing.length > 1) outSpacing[1] = contentWidth;
        final float itemWidth = IosChatMetrics.STORY_ITEM_WIDTH;
        float[] xs = new float[Math.max(0, itemCount)];
        if (itemCount <= 0) return xs;
        if (itemCount == 1) {
            xs[0] = left + (float) Math.floor((containerWidth - left - right - itemWidth) * 0.5f);
            return xs;
        }
        if (contentWidth < containerWidth) {
            final float usableWidth = containerWidth - left - right;
            final float usableSpacingWidth = usableWidth - itemWidth * itemCount;
            float s = (float) Math.floor(usableSpacingWidth / (itemCount + 1));
            s = Math.min(IosChatMetrics.STORY_MAX_CENTERED_SPACING, s);
            final float centeredContentWidth = itemWidth * itemCount + s * Math.max(0, itemCount - 1);
            final float start = (float) Math.floor((containerWidth - centeredContentWidth) * 0.5f);
            for (int i = 0; i < itemCount; i++) {
                xs[i] = start + (itemWidth + s) * i;
            }
        } else {
            final float pitch = itemWidth + spacing;
            for (int i = 0; i < itemCount; i++) {
                xs[i] = left + pitch * i;
            }
        }
        return xs;
    }

    /** Collapsed header avatars: x positions of the first {@code count} items, width 24, distance 14 (L864-865, L1079). */
    public static float[] collapsedItemXs(float collapsedContentOrigin, int count) {
        float[] xs = new float[Math.max(0, count)];
        for (int i = 0; i < count; i++) {
            xs[i] = collapsedContentOrigin + i * IosChatMetrics.STORY_COLLAPSED_ITEM_DISTANCE;
        }
        return xs;
    }
}
