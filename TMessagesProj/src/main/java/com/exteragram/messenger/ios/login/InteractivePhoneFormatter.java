package com.exteragram.messenger.ios.login;

import org.telegram.PhoneFormat.CallingCodeInfo;
import org.telegram.PhoneFormat.PhoneFormat;

/**
 * Exact port of {@code InteractivePhoneFormatter} (Telegram-iOS release-13.5,
 * submodules/PhoneNumberFormat/Sources/InteractivePhoneFormatter.swift L1-20).
 *
 * iOS uses {@code NBAsYouTypeFormatter(regionCode: "US")}; Android Telegram ships the
 * equivalent libphonenumber-derived {@link PhoneFormat} metadata (PhoneFormats.dat).
 * {@code formatter.clear()} is a new instance per update; {@code inputString(text)} maps
 * to {@link PhoneFormat#format(String)} with the calling-code prefix extracted from
 * {@link PhoneFormat#findCallingCodeInfo(String)}.
 */
public final class InteractivePhoneFormatter {
    public static final class Result {
        /** NBAsYouTypeFormatter.regionPrefix, with the +383 special case. */
        public final String regionPrefix;
        /** NBAsYouTypeFormatter.inputString(text), or "" when nil. */
        public final String text;

        public Result(String regionPrefix, String text) {
            this.regionPrefix = regionPrefix;
            this.text = text;
        }
    }

    /** updateText(_:) L10-19. */
    public Result updateText(String text) {
        String cleaned = PhoneNumbers.cleanPhoneNumber(text);
        if (cleaned.length() == 0 || !cleaned.startsWith("+")) {
            cleaned = "+" + cleaned;
        }
        String digits = PhoneNumbers.removePlus(cleaned);
        CallingCodeInfo info = PhoneFormat.getInstance().findCallingCodeInfo(digits);
        String regionPrefix = info != null ? "+" + info.callingCode : null;
        String formatted = PhoneFormat.getInstance().format(cleaned);
        if (formatted == null) {
            formatted = "";
        }
        if (formatted.startsWith("+383")) {
            regionPrefix = "+383";
        }
        return new Result(regionPrefix, formatted);
    }
}
