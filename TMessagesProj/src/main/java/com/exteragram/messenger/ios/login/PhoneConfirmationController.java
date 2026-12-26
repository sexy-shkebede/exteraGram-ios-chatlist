package com.exteragram.messenger.ios.login;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;

/**
 * Exact port of {@code PhoneConfirmationController} (Telegram-iOS release-13.5,
 * submodules/AuthorizationUI/Sources/AuthorizationSequencePhoneEntryControllerNode.swift L807-1225).
 *
 * dim black 0.4, card 243pt tall radius 42, sideInset 8, innerInset 18, spacing 10,
 * large code/number 34pt bold (30pt < 375pt; x0.8 when measured width > bandWidth - 20),
 * "Is this the correct number?" 17pt regular at y=88, "Edit" 19pt regular accent,
 * Continue 50pt height radius 25, 0.25s shared-element animations.
 */
public final class PhoneConfirmationController extends FrameLayout {
    private final IosLoginTheme theme;
    private final IosLoginStrings strings;
    private final String code;
    private final String number;

    private final View dimNode;
    private final IosCardView backgroundNode;
    private final TextView codeTargetNode;
    private final TextView phoneTargetNode;
    private final TextView textNode;
    private final TextView cancelButton;
    public final SolidRoundedButtonNode proceedNode;

    public Runnable proceed;
    public Runnable cancel;

    private float cardX, cardY, cardW, cardH;
    private float fontSize = 34.0f;
    private boolean didLayout = false;
    private boolean dismissing = false;
    private boolean inProgress = false;

    private final class IosCardView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rect = new RectF();

        IosCardView(Context context) {
            super(context);
            setWillNotDraw(false);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(theme.itemBlocksBackgroundColor);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            rect.set(0, 0, getWidth(), getHeight());
            path.reset();
            IosDrawUtils.addContinuousRoundRect(path, rect, AndroidUtilities.dpf2(42.0f));
            canvas.drawPath(path, paint);
        }
    }

    public PhoneConfirmationController(Context context, IosLoginTheme theme, IosLoginStrings strings,
                                       String code, String number) {
        super(context);
        this.theme = theme;
        this.strings = strings;
        this.code = code;
        this.number = number;
        setBackgroundColor(Color.TRANSPARENT);

        dimNode = new View(context);
        dimNode.setBackgroundColor(IosLoginTheme.DIM_COLOR);
        addView(dimNode, new FrameLayout.LayoutParams(0, 0));
        dimNode.setOnClickListener(v -> {
            if (!dismissing) {
                dismissing = true;
                if (cancel != null) cancel.run();
            }
        });

        backgroundNode = new IosCardView(context);
        addView(backgroundNode, new FrameLayout.LayoutParams(0, 0));

        codeTargetNode = createLargeText();
        codeTargetNode.setText(code);
        codeTargetNode.setContentDescription(code);
        addView(codeTargetNode, new FrameLayout.LayoutParams(0, 0));

        phoneTargetNode = createLargeText();
        phoneTargetNode.setText(number);
        phoneTargetNode.setLetterSpacing(1.6f / 34.0f);
        phoneTargetNode.setContentDescription(number);
        addView(phoneTargetNode, new FrameLayout.LayoutParams(0, 0));

        textNode = new TextView(context);
        textNode.setTypeface(IosLoginFont.regular());
        textNode.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17.0f);
        textNode.setTextColor(theme.itemPrimaryTextColor);
        textNode.setGravity(Gravity.CENTER);
        textNode.setIncludeFontPadding(false);
        textNode.setSingleLine(true);
        textNode.setText(strings.loginPhoneNumberConfirmation());
        addView(textNode, new FrameLayout.LayoutParams(0, 0));

        cancelButton = new TextView(context);
        cancelButton.setTypeface(IosLoginFont.regular());
        cancelButton.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 19.0f);
        cancelButton.setTextColor(theme.itemAccentColor);
        cancelButton.setGravity(Gravity.CENTER);
        cancelButton.setIncludeFontPadding(false);
        cancelButton.setSingleLine(true);
        cancelButton.setText(strings.loginEdit());
        cancelButton.setContentDescription(strings.loginEdit());
        cancelButton.setOnClickListener(v -> {
            if (!dismissing) {
                dismissing = true;
                if (cancel != null) cancel.run();
            }
        });
        addView(cancelButton, new FrameLayout.LayoutParams(0, 0));

        proceedNode = new SolidRoundedButtonNode(context, strings.loginContinue(), theme, 50.0f, 25.0f);
        proceedNode.pressed = () -> {
            if (proceed != null) proceed.run();
        };
        addView(proceedNode, new FrameLayout.LayoutParams(0, 0));
    }

    private TextView createLargeText() {
        TextView view = new TextView(getContext());
        view.setTypeface(IosLoginFont.bold());
        view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, fontSize);
        view.setFontFeatureSettings("tnum");
        view.setTextColor(theme.itemPrimaryTextColor);
        view.setIncludeFontPadding(false);
        view.setSingleLine(true);
        view.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        return view;
    }

    /** containerLayoutUpdated(_:transition:) L1083-1161. */
    /** ConfirmationController.Node.inProgress didSet L820-828. */
    public void setInProgress(boolean value) {
        if (inProgress != value) {
            inProgress = value;
            if (inProgress) {
                proceedNode.transitionToProgress();
            } else {
                proceedNode.transitionFromProgress();
            }
        }
    }

    public void containerLayoutUpdated(float widthPx, float heightPx) {
        float sideInset = AndroidUtilities.dpf2(8.0f);
        float innerInset = AndroidUtilities.dpf2(18.0f);
        float spacing = AndroidUtilities.dpf2(10.0f);
        float maximumWidth = Math.min(AndroidUtilities.dpf2(430.0f), widthPx);
        float bandWidth = widthPx;
        float maxWidth = bandWidth - AndroidUtilities.dpf2(20.0f);

        layoutChild(dimNode, -widthPx, 0, widthPx * 3.0f, heightPx);

        float cardW = maximumWidth - sideInset * 2.0f;
        float cardH = AndroidUtilities.dpf2(243.0f);
        float widthDp = widthPx / AndroidUtilities.density;
        float originY;
        if (widthDp >= 600.0f) {
            originY = (float) Math.floor((heightPx - cardH) / 2.0f);
        } else {
            // Modern phones have on-screen navigation / a notch / dynamic island.
            originY = heightPx - cardH - AndroidUtilities.dpf2(260.0f);
        }
        cardX = (float) Math.floor((bandWidth - cardW) / 2.0f);
        cardY = originY;
        cardW = cardW;
        cardH = cardH;
        layoutChild(backgroundNode, cardX, cardY, cardW, cardH);

        if (!didLayout) {
            didLayout = true;
            float f = 34.0f;
            if (widthDp < 375.0f) {
                f = 30.0f;
            }
            TextView measure = createLargeText();
            measure.setTextSize(TypedValue.COMPLEX_UNIT_DIP, f);
            measure.setText(code + " " + number);
            measure.measure(MeasureSpec.makeMeasureSpec(AndroidUtilities.dp2(1000.0f), MeasureSpec.AT_MOST),
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            if (measure.getMeasuredWidth() > maxWidth) {
                f = (float) Math.floor(0.8 * f);
            }
            fontSize = f;
            codeTargetNode.setTextSize(TypedValue.COMPLEX_UNIT_DIP, fontSize);
            phoneTargetNode.setTextSize(TypedValue.COMPLEX_UNIT_DIP, fontSize);
            phoneTargetNode.setLetterSpacing(1.6f / fontSize);
        }

        codeTargetNode.measure(MeasureSpec.makeMeasureSpec((int) maxWidth, MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        phoneTargetNode.measure(MeasureSpec.makeMeasureSpec(Math.max(0, (int) (maxWidth - codeTargetNode.getMeasuredWidth() - spacing)), MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        float codeW = codeTargetNode.getMeasuredWidth();
        float codeH = codeTargetNode.getMeasuredHeight();
        float numberW = phoneTargetNode.getMeasuredWidth();
        float numberH = phoneTargetNode.getMeasuredHeight();
        float totalW = codeW + numberW + spacing;

        float codeX = (float) Math.floor((cardW - totalW) / 2.0f);
        float rowY = AndroidUtilities.dpf2(30.0f);
        layoutChild(codeTargetNode, cardX + codeX, cardY + rowY, codeW, codeH);
        layoutChild(phoneTargetNode, cardX + codeX + codeW + spacing, cardY + rowY, numberW, numberH);

        textNode.measure(MeasureSpec.makeMeasureSpec((int) cardW, MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        float textW = textNode.getMeasuredWidth();
        float textH = textNode.getMeasuredHeight();
        layoutChild(textNode,
                cardX + (float) Math.floor((cardW - textW) / 2.0f),
                cardY + AndroidUtilities.dpf2(88.0f), textW, textH);

        float proceedW = cardW - innerInset * 2.0f;
        float proceedH = AndroidUtilities.dpf2(50.0f);
        layoutChild(proceedNode,
                cardX + innerInset, cardY + cardH - proceedH - innerInset, proceedW, proceedH);

        cancelButton.measure(MeasureSpec.makeMeasureSpec((int) cardW, MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        float cancelW = cancelButton.getMeasuredWidth();
        float cancelH = cancelButton.getMeasuredHeight();
        layoutChild(cancelButton,
                cardX + (float) Math.floor((cardW - cancelW) / 2.0f),
                cardY + cardH - proceedH - innerInset - cancelH - AndroidUtilities.dpf2(25.0f),
                cancelW, cancelH);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        containerLayoutUpdated(r - l, b - t);
    }

    private Rect relativeFrame(View view) {
        Rect global = new Rect();
        Rect self = new Rect();
        view.getGlobalVisibleRect(global);
        getGlobalVisibleRect(self);
        global.offset(-self.left, -self.top);
        return global;
    }

    /**
     * animateIn(codeNode:numberNode:buttonNode:) L971-1025.
     * Shared-element transition with 0.25s duration.
     */
    public void animateIn(View codeNode, View numberNode, View buttonNode, Runnable onComplete) {
        if (getWidth() == 0) {
            if (onComplete != null) onComplete.run();
            return;
        }
        Rect codeFrame = relativeFrame(codeNode);
        Rect numberFrame = relativeFrame(numberNode);
        Rect buttonFrame = relativeFrame(buttonNode);
        codeNode.setVisibility(INVISIBLE);
        numberNode.setVisibility(INVISIBLE);
        buttonNode.setVisibility(INVISIBLE);

        addSharedElementAnimations(codeFrame, numberFrame, buttonFrame, true, () -> {
            codeNode.setVisibility(VISIBLE);
            numberNode.setVisibility(VISIBLE);
            buttonNode.setVisibility(VISIBLE);
            if (onComplete != null) onComplete.run();
        });
    }

    /** animateOut(codeNode:numberNode:buttonNode:completion:) L1027-1081. */
    public void animateOut(View codeNode, View numberNode, View buttonNode, Runnable completion) {
        if (getWidth() == 0) {
            if (completion != null) completion.run();
            return;
        }
        Rect codeFrame = relativeFrame(codeNode);
        Rect numberFrame = relativeFrame(numberNode);
        Rect buttonFrame = relativeFrame(buttonNode);
        addSharedElementAnimations(codeFrame, numberFrame, buttonFrame, false, () -> {
            codeNode.setVisibility(VISIBLE);
            numberNode.setVisibility(VISIBLE);
            buttonNode.setVisibility(VISIBLE);
            if (completion != null) completion.run();
        });
    }

    private void addSharedElementAnimations(Rect codeFrame, Rect numberFrame, Rect buttonFrame,
                                            boolean entering, Runnable completion) {
        long duration = 250L;
        ValueAnimator animator = ValueAnimator.ofFloat(0.0f, 1.0f);
        animator.setDuration(duration);
        animator.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            float inv = entering ? t : 1.0f - t;
            dimNode.setAlpha(inv);

            float bgFromX = cardX + AndroidUtilities.dpf2(6.0f);
            float bgFromY = entering ? codeFrame.top : cardY;
            float bgFromW = cardW - AndroidUtilities.dpf2(12.0f);
            float bgFromH = entering ? (buttonFrame.bottom + AndroidUtilities.dpf2(18.0f) - codeFrame.top) : cardH;
            float bgToX = entering ? cardX : bgFromX;
            float bgToY = entering ? cardY : bgFromY;
            float bgToW = entering ? cardW : bgFromW;
            float bgToH = entering ? cardH : bgFromH;
            float bgAlpha = entering ? Math.min(1.0f, t * 10.0f) : Math.max(0.0f, 1.0f - Math.max(0.0f, t - 0.4f) / 0.6f);
            layoutChild(backgroundNode,
                    bgFromX + (bgToX - bgFromX) * inv,
                    bgFromY + (bgToY - bgFromY) * inv,
                    bgFromW + (bgToW - bgFromW) * inv,
                    bgFromH + (bgToH - bgFromH) * inv);
            backgroundNode.setAlpha(bgAlpha);

            float targetScale = codeTargetNode.getTextSize() > 0 ? 1.0f : 1.0f;
            applySharedText(codeTargetNode, codeFrame, entering, t, targetScale);
            applySharedText(phoneTargetNode, numberFrame, entering, t, targetScale);
            applyAlphaScale(textNode, entering, t, -AndroidUtilities.dpf2(100.0f), -AndroidUtilities.dpf2(45.0f));
            applyAlphaScale(cancelButton, entering, t, -AndroidUtilities.dpf2(100.0f), -AndroidUtilities.dpf2(70.0f));
        });
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                dimNode.setAlpha(1.0f);
                backgroundNode.setAlpha(1.0f);
                textNode.setAlpha(1.0f);
                textNode.setScaleX(1.0f);
                textNode.setScaleY(1.0f);
                cancelButton.setAlpha(1.0f);
                cancelButton.setScaleX(1.0f);
                cancelButton.setScaleY(1.0f);
                codeTargetNode.setAlpha(1.0f);
                phoneTargetNode.setAlpha(1.0f);
                containerLayoutUpdated(getWidth(), getHeight());
                if (completion != null) completion.run();
            }
        });
        animator.start();
    }

    private void applySharedText(TextView target, Rect sourceFrame, boolean entering, float t, float unused) {
        float scale = entering ? 0.5f + 0.5f * t : 1.0f - 0.5f * t;
        target.setAlpha(entering ? t : 1.0f - t);
        target.setScaleX(scale);
        target.setScaleY(scale);
        float dx = (sourceFrame.centerX() - (target.getLeft() + target.getWidth() / 2.0f)) * (1.0f - t);
        float dy = (sourceFrame.centerY() - (target.getTop() + target.getHeight() / 2.0f)) * (1.0f - t);
        target.setTranslationX(dx);
        target.setTranslationY(dy);
    }

    private void applyAlphaScale(View view, boolean entering, float t, float offsetX, float offsetY) {
        view.setAlpha(entering ? t : 1.0f - t);
        float scale = entering ? 0.5f + 0.5f * t : 1.0f - 0.5f * t;
        view.setScaleX(scale);
        view.setScaleY(scale);
        float k = entering ? 1.0f - t : t;
        view.setTranslationX(offsetX * k);
        view.setTranslationY(offsetY * k);
    }

    private static void layoutChild(View view, float x, float y, float w, float h) {
        int ix = Math.round(x);
        int iy = Math.round(y);
        int iw = Math.max(0, Math.round(w));
        int ih = Math.max(0, Math.round(h));
        if (view.getWidth() != iw || view.getHeight() != ih || view.getLeft() != ix || view.getTop() != iy) {
            view.layout(ix, iy, ix + iw, iy + ih);
        }
    }
}
