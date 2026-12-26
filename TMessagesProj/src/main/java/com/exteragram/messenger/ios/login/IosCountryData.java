package com.exteragram.messenger.ios.login;

import android.content.Context;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Exact port of iOS 13.5 country data and lookup functions:
 *   submodules/CountrySelectionUI/Sources/CountryList.swift                              (L5-121)
 *   submodules/CountrySelectionUI/Sources/AuthorizationSequenceCountrySelectionController.swift
 *       (loadCountryCodes L15-78, lookupCountryNameById L211-223, lookupCountryById L225-227,
 *        lookupCountryIdByNumber L229-264, lookupCountryIdByCode L266-275,
 *        lookupPatternByNumber L277-295, defaultCountryCode L297-312)
 *
 * Reads the exact iOS PhoneCountries.txt copied to res/raw/ios_phone_countries.txt.
 */
public final class IosCountryData {
    public static final String ANONYMOUS_NUMBERS_COUNTRY_ID = "FT";

    public static final class CountryCode {
        public final String code;
        public final List<String> prefixes;
        public final List<String> patterns;

        public CountryCode(String code, List<String> prefixes, List<String> patterns) {
            this.code = code;
            this.prefixes = prefixes;
            this.patterns = patterns;
        }
    }

    public static final class Country {
        public final String id;
        public final String name;
        public final String localizedName;
        public final List<CountryCode> countryCodes;
        public final boolean hidden;

        public Country(String id, String name, String localizedName, List<CountryCode> countryCodes, boolean hidden) {
            this.id = id;
            this.name = name;
            this.localizedName = localizedName;
            this.countryCodes = countryCodes;
            this.hidden = hidden;
        }
    }

    public static final class CountryAndCode {
        public final Country country;
        public final CountryCode code;

        public CountryAndCode(Country country, CountryCode code) {
            this.country = country;
            this.code = code;
        }
    }

    public static final class CountryCodeAndId {
        public final int code;
        public final String id;

        public CountryCodeAndId(int code, String id) {
            this.code = code;
            this.id = id;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof CountryCodeAndId)) return false;
            CountryCodeAndId other = (CountryCodeAndId) o;
            return code == other.code && id.equals(other.id);
        }

        @Override
        public int hashCode() {
            return code * 31 + id.hashCode();
        }
    }

    public static List<Country> countryCodes = new ArrayList<>();
    public static Map<String, CountryAndCode> countryCodesByPrefix = new HashMap<>();
    public static final Map<Integer, String[]> countryCodeToIdAndName = new HashMap<>();
    public static final Map<CountryCodeAndId, String> countryCodeAndIdToName = new HashMap<>();

    private static boolean loaded = false;

    public static synchronized void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        loadFromRaw(R.raw.ios_phone_countries);
    }

    /** loadCountryCodes() L15-75 + loadCountriesInfo() L27-91, combined. */
    private static void loadFromRaw(int rawRes) {
        List<Country> result = new ArrayList<>();
        Map<String, CountryAndCode> byPrefix = new HashMap<>();
        Map<Integer, String[]> codeToIdAndName = new HashMap<>();
        Map<CountryCodeAndId, String> codeAndIdToName = new HashMap<>();
        Locale locale = Locale.US;

        try (InputStream is = ApplicationLoader.applicationContext.getResources().openRawResource(rawRes);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                String[] parts = line.split(";", -1);
                if (parts.length < 4) {
                    continue;
                }
                String countryCodeStr = parts[0];
                String countryId = parts[1];
                String pattern = parts[2];
                String countryNameFromList = parts[3];

                Integer parsedCode = parseIntOrNull(countryCodeStr);
                if (parsedCode == null) {
                    continue;
                }
                String localizedName = new Locale("", countryId).getDisplayCountry(Locale.US);
                if (localizedName == null || localizedName.isEmpty()) {
                    localizedName = countryNameFromList;
                }

                List<String> patterns = new ArrayList<>();
                if (!pattern.isEmpty()) {
                    patterns.add(pattern);
                }
                CountryCode code = new CountryCode(countryCodeStr, new ArrayList<String>(), patterns);
                List<CountryCode> codes = new ArrayList<>();
                codes.add(code);
                Country country = new Country(countryId, localizedName, null, codes, false);
                result.add(country);
                byPrefix.put(code.code, new CountryAndCode(country, code));

                if (!codeToIdAndName.containsKey(parsedCode)) {
                    codeToIdAndName.put(parsedCode, new String[]{countryId, countryNameFromList});
                }
                codeAndIdToName.put(new CountryCodeAndId(parsedCode, countryId), countryNameFromList);
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }

        countryCodes = result;
        countryCodesByPrefix = byPrefix;
        countryCodeToIdAndName.clear();
        countryCodeToIdAndName.putAll(codeToIdAndName);
        countryCodeAndIdToName.clear();
        countryCodeAndIdToName.putAll(codeAndIdToName);
    }

    private static Integer parseIntOrNull(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** emojiFlagForISOCountryCode(_:) — CountryList.swift L5-25. */
    public static String emojiFlagForISOCountryCode(String countryCode) {
        if (countryCode == null || countryCode.length() != 2) {
            return "";
        }
        if ("FT".equals(countryCode)) return "\uD83C\uDFF4\u200D\u2620\uFE0F";
        if ("XG".equals(countryCode)) return "\uD83D\uDEF0\uFE0F";
        if ("XV".equals(countryCode)) return "\uD83C\uDF0D";
        if ("TS".equals(countryCode)) return "\uD83C\uDFF3\uFE0F";
        if ("YL".equals(countryCode)) return "";
        int base = 0x1F1E6;
        char c1 = countryCode.charAt(0);
        char c2 = countryCode.charAt(1);
        if (c1 < 'A' || c1 > 'Z' || c2 < 'A' || c2 > 'Z') {
            return "";
        }
        return new String(Character.toChars(base + (c1 - 'A'))) + new String(Character.toChars(base + (c2 - 'A')));
    }

    /** lookupCountryNameById(_:strings:) L211-223 (en-US locale). */
    public static String lookupCountryNameById(String id) {
        ensureLoaded();
        for (Country country : countryCodes) {
            if (id.equals(country.id)) {
                String name = new Locale("", id).getDisplayCountry(Locale.US);
                return name != null && !name.isEmpty() ? name : country.name;
            }
        }
        return null;
    }

    /** lookupCountryById(_:) L225-227. */
    public static Country lookupCountryById(String id) {
        ensureLoaded();
        for (Country country : countryCodes) {
            if (id.equals(country.id)) {
                return country;
            }
        }
        return null;
    }

    /** removePlus(_:) used by lookup functions. */
    public static String removePlus(String text) {
        if (text == null) return "";
        StringBuilder result = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c != '+') {
                result.append(c);
            }
        }
        return result.toString();
    }

    /** lookupCountryIdByNumber(_:preferredCountries:) L229-264. */
    public static CountryAndCode lookupCountryIdByNumber(String number, Map<String, String> preferredCountries) {
        ensureLoaded();
        String digits = removePlus(number);
        List<CountryAndCode> results = null;

        if (digits.length() == 1 && preferredCountries != null) {
            String preferredCountryId = preferredCountries.get(digits);
            if (preferredCountryId != null) {
                Country country = lookupCountryById(preferredCountryId);
                if (country != null && !country.countryCodes.isEmpty()) {
                    return new CountryAndCode(country, country.countryCodes.get(0));
                }
            }
        }

        for (int i = 0; i < digits.length(); i++) {
            String prefix = digits.substring(0, digits.length() - i);
            CountryAndCode country = countryCodesByPrefix.get(prefix);
            if (country != null) {
                if (results != null) {
                    if (!results.isEmpty() && results.get(0).code.code.length() > country.code.code.length()) {
                        break;
                    }
                    results.add(country);
                } else {
                    results = new ArrayList<>();
                    results.add(country);
                }
            }
        }
        if (results != null) {
            if (preferredCountries != null && !preferredCountries.isEmpty() && !results.isEmpty()) {
                String preferredCountry = preferredCountries.get(results.get(0).code.code);
                if (preferredCountry != null) {
                    for (CountryAndCode item : results) {
                        if (item.country.id.equals(preferredCountry)) {
                            return item;
                        }
                    }
                }
            }
            return results.get(0);
        }
        return null;
    }

    /** lookupCountryIdByCode(_:) L266-275. */
    public static String lookupCountryIdByCode(int code) {
        ensureLoaded();
        String target = String.valueOf(code);
        for (Country country : countryCodes) {
            for (CountryCode countryCode : country.countryCodes) {
                if (countryCode.code.equals(target)) {
                    return country.id;
                }
            }
        }
        return null;
    }

    /** lookupPatternByNumber(_:preferredCountries:) L277-295 (returns the bare pattern). */
    public static String lookupPatternByNumber(String number, Map<String, String> preferredCountries) {
        String digits = removePlus(number);
        CountryAndCode found = lookupCountryIdByNumber(digits, preferredCountries);
        if (found == null || found.code.patterns.isEmpty()) {
            return null;
        }
        Map<String, String> prefixes = new HashMap<>();
        for (String pattern : found.code.patterns) {
            String cleanPattern = pattern.replace(" ", "").replace("X", "");
            String cleanPrefix = found.code.code + cleanPattern;
            prefixes.put(cleanPrefix, pattern);
        }
        for (int i = 0; i < digits.length(); i++) {
            String prefix = digits.substring(0, digits.length() - i);
            String pattern = prefixes.get(prefix);
            if (pattern != null) {
                return pattern;
            }
        }
        return found.code.patterns.get(0);
    }

    /** defaultCountryCode() L297-312. */
    public static int defaultCountryCode() {
        ensureLoaded();
        String countryId = Locale.getDefault().getCountry().toUpperCase(Locale.US);
        int countryCode = 1;
        for (Map.Entry<Integer, String[]> entry : countryCodeToIdAndName.entrySet()) {
            if (countryId.equals(entry.getValue()[0])) {
                countryCode = entry.getKey();
                break;
            }
        }
        return countryCode;
    }
}
