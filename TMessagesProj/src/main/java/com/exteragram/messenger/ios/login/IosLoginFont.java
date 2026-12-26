package com.exteragram.messenger.ios.login;

import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextPaint;

import org.telegram.messenger.AndroidUtilities;

/**
 * iOS Font equivalents used by the phone-entry screen:
 *   Font.bold(size)                                  -> AndroidUtilities.bold()
 *   Font.regular(size)                               -> AndroidUtilities.regular()
 *   Font.with(size: design: .regular, traits: [.monospacedNumbers]) -> tnum font feature
 *   NSAttributedString.Key.kern = 1.6                -> Paint.setLetterSpacing(1.6 / fontSize) (em)
 */
public final class IosLoginFont {
    private IosLoginFont() {}

    /** iOS Font.bold(size) / Font.with(weight: .bold) — 700 weight. */
    public static Typeface bold() {
        return Typeface.create(Typeface.DEFAULT, Typeface.BOLD);
    }

    /** iOS Font.semibold(size) — 600 weight; Telegram's Roboto Medium is the closest bundled weight. */
    public static Typeface semibold() {
        return AndroidUtilities.bold();
    }

    public static Typeface regular() {
        return AndroidUtilities.regular();
    }

    /** Applies the monospaced-numbers OpenType feature ('tnum') used by iOS .monospacedNumbers. */
    public static void applyMonospacedNumbers(Paint paint) {
        paint.setFontFeatureSettings("tnum");
    }

    /** Applies NSAttributedString kern in points as Android letterSpacing in em. */
    public static void applyKern(TextPaint paint, float fontSizePt, float kernPt) {
        paint.setLetterSpacing(kernPt / fontSizePt);
    }

    public static void applyKern(Paint paint, float fontSizePt, float kernPt) {
        paint.setLetterSpacing(kernPt / fontSizePt);
    }
}
