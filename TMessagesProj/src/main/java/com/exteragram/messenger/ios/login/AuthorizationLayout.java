package com.exteragram.messenger.ios.login;

import android.graphics.Rect;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Exact 1:1 port of {@code AuthorizationLayout.swift} (Telegram-iOS release-13.5,
 * submodules/AuthorizationUtils/Sources/AuthorizationLayout.swift L6-181).
 *
 * The three-pass weighted spacer solver is preserved verbatim (including the floor() calls,
 * the maxValue clamping pass, and centering within bounds).
 */
public final class AuthorizationLayout {
    private AuthorizationLayout() {}

    public static final class ItemSpacing {
        public final float weight;
        public final float maxValue;

        public ItemSpacing(float weight, float maxValue) {
            this.weight = weight;
            this.maxValue = maxValue;
        }

        /** Converts an iOS pt (dp) spacing weight/maxValue to Android pixels. */
        public static ItemSpacing dp(float valuePt) {
            float px = org.telegram.messenger.AndroidUtilities.dpf2(valuePt);
            return new ItemSpacing(px, px);
        }
    }

    public static final class Item {
        public final View view;
        public final float width;
        public final float height;
        public final ItemSpacing spacingBefore;
        public final ItemSpacing spacingAfter;

        public Item(View view, float width, float height, ItemSpacing spacingBefore, ItemSpacing spacingAfter) {
            this.view = view;
            this.width = width;
            this.height = height;
            this.spacingBefore = spacingBefore;
            this.spacingAfter = spacingAfter;
        }
    }

    private static final class SolvedItem {
        final Item item;
        Float spacingBefore;
        Float spacingAfter;

        SolvedItem(Item item) {
            this.item = item;
        }
    }

    /** authorizationLayoutItemsFit(height:items:) L49-57. */
    public static boolean authorizationLayoutItemsFit(float height, List<Item> items) {
        float minimumHeight = 0.0f;
        for (Item item : items) {
            minimumHeight += item.height;
            minimumHeight += Math.min(item.spacingBefore.weight, item.spacingBefore.maxValue) * 0.5f;
            minimumHeight += Math.min(item.spacingAfter.weight, item.spacingAfter.maxValue) * 0.5f;
        }
        return minimumHeight <= height;
    }

    /** layoutAuthorizationItems(bounds:items:transition:failIfDoesNotFit:) L59-181. */
    public static boolean layoutAuthorizationItems(Rect bounds, List<Item> items, boolean failIfDoesNotFit) {
        float fixedHeight = 0.0f;
        float totalSpacerWeight = 0.0f;
        for (Item item : items) {
            fixedHeight += item.height;
            totalSpacerWeight += item.spacingBefore.weight;
            totalSpacerWeight += item.spacingAfter.weight;
        }

        List<SolvedItem> solvedItems = new ArrayList<>(items.size());
        for (Item item : items) {
            solvedItems.add(new SolvedItem(item));
        }

        if (failIfDoesNotFit && bounds.height() - fixedHeight < 0.0f) {
            return false;
        }

        float remainingSpacersHeight = Math.max(0.0f, bounds.height() - fixedHeight);

        for (int i = 0; i < 3; i++) {
            if (i == 0 || i == 2) {
                while (true) {
                    boolean hasUnsolvedItems = false;
                    for (SolvedItem item : solvedItems) {
                        if (item.spacingBefore == null) {
                            hasUnsolvedItems = true;
                            if (item.item.spacingBefore.maxValue == 0.0f) {
                                item.spacingBefore = 0.0f;
                            } else {
                                item.spacingBefore = (float) Math.floor(item.item.spacingBefore.weight * remainingSpacersHeight / totalSpacerWeight);
                            }
                        }
                        if (item.spacingAfter == null) {
                            hasUnsolvedItems = true;
                            if (item.item.spacingAfter.maxValue == 0.0f) {
                                item.spacingAfter = 0.0f;
                            } else {
                                item.spacingAfter = (float) Math.floor(item.item.spacingAfter.weight * remainingSpacersHeight / totalSpacerWeight);
                            }
                        }
                    }
                    if (!hasUnsolvedItems) {
                        break;
                    }
                }
            } else {
                boolean updated = false;
                for (SolvedItem item : solvedItems) {
                    if (item.item.spacingBefore.maxValue != 0.0f && item.spacingBefore > item.item.spacingBefore.maxValue) {
                        updated = true;
                    }
                    if (item.item.spacingAfter.maxValue != 0.0f && item.spacingAfter > item.item.spacingAfter.maxValue) {
                        updated = true;
                    }
                }
                if (updated) {
                    for (SolvedItem item : solvedItems) {
                        if (item.item.spacingBefore.maxValue != 0.0f) {
                            if (item.spacingBefore > item.item.spacingBefore.maxValue) {
                                item.spacingBefore = item.item.spacingBefore.maxValue;
                            } else {
                                item.spacingBefore = null;
                            }
                        }
                        if (item.item.spacingAfter.maxValue != 0.0f) {
                            if (item.spacingAfter > item.item.spacingAfter.maxValue) {
                                item.spacingAfter = item.item.spacingAfter.maxValue;
                            } else {
                                item.spacingAfter = null;
                            }
                        }
                    }

                    fixedHeight = 0.0f;
                    totalSpacerWeight = 0.0f;
                    for (SolvedItem item : solvedItems) {
                        fixedHeight += item.item.height;
                        if (item.spacingBefore != null) {
                            fixedHeight += item.spacingBefore;
                        } else if (item.item.spacingBefore.maxValue != 0.0f) {
                            totalSpacerWeight += item.item.spacingBefore.weight;
                        }
                        if (item.spacingAfter != null) {
                            fixedHeight += item.spacingAfter;
                        } else if (item.item.spacingAfter.maxValue != 0.0f) {
                            totalSpacerWeight += item.item.spacingAfter.weight;
                        }
                    }
                    remainingSpacersHeight = Math.max(0.0f, bounds.height() - fixedHeight);
                }
            }
        }

        float totalHeight = 0.0f;
        for (SolvedItem item : solvedItems) {
            totalHeight += item.spacingBefore + item.spacingAfter + item.item.height;
        }

        float verticalOrigin = bounds.top + (float) Math.floor((bounds.height() - totalHeight) / 2.0f);
        for (SolvedItem item : solvedItems) {
            verticalOrigin += item.spacingBefore;
            float left = bounds.left + (float) Math.floor((bounds.width() - item.item.width) / 2.0f);
            int x = (int) Math.round(left);
            int y = (int) Math.round(verticalOrigin);
            int w = (int) Math.round(item.item.width);
            int h = (int) Math.round(item.item.height);
            if (item.item.view != null) {
                item.item.view.layout(x, y, x + w, y + h);
            }
            verticalOrigin += item.item.height;
            verticalOrigin += item.spacingAfter;
        }
        return true;
    }
}
