package com.exteragram.messenger.ios.login;

/**
 * Port of {@code authorizationContentBand(layout:)} / {@code authorizationBottomBand(layout:)}
 * (Telegram-iOS release-13.5, submodules/AuthorizationUtils/Sources/AuthorizationContentBand.swift).
 *
 * With equal side insets (every device except iPhone Duo beside a side strip, which does not
 * exist on Android) both functions return full width; the content column is capped at 430 pt.
 */
public final class AuthorizationContentBand {
    public static final float CONTENT_COLUMN_WIDTH = 430.0f;

    private AuthorizationContentBand() {}

    public static final class Band {
        public final float minX;
        public final float width;

        public Band(float minX, float width) {
            this.minX = minX;
            this.width = width;
        }
    }

    public static Band contentBand(float width) {
        return new Band(0.0f, width);
    }

    public static Band bottomBand(float width) {
        return new Band(0.0f, width);
    }
}
