package com.exteragram.messenger.ios.login;

import org.telegram.PhoneFormat.CallingCodeInfo;
import org.telegram.PhoneFormat.PhoneFormat;

import java.util.Map;

/**
 * Exact port of {@code PhoneNumbers.swift} (Telegram-iOS release-13.5,
 * submodules/PhoneNumberFormat/Sources/PhoneNumbers.swift L8-116).
 *
 * libphonenumber's NBPhoneNumberUtil calls are mapped to the Android Telegram
 * libphonenumber-derived PhoneFormat (PhoneFormats.dat): both use the same
 * INTERNATIONAL formatting rules and the same calling-code prefix tree.
 */
public final class PhoneNumbers {
    private PhoneNumbers() {}

    /** cleanPhoneNumber(_:removePlus:) L8-20. */
    public static String cleanPhoneNumber(String text, boolean removePlus) {
        StringBuilder result = new StringBuilder();
        if (text == null) {
            return "";
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '+' && !removePlus) {
                if (result.length() == 0) {
                    result.append(c);
                }
            } else if (c >= '0' && c <= '9') {
                result.append(c);
            }
        }
        return result.toString();
    }

    public static String cleanPhoneNumber(String text) {
        return cleanPhoneNumber(text, false);
    }

    /** removePlus(_:) L44-54. */
    public static String removePlus(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder result = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c != '+') {
                result.append(c);
            }
        }
        return result.toString();
    }

    /** formatPhoneNumber(_:) L22-29: NBPhoneNumberUtil.parse("+" + string).format(.INTERNATIONAL). */
    public static String formatPhoneNumber(String string) {
        String cleaned = cleanPhoneNumber(string, true);
        String formatted = PhoneFormat.getInstance().format("+" + cleaned);
        if (formatted.startsWith("+")) {
            return formatted.substring(1);
        }
        return cleaned;
    }

    /** formatPhoneNumber(context:number:) L31-42. */
    public static String formatPhoneNumberWithPattern(String number, Map<String, String> preferredCountries) {
        String pattern = IosCountryData.lookupPatternByNumber(number, preferredCountries);
        if (pattern != null) {
            return "+" + formatPhoneNumberToMask(number, pattern);
        }
        return formatPhoneNumber(number);
    }

    /** lookupCountryIdByNumber(_:configuration:) L56-74. */
    public static IosCountryData.CountryAndCode lookupCountryIdByNumber(String number) {
        return IosCountryData.lookupCountryIdByNumber(number, null);
    }

    /** lookupPatternByNumber(_:configuration:) L76-98 (returns mask with country-code X's). */
    public static String lookupPatternByNumber(String number) {
        String digits = removePlus(number);
        IosCountryData.CountryAndCode found = lookupCountryIdByNumber(digits);
        if (found == null || found.code.patterns.isEmpty()) {
            return null;
        }
        StringBuilder maskPrefix = new StringBuilder();
        for (int i = 0; i < found.code.code.length(); i++) {
            maskPrefix.append('X');
        }
        maskPrefix.append(' ');
        Map<String, String> prefixes = new java.util.HashMap<>();
        for (String pattern : found.code.patterns) {
            String cleanPattern = pattern.replace(" ", "").replace("X", "");
            String cleanPrefix = found.code.code + cleanPattern;
            prefixes.put(cleanPrefix, pattern);
        }
        for (int i = 0; i < digits.length(); i++) {
            String prefix = digits.substring(0, digits.length() - i);
            String pattern = prefixes.get(prefix);
            if (pattern != null) {
                return maskPrefix.toString() + pattern;
            }
        }
        return maskPrefix.toString() + found.code.patterns.get(0);
    }

    /**
     * formatPhoneNumberToMask(_:mask:) L100-112 — verbatim.
     * The mask's non-X punctuation characters are inserted into the pure digit string.
     */
    public static String formatPhoneNumberToMask(String string, String mask) {
        final char replacementCharacter = 'X';
        StringBuilder pattern = new StringBuilder();
        for (int i = 0; i < mask.length(); i++) {
            char c = mask.charAt(i);
            pattern.append(c >= '0' && c <= '9' ? replacementCharacter : c);
        }
        StringBuilder pureNumber = new StringBuilder();
        for (int i = 0; i < string.length(); i++) {
            char c = string.charAt(i);
            if (c >= '0' && c <= '9') {
                pureNumber.append(c);
            }
        }
        for (int index = 0; index < pattern.length(); index++) {
            if (index >= pureNumber.length()) {
                return pureNumber.toString();
            }
            char patternCharacter = pattern.charAt(index);
            if (patternCharacter == replacementCharacter) {
                continue;
            }
            pureNumber.insert(index, patternCharacter);
        }
        return pureNumber.toString();
    }

    /** isViablePhoneNumber(_:) L114-116 — libphonenumber: 7..15 digits, no leading zero for +. */
    public static boolean isViablePhoneNumber(String string) {
        String digits = cleanPhoneNumber(string, true);
        return digits.length() >= 7 && digits.length() <= 15 && (digits.isEmpty() || digits.charAt(0) != '0');
    }

    /** formatNumber(context:number:) convenience matching TelegramCore's formattedCodeAndNumber. */
    public static String formatInternational(String number) {
        String cleaned = cleanPhoneNumber(number, true);
        if (cleaned.isEmpty()) {
            return "";
        }
        String formatted = PhoneFormat.getInstance().format("+" + cleaned);
        if (!formatted.startsWith("+")) {
            return "+" + formatted;
        }
        return formatted;
    }

    /** Calls NBAsYouTypeFormatter(regionCode: "US") equivalent from PhoneFormats.dat. */
    public static String asYouTypeFormat(String text) {
        CallingCodeInfo info = PhoneFormat.getInstance().findCallingCodeInfo(removePlus(text));
        if (info == null) {
            return text;
        }
        return PhoneFormat.getInstance().format(text);
    }
}
