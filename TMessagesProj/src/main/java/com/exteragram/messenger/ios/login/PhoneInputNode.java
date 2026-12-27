package com.exteragram.messenger.ios.login;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.Components.EditTextBoldCursor;

/**
 * Exact port of {@code PhoneInputNode} (Telegram-iOS release-13.5,
 * submodules/PhoneInputNode/Sources/PhoneInputNode.swift L1-374).
 *
 * Every helper (removeDuplicatedPlus, removePlus, cleanPhoneNumber, cleanPrefix, cleanSuffix),
 * the InteractivePhoneFormatter pipeline, customFormatter override, mask placeholder with
 * transparent typed prefix, significant-digit cursor restoration and all callbacks are ported
 * line by line. iOS UITextField/ASDisplayKit views are represented by Android equivalents.
 */
public final class PhoneInputNode extends FrameLayout {
    public final EditTextBoldCursor countryCodeField;
    public final EditTextBoldCursor numberField;
    public final MaskPlaceholderView placeholderNode;

    public String previousCountryCodeText = "+";
    public String previousNumberText = "";
    public boolean enableEditing = true;

    private Integer countryNameForCode;
    private String countryNameForCodeName;
    private String mask;
    private final InteractivePhoneFormatter phoneFormatter = new InteractivePhoneFormatter();
    private boolean inUpdate = false;

    /** (inputText) -> bare country calling code, or null. */
    public interface StringTransform {
        String transform(String input);
    }
    public StringTransform customFormatter;

    public interface CountryCodeCallback {
        void onCountryCodeUpdated(String code, String countryName);
    }
    public CountryCodeCallback countryCodeUpdated;
    public interface TextCallback {
        void onTextUpdated(String text);
    }
    public TextCallback countryCodeTextUpdated;
    public TextCallback numberTextUpdated;
    public interface KeyCallback {
        void onKeyPressed(int digit);
    }
    public KeyCallback keyPressed;
    public Runnable returnAction;

    private final IosLoginTheme theme;
    private final IosLoginStrings strings;
    private final float fontSize = 20.0f;

    /** Draws the iOS placeholderNode: masked number with transparent typed prefix, or plain placeholder. */
    private final class MaskPlaceholderView extends View {
        private final Paint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final Paint clearPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private CharSequence content = "";

        MaskPlaceholderView(Context context) {
            super(context);
            setWillNotDraw(false);
            textPaint.setTypeface(IosLoginFont.regular());
            textPaint.setTextSize(AndroidUtilities.dpf2(fontSize));
            textPaint.setFontFeatureSettings("tnum");
            textPaint.setColor(theme.itemPlaceholderTextColor);
            clearPaint.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR));
            IosLoginFont.applyKern(textPaint, fontSize, 1.6f);
        }

        void setContent(CharSequence content, boolean withKern) {
            this.content = content;
            IosLoginFont.applyKern(textPaint, fontSize, withKern ? 1.6f : 0.0f);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (content == null || content.length() == 0) {
                return;
            }
            // Canvas.drawText(CharSequence, ...) ignores spans, so the transparent typed prefix from
            // updatePlaceholder() would be painted again on top of the EditText text. Align the
            // baseline with numberField and erase the transparent prefix inside a layer.
            float y = numberField.getBaseline() > 0
                    ? numberField.getBaseline()
                    : getHeight() / 2.0f - (textPaint.getFontMetrics().ascent + textPaint.getFontMetrics().descent) / 2.0f;
            if (content instanceof Spanned) {
                Spanned spanned = (Spanned) content;
                int transparentEnd = 0;
                ForegroundColorSpan[] spans = spanned.getSpans(0, spanned.length(), ForegroundColorSpan.class);
                for (ForegroundColorSpan span : spans) {
                    if (spanned.getSpanStart(span) == 0 && span.getForegroundColor() == Color.TRANSPARENT) {
                        transparentEnd = Math.max(transparentEnd, spanned.getSpanEnd(span));
                    }
                }
                if (transparentEnd > 0) {
                    canvas.saveLayer(0, 0, getWidth(), getHeight(), null);
                    canvas.drawText(spanned, 0, spanned.length(), 0, y, textPaint);
                    clearPaint.set(textPaint);
                    clearPaint.setColor(Color.TRANSPARENT);
                    clearPaint.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR));
                    canvas.drawText(spanned, 0, transparentEnd, 0, y, clearPaint);
                    canvas.restore();
                    return;
                }
            }
            canvas.drawText(content, 0, content.length(), 0, y, textPaint);
        }
    }

    public PhoneInputNode(Context context, IosLoginTheme theme, IosLoginStrings strings) {
        super(context);
        this.theme = theme;
        this.strings = strings;

        countryCodeField = createField(context, true);
        numberField = createField(context, false);
        placeholderNode = new MaskPlaceholderView(context);

        addView(placeholderNode, new FrameLayout.LayoutParams(0, 0));
        addView(countryCodeField, new FrameLayout.LayoutParams(0, 0));
        addView(numberField, new FrameLayout.LayoutParams(0, 0));

        InputFilter filter = new InputFilter() {
            @Override
            public CharSequence filter(CharSequence source, int start, int end, Spanned dest, int dstart, int dend) {
                // Programmatic updates (setFieldText during updateNumber) are not subject to the delegate:
                // in iOS shouldChangeCharactersIn is only called for user edits, while Android runs InputFilter
                // for setText() as well, so they must pass through untouched here.
                if (inUpdate) {
                    return null;
                }
                if (!enableEditing) {
                    return "";
                }
                CharSequence replacement = source.subSequence(start, end);
                if (dend == dstart && replacement.length() > 1) {
                    updateNumber(cleanPhoneNumber(replacement.toString()), false, false);
                    return "";
                }
                if (replacement.length() == 1 && replacement.charAt(0) >= '0' && replacement.charAt(0) <= '9') {
                    if (keyPressed != null) {
                        keyPressed.onKeyPressed(replacement.charAt(0) - '0');
                    }
                }
                return null;
            }
        };
        countryCodeField.setFilters(new InputFilter[]{filter});
        numberField.setFilters(new InputFilter[]{filter});

        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (!inUpdate) {
                    updateNumberFromTextFields();
                }
            }
        };
        countryCodeField.addTextChangedListener(watcher);
        numberField.addTextChangedListener(watcher);

        // didDeleteBackwardWhileEmpty -> countryCodeField.becomeFirstResponder() L230-232.
        numberField.setOnKeyListener((v, keyCode, event) -> {
            if (keyCode == KeyEvent.KEYCODE_DEL && event.getAction() == KeyEvent.ACTION_DOWN
                    && numberField.length() == 0) {
                countryCodeField.requestFocus();
                return true;
            }
            return false;
        });
        numberField.setOnEditorActionListener((v, actionId, event) -> {
            if (returnAction != null) {
                returnAction.run();
            }
            return true;
        });

        // Accessibility labels / identifiers (L119-122).
        countryCodeField.setContentDescription(strings.loginVoiceOverPhoneCountryCode());
        numberField.setContentDescription(strings.loginVoiceOverPhoneNumber());
        countryCodeField.setTag("Auth.PhoneEntry.CountryCodeField");
        numberField.setTag("Auth.PhoneEntry.PhoneNumberField");
    }

    private EditTextBoldCursor createField(Context context, boolean centered) {
        EditTextBoldCursor field = new EditTextBoldCursor(context);
        field.setTypeface(IosLoginFont.regular());
        field.setTextSize(TypedValue.COMPLEX_UNIT_DIP, fontSize);
        field.setFontFeatureSettings("tnum");
        field.setLetterSpacing(1.6f / fontSize);
        field.setTextColor(theme.itemPrimaryTextColor);
        field.setCursorColor(theme.itemAccentColor);
        field.setCursorSize(AndroidUtilities.dp(2));
        field.setBackground(null);
        field.setPadding(0, 0, 0, 0);
        field.setSingleLine(true);
        field.setIncludeFontPadding(false);
        field.setGravity(centered ? Gravity.CENTER : Gravity.START | Gravity.CENTER_VERTICAL);
        field.setInputType(InputType.TYPE_CLASS_PHONE);
        field.setImeOptions(centered ? android.view.inputmethod.EditorInfo.IME_ACTION_NEXT : android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        return field;
    }

    // --- private helpers, verbatim from PhoneInputNode.swift L7-77 ---

    public static String removeDuplicatedPlus(String text) {
        if (text == null) return "";
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '+') {
                if (result.length() == 0) {
                    result.append(c);
                }
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

    public static String removePlus(String text) {
        return PhoneNumbers.removePlus(text);
    }

    public static String cleanPhoneNumber(String text) {
        return PhoneNumbers.cleanPhoneNumber(text, false);
    }

    public static String cleanPrefix(String text) {
        StringBuilder result = new StringBuilder();
        boolean checked = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c != ' ') checked = true;
            if (checked) result.append(c);
        }
        return result.toString();
    }

    public static String cleanSuffix(String text) {
        StringBuilder result = new StringBuilder();
        boolean checked = false;
        for (int i = text.length() - 1; i >= 0; i--) {
            char c = text.charAt(i);
            if (c != ' ') checked = true;
            if (checked) result.insert(0, c);
        }
        return result.toString();
    }

    // --- public properties, verbatim from L88-175 ---

    public String getNumber() {
        return cleanPhoneNumber(safeText(countryCodeField) + safeText(numberField));
    }

    public void setNumber(String value) {
        updateNumber(value);
    }

    public static final class CodeNumberAndFullNumber {
        public final String code;
        public final String number;
        public final String full;
        public CodeNumberAndFullNumber(String code, String number, String full) {
            this.code = code;
            this.number = number;
            this.full = full;
        }
    }

    public CodeNumberAndFullNumber getCodeNumberAndFullNumber() {
        String full = getNumber();
        return new CodeNumberAndFullNumber(
                cleanPhoneNumber(safeText(countryCodeField)),
                cleanPhoneNumber(safeText(numberField)),
                full);
    }

    public String getCountryCodeText() {
        return safeText(countryCodeField);
    }

    public void setCountryCodeText(String value) {
        if (!safeText(countryCodeField).equals(value)) {
            setFieldText(countryCodeField, value);
            updateNumberFromTextFields();
        }
    }

    public String getNumberText() {
        return safeText(numberField);
    }

    public void setNumberText(String value) {
        if (!safeText(numberField).equals(value)) {
            setFieldText(numberField, value);
            updateNumberFromTextFields();
        }
    }

    public static final class CountryNameAndNumber {
        public final Integer code;
        public final String countryName;
        public final String number;
        public CountryNameAndNumber(Integer code, String countryName, String number) {
            this.code = code;
            this.countryName = countryName;
            this.number = number;
        }
    }

    public CountryNameAndNumber getCodeAndNumber() {
        String codeText = safeText(countryCodeField);
        if (codeText.length() <= 4) {
            Integer code = parseIntOrNull(removePlus(codeText).trim());
            if (code != null) {
                String countryName = code.equals(countryNameForCode) ? countryNameForCodeName : null;
                return new CountryNameAndNumber(code, countryName, cleanPhoneNumber(safeText(numberField)));
            }
        }
        return new CountryNameAndNumber(null, null, cleanPhoneNumber(codeText + safeText(numberField)));
    }

    public void setCodeAndNumber(Integer code, String countryName, String number) {
        boolean updatedCountryName = !code.equals(countryNameForCode)
                || (countryName == null ? countryNameForCodeName != null : !countryName.equals(countryNameForCodeName));
        if (code != null && countryName != null) {
            countryNameForCode = code;
            countryNameForCodeName = countryName;
        } else {
            countryNameForCode = null;
            countryNameForCodeName = null;
        }
        updateNumber("+" + (code == null ? "" : String.valueOf(code)) + number, true, updatedCountryName);
    }

    public String getFormattedCode() {
        return safeText(countryCodeField);
    }

    public String getFormattedNumber() {
        return safeText(numberField);
    }

    public String getMask() {
        return mask;
    }

    /** mask didSet -> updatePlaceholder() L171-195. */
    public void setMask(String mask) {
        this.mask = mask;
        updatePlaceholder();
    }

    /**
     * updatePlaceholder() L178-195:
     * mask's X -> 0, typed number text replaces the leading prefix (transparent),
     * remaining characters shown in placeholderTextColor, kern 1.6.
     */
    public void updatePlaceholder() {
        if (mask != null) {
            StringBuilder mutableMask = new StringBuilder(mask.length());
            for (int i = 0; i < mask.length(); i++) {
                mutableMask.append(mask.charAt(i) == 'X' ? '0' : mask.charAt(i));
            }
            String text = safeText(numberField);
            int replaceLen = Math.min(text.length(), mutableMask.length());
            mutableMask.replace(0, replaceLen, text.substring(0, replaceLen));
            SpannableString spanned = new SpannableString(mutableMask.toString());
            int transparentLen = Math.min(text.length(), spanned.length());
            spanned.setSpan(new ForegroundColorSpan(Color.TRANSPARENT), 0, transparentLen, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            spanned.setSpan(new ForegroundColorSpan(theme.itemPlaceholderTextColor), transparentLen,
                    spanned.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            placeholderNode.setContent(spanned, true);
        } else {
            placeholderNode.setContent(strings.loginPhonePlaceholder(), false);
        }
    }

    // --- text update pipeline, verbatim from L239-365 ---

    private void updateNumberFromTextFields() {
        String inputText = removeDuplicatedPlus(cleanPhoneNumber(safeText(countryCodeField)) + cleanPhoneNumber(safeText(numberField)));
        updateNumber(inputText);
    }

    private void updateNumber(String inputText) {
        updateNumber(inputText, true, false);
    }

    private void updateNumber(String inputText, boolean tryRestoringInputPosition, boolean forceNotifyCountryCodeUpdated) {
        InteractivePhoneFormatter.Result result = phoneFormatter.updateText(inputText);
        String regionPrefix = result.regionPrefix;
        String text = result.text;

        if (customFormatter != null) {
            String customRegionPrefix = customFormatter.transform(inputText);
            if (customRegionPrefix != null) {
                regionPrefix = "+" + customRegionPrefix;
                text = inputText;
            }
        }

        String realRegionPrefix;
        String numberText;
        if (regionPrefix != null && !regionPrefix.isEmpty() && !"+".equals(regionPrefix)) {
            realRegionPrefix = cleanSuffix(regionPrefix);
            if (!realRegionPrefix.startsWith("+")) {
                realRegionPrefix = "+" + realRegionPrefix;
            }
            if (!text.startsWith("+")) {
                text = "+" + text;
            }
            int index = text.startsWith(realRegionPrefix) ? realRegionPrefix.length()
                    : Math.min(realRegionPrefix.length(), text.length());
            numberText = cleanPrefix(text.substring(index));
        } else {
            realRegionPrefix = text;
            if (!realRegionPrefix.startsWith("+")) {
                realRegionPrefix = "+" + realRegionPrefix;
            }
            numberText = "";
        }

        if (mask != null) {
            numberText = PhoneNumbers.formatPhoneNumberToMask(numberText, mask);
        }

        boolean focusOnNumber = false;
        inUpdate = true;
        try {
            if (!realRegionPrefix.equals(safeText(countryCodeField))) {
                setFieldText(countryCodeField, realRegionPrefix);
            }
            if (!previousCountryCodeText.equals(realRegionPrefix) || forceNotifyCountryCodeUpdated) {
                previousCountryCodeText = realRegionPrefix;
                String code = removePlus(realRegionPrefix).trim();
                String countryName = code.equals(String.valueOf(countryNameForCode)) ? countryNameForCodeName : null;
                if (countryCodeUpdated != null) {
                    countryCodeUpdated.onCountryCodeUpdated(code, countryName);
                }
            }
            if (countryCodeTextUpdated != null) {
                countryCodeTextUpdated.onTextUpdated(realRegionPrefix);
            }

            String oldNumberText = safeText(numberField);
            if (!numberText.equals(oldNumberText)) {
                Integer restorePosition = null;
                int initialOffset = numberField.getSelectionStart();
                if (initialOffset >= 0) {
                    int significantIndex = 0;
                    for (int i = 0; i < Math.min(initialOffset, oldNumberText.length()); i++) {
                        char c = oldNumberText.charAt(i);
                        if (c >= '0' && c <= '9') {
                            significantIndex++;
                        }
                    }
                    int restoreIndex = 0;
                    for (int i = 0; i < numberText.length(); i++) {
                        if (significantIndex <= 0) break;
                        char c = numberText.charAt(i);
                        if (c >= '0' && c <= '9') {
                            significantIndex--;
                        }
                        restoreIndex++;
                    }
                    restorePosition = restoreIndex;
                }
                setFieldText(numberField, numberText);
                if (tryRestoringInputPosition && restorePosition != null) {
                    int pos = Math.min(restorePosition, numberText.length());
                    numberField.setSelection(pos);
                }
            }
            if (numberTextUpdated != null) {
                numberTextUpdated.onTextUpdated(numberText);
            }

            if (previousNumberText.isEmpty() && !numberText.isEmpty()) {
                focusOnNumber = true;
            }
            previousNumberText = numberText;
        } finally {
            inUpdate = false;
        }

        if (focusOnNumber && !numberField.isFocused()) {
            numberField.requestFocus();
            numberField.setSelection(numberField.length());
        }

        updatePlaceholder();
    }

    private static String safeText(EditTextBoldCursor field) {
        CharSequence text = field.getText();
        return text == null ? "" : text.toString();
    }

    private static void setFieldText(EditTextBoldCursor field, String text) {
        field.setText(text);
        field.setSelection(text.length());
    }

    private static Integer parseIntOrNull(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** L367-373: placeholder laid out once the frame has a width. */
    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (getWidth() > 0) {
            updatePlaceholder();
        }
    }
}
