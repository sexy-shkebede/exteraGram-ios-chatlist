package com.exteragram.messenger.ios.login;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;

import java.util.HashMap;
import java.util.Map;

/**
 * Exact port of {@code PhoneAndCountryNode} (Telegram-iOS release-13.5,
 * submodules/AuthorizationUI/Sources/AuthorizationSequencePhoneEntryControllerNode.swift L19-268).
 *
 * All separator/notch paths, stretchable caps, colors, frames, number-change callbacks,
 * preferred-country map and initial "+1" number are preserved.
 */
public final class PhoneAndCountryNode extends FrameLayout {
    private final IosLoginTheme theme;
    private final IosLoginStrings strings;

    private final CountryButtonView countryButton;
    private final View countryButtonArrow;
    private final PhoneBackgroundView phoneBackground;
    public final PhoneInputNode phoneInputNode;

    public Runnable selectCountryCode;
    public Runnable checkPhone;
    public interface BooleanCallback { void onHasNumber(boolean hasNumber); }
    public BooleanCallback hasNumberUpdated;
    public PhoneInputNode.KeyCallback keyPressed;

    public final Map<String, String> preferredCountryIdForCode = new HashMap<>();
    public boolean hasCountry = false;

    private static final float INSET = 24.0f;
    private static final float ARROW_SIZE = 10.0f;

    private final class CountryButtonView extends FrameLayout {
        private final Paint separatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path topPath = new Path();
        private final Path bottomPath = new Path();
        private final Path highlightPath = new Path();
        private final TextView titleView;
        private boolean highlighted = false;

        CountryButtonView(Context context) {
            super(context);
            setWillNotDraw(false);
            separatorPaint.setStyle(Paint.Style.STROKE);
            separatorPaint.setColor(theme.itemPlainSeparatorColor);
            highlightPaint.setStyle(Paint.Style.FILL);
            highlightPaint.setColor(theme.itemHighlightedBackgroundColor);
            titleView = new TextView(context);
            titleView.setSingleLine(true);
            titleView.setEllipsize(android.text.TextUtils.TruncateAt.END);
            titleView.setTypeface(IosLoginFont.regular());
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20.0f);
            titleView.setTextColor(theme.itemAccentColor);
            titleView.setIncludeFontPadding(false);
            titleView.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            addView(titleView, new FrameLayout.LayoutParams(0, 0));
        }

        void setTitle(String text) {
            titleView.setText(text);
        }

        void setAccessibility(String label) {
            titleView.setContentDescription(label);
            setContentDescription(label);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            float lineWidth = IosDrawUtils.screenPixelDp();
            topPath.reset();
            bottomPath.reset();
            highlightPath.reset();

            float arrowPx = AndroidUtilities.dpf2(ARROW_SIZE);
            if (highlighted) {
                // countryButtonHighlightedBackground 70x67, leftCap 69, topCap 2.
                highlightPath.addRect(0, 0, w, h - arrowPx, Path.Direction.CW);
                highlightPath.moveTo(w, h - arrowPx);
                highlightPath.lineTo(w - AndroidUtilities.dpf2(1.0f), h - arrowPx);
                highlightPath.lineTo(w - AndroidUtilities.dpf2(1.0f) - arrowPx, h);
                highlightPath.lineTo(w - AndroidUtilities.dpf2(1.0f) - arrowPx - arrowPx, h - arrowPx);
                highlightPath.close();
                canvas.drawPath(highlightPath, highlightPaint);
            }

            float insetPx = AndroidUtilities.dpf2(INSET);
            float halfLine = AndroidUtilities.dpf2(lineWidth / 2.0f);
            separatorPaint.setStrokeWidth(AndroidUtilities.dpf2(lineWidth));

            // Stretchable image 136x67, left cap 69: the arrow notch remains anchored at x = 69 dp.
            float notchCenter = AndroidUtilities.dpf2(69.0f);
            float bottomY = h - arrowPx - halfLine;
            topPath.moveTo(insetPx, halfLine);
            topPath.lineTo(w - insetPx, halfLine);
            bottomPath.moveTo(insetPx, bottomY);
            bottomPath.lineTo(notchCenter - 2 * arrowPx, bottomY);
            bottomPath.lineTo(notchCenter - arrowPx, h - halfLine);
            bottomPath.lineTo(notchCenter, bottomY);
            bottomPath.lineTo(w - insetPx, bottomY);
            canvas.drawPath(topPath, separatorPaint);
            canvas.drawPath(bottomPath, separatorPaint);
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            super.onLayout(changed, l, t, r, b);
            // contentEdgeInsets = (top: 0, left: 24 + 16, bottom: 10, right: 0), alignment .left
            int x = AndroidUtilities.dp2(INSET + 16.0f);
            int width = Math.max(0, (r - l) - x);
            int height = Math.max(0, (b - t) - AndroidUtilities.dp2(10.0f));
            // titleView is added with LayoutParams(0, 0), so FrameLayout measured it at zero width and
            // the internal Layout kept truncating the text to an ellipsis. Re-measure at the actual
            // title frame before laying it out.
            titleView.measure(
                    MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
            titleView.layout(x, 0, x + width, height);
        }

        @Override
        public boolean performClick() {
            if (selectCountryCode != null) {
                selectCountryCode.run();
            }
            return super.performClick();
        }
    }

    private final class PhoneBackgroundView extends View {
        private final Paint separatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        PhoneBackgroundView(Context context) {
            super(context);
            setWillNotDraw(false);
            separatorPaint.setStyle(Paint.Style.STROKE);
            separatorPaint.setColor(theme.itemPlainSeparatorColor);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            float lineWidth = IosDrawUtils.screenPixelDp();
            float halfLine = AndroidUtilities.dpf2(lineWidth / 2.0f);
            separatorPaint.setStrokeWidth(AndroidUtilities.dpf2(lineWidth));
            path.reset();
            // Stretchable image 96x57, left cap 95: bottom line to full width, vertical notch at width - 2 dp.
            path.moveTo(AndroidUtilities.dpf2(INSET), h - halfLine);
            path.lineTo(w, h - halfLine);
            float verticalX = w - AndroidUtilities.dpf2(2.0f) + halfLine;
            path.moveTo(verticalX, h - AndroidUtilities.dpf2(9.0f));
            path.lineTo(verticalX, AndroidUtilities.dpf2(8.0f));
            canvas.drawPath(path, separatorPaint);
        }
    }

    public PhoneAndCountryNode(Context context, IosLoginTheme theme, IosLoginStrings strings) {
        super(context);
        this.theme = theme;
        this.strings = strings;

        countryButton = new CountryButtonView(context);
        countryButton.setContentDescription(strings.loginSelectCountry());
        phoneBackground = new PhoneBackgroundView(context);
        phoneInputNode = new PhoneInputNode(context, theme, strings);

        Drawable arrowDrawable = ContextCompat.getDrawable(context, R.drawable.ios_login_disclosure_arrow);
        countryButtonArrow = new View(context);
        if (arrowDrawable != null) {
            arrowDrawable.setTint(theme.disclosureArrowColor);
            countryButtonArrow.setBackground(arrowDrawable);
        }
        countryButtonArrow.setClickable(false);
        countryButtonArrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        addView(phoneBackground, new FrameLayout.LayoutParams(0, 0));
        addView(countryButton, new FrameLayout.LayoutParams(0, 0));
        countryButton.addView(countryButtonArrow, new FrameLayout.LayoutParams(0, 0));
        addView(phoneInputNode, new FrameLayout.LayoutParams(0, 0));

        countryButton.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    countryButton.highlighted = true;
                    countryButton.invalidate();
                    break;
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL:
                    countryButton.highlighted = false;
                    countryButton.invalidate();
                    break;
            }
            return false;
        });
        countryButton.setOnClickListener(v -> {
            if (selectCountryCode != null) {
                selectCountryCode.run();
            }
        });

        // phoneInputNode.numberTextUpdated L135-146
        phoneInputNode.numberTextUpdated = number -> {
            processNumberChange(phoneInputNode.getNumber());
            boolean isServiceNumber = phoneInputNode.getNumber().startsWith("+999");
            if (hasCountry || isServiceNumber) {
                if (hasNumberUpdated != null) {
                    hasNumberUpdated.onHasNumber(!phoneInputNode.getCodeAndNumber().number.isEmpty() || isServiceNumber);
                }
            } else {
                if (hasNumberUpdated != null) {
                    hasNumberUpdated.onHasNumber(false);
                }
            }
        };

        // phoneInputNode.countryCodeUpdated L148-197
        phoneInputNode.countryCodeUpdated = (code, name) -> {
            if (name != null) {
                preferredCountryIdForCode.put(code, name);
            }
            if (processNumberChange(phoneInputNode.getNumber())) {
                // handled
            } else {
                Integer parsedCode = parseIntOrNull(code);
                String countryNameFromList = null;
                if (parsedCode != null && name != null) {
                    countryNameFromList = IosCountryData.countryCodeAndIdToName.get(
                            new IosCountryData.CountryCodeAndId(parsedCode, name));
                }
                if (countryNameFromList != null) {
                    setCountryButtonTitle(name, resolveCountryName(name, countryNameFromList));
                    hasCountry = true;
                    setPlainPlaceholderIfNeeded();
                } else {
                    // Swift L166-176: valid code with matching countries list, localized name lookup.
                    String[] idAndName = parsedCode != null ? IosCountryData.countryCodeToIdAndName.get(parsedCode) : null;
                    if (idAndName != null) {
                        setCountryButtonTitle(idAndName[0], resolveCountryName(idAndName[0], idAndName[1]));
                        hasCountry = true;
                        setPlainPlaceholderIfNeeded();
                    } else {
                        // Swift L177-181: no country name found; title Select Country, mask nil, plain placeholder.
                        clearCountry();
                    }
                }
            }
            if (!hasCountry) {
                countryButton.setAccessibility(strings.loginSelectCountry());
            }
            if (hasNumberUpdated != null) {
                hasNumberUpdated.onHasNumber(hasCountry && !phoneInputNode.getCodeAndNumber().number.isEmpty());
            }
        };

        // phoneInputNode.customFormatter L199-205
        phoneInputNode.customFormatter = number -> {
            IosCountryData.CountryAndCode found = IosCountryData.lookupCountryIdByNumber(number, null);
            return found != null ? found.code.code : null;
        };

        phoneInputNode.setNumber("+1");
        phoneInputNode.returnAction = () -> {
            if (checkPhone != null) checkPhone.run();
        };
        phoneInputNode.keyPressed = digit -> {
            if (keyPressed != null) keyPressed.onKeyPressed(digit);
        };
    }

    private String resolveCountryName(String countryId, String fallback) {
        if ("FT".equals(countryId)) {
            return strings.loginAnonymousNumbers();
        }
        String localized = IosCountryData.lookupCountryNameById(countryId);
        return localized != null ? localized : fallback;
    }

    private void setCountryButtonTitle(String countryId, String name) {
        countryButton.setTitle(IosCountryData.emojiFlagForISOCountryCode(countryId) + " " + name);
        countryButton.setAccessibility(name);
    }

    private void setPlainPlaceholderIfNeeded() {
        if (phoneInputNode.getMask() == null) {
            phoneInputNode.updatePlaceholder();
        }
    }

    private void clearCountry() {
        hasCountry = false;
        countryButton.setTitle(strings.loginSelectCountry());
        countryButton.setAccessibility(strings.loginSelectCountry());
        phoneInputNode.setMask(null);
        phoneInputNode.updatePlaceholder();
    }

    public void setCountryButtonEnabled(boolean enabled) {
        countryButton.setEnabled(enabled);
    }

    /** processNumberChange(number:) L217-238. */
    public boolean processNumberChange(String number) {
        IosCountryData.CountryAndCode found = IosCountryData.lookupCountryIdByNumber(number, preferredCountryIdForCode);
        if (found != null) {
            setCountryButtonTitle(found.country.id, resolveCountryName(found.country.id, found.country.name));
            hasCountry = true;
            String pattern = IosCountryData.lookupPatternByNumber(number, preferredCountryIdForCode);
            if (pattern != null) {
                phoneInputNode.setMask(pattern);
            } else {
                phoneInputNode.setMask(null);
                phoneInputNode.updatePlaceholder();
            }
            return true;
        }
        return false;
    }

    private static Integer parseIntOrNull(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** layout() L244-267. */
    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        float w = r - l;
        float h = b - t;
        float inset = AndroidUtilities.dpf2(INSET);
        float pixel = IosDrawUtils.screenPixelDp();
        float arrowSize = AndroidUtilities.dpf2(24.0f);

        layoutChild(countryButton, 0, 0, w, AndroidUtilities.dpf2(67.0f));
        layoutChild(phoneBackground, 0, h - AndroidUtilities.dpf2(57.0f), w - inset, AndroidUtilities.dpf2(57.0f));
        layoutChild(countryButtonArrow,
                w - arrowSize - inset - AndroidUtilities.dpf2(3.0f),
                AndroidUtilities.dpf2(16.0f) + AndroidUtilities.dpf2(pixel),
                arrowSize, arrowSize);

        float countryCodeX = AndroidUtilities.dpf2(18.0f);
        float rowY = h - AndroidUtilities.dpf2(58.0f);
        float rowH = AndroidUtilities.dpf2(57.0f);
        float numberX = AndroidUtilities.dpf2(107.0f);
        float numberW = w - AndroidUtilities.dpf2(96.0f) - AndroidUtilities.dpf2(8.0f) - inset;

        float unionMinX = countryCodeX;
        float unionMaxX = numberX + numberW;

        layoutChild(phoneInputNode, unionMinX, rowY, unionMaxX - unionMinX, rowH);
        layoutChild(phoneInputNode.countryCodeField,
                countryCodeX - unionMinX, 0, AndroidUtilities.dpf2(71.0f), rowH);
        layoutChild(phoneInputNode.numberField,
                numberX - unionMinX, 0, numberW, rowH);
        // The placeholder carries the masked zeros (typed prefix transparent), so it must share the
        // numberField's frame and baseline to overlap the typed digits exactly.
        layoutChild(phoneInputNode.placeholderNode,
                numberX - unionMinX, 0, numberW, rowH);
    }

    private static void layoutChild(View view, float x, float y, float w, float h) {
        if (view == null) return;
        int ix = Math.round(x);
        int iy = Math.round(y);
        view.layout(ix, iy, ix + Math.round(w), iy + Math.round(h));
    }
}
