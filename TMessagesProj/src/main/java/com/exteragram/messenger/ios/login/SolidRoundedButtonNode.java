package com.exteragram.messenger.ios.login;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;

/**
 * Exact port of {@code SolidRoundedButtonNode} (Telegram-iOS release-13.5,
 * submodules/SolidRoundedButtonNode/Sources/SolidRoundedButtonNode.swift) restricted to the
 * configuration used by the phone-entry screen:
 *   title "Continue", font .bold / 17pt (Font.semibold(17)), height 50, cornerRadius 25,
 *   glass false, progressType .embedded, highlight 0.55 -> 1.0 over 0.2s,
 *   embedded spinner diameter = height - 22 = 28, lineWidth 3, title fade 0.2s.
 *
 * Source lines: init L350-440, highlight L409-437, updateColors L643-689,
 * updateLayout L696-790, transitionToProgress L869-932, transitionFromProgress L934-970.
 */
public final class SolidRoundedButtonNode extends FrameLayout {
    private final IosLoginTheme theme;
    private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path backgroundPath = new Path();
    private final RectF backgroundRect = new RectF();
    private final TextView titleView;

    private String title;
    private boolean isEnabled = true;
    private boolean highlightEnabled = true;
    private boolean inProgress = false;
    private float contentAlpha = 1.0f;
    private float progressAlpha = 0.0f;
    private float progressRotation = 0.0f;
    private ValueAnimator highlightAnimator;
    private ValueAnimator progressAnimator;
    private ValueAnimator colorFadeAnimator;

    public Runnable pressed;

    private final float buttonHeight;
    private final float buttonCornerRadius;
    private final float fontSize;

    public SolidRoundedButtonNode(Context context, String title, IosLoginTheme theme, float height, float cornerRadius) {
        super(context);
        this.theme = theme;
        this.title = title;
        this.buttonHeight = height;
        this.buttonCornerRadius = cornerRadius;
        this.fontSize = 17.0f;

        setWillNotDraw(false);
        setClickable(true);

        backgroundPaint.setStyle(Paint.Style.FILL);
        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(AndroidUtilities.dpf2(3.0f));
        progressPaint.setStrokeCap(Paint.Cap.ROUND);

        titleView = new TextView(context);
        titleView.setTypeface(IosLoginFont.semibold());
        titleView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, fontSize);
        titleView.setGravity(android.view.Gravity.CENTER);
        titleView.setSingleLine(true);
        titleView.setIncludeFontPadding(false);
        titleView.setClickable(false);
        addView(titleView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        updateColors(false);
        setOnClickListener(v -> {
            if (isEnabled && !inProgress && pressed != null) {
                pressed.run();
            }
        });
        setOnTouchListener((v, event) -> {
            if (!isEnabled || !highlightEnabled || inProgress) {
                return false;
            }
            switch (event.getAction()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    setHighlighted(true);
                    return false;
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL:
                    setHighlighted(false);
                    return false;
                default:
                    return false;
            }
        });
    }

    private void setHighlighted(boolean highlighted) {
        if (highlightAnimator != null) {
            highlightAnimator.cancel();
            highlightAnimator = null;
        }
        if (highlighted) {
            contentAlpha = 0.55f;
            applyContentAlpha();
            invalidate();
        } else if (contentAlpha > 0.0f) {
            contentAlpha = 1.0f;
            applyContentAlpha();
            highlightAnimator = ValueAnimator.ofFloat(0.55f, 1.0f);
            highlightAnimator.setDuration(200);
            highlightAnimator.addUpdateListener(a -> {
                contentAlpha = (float) a.getAnimatedValue();
                applyContentAlpha();
                invalidate();
            });
            highlightAnimator.start();
        }
    }

    private void applyContentAlpha() {
        titleView.setAlpha(contentAlpha);
        invalidate();
    }

    /** updateColors(animated:) L643-689. */
    private void updateColors(boolean animated) {
        if (animated) {
            fadeColors();
        }
        int bg = isEnabled ? theme.buttonBackgroundColor() : theme.buttonDisabledBackgroundColor();
        int fg = isEnabled ? theme.buttonForegroundColor() : theme.buttonDisabledForegroundColor();
        backgroundPaint.setColor(bg);
        titleView.setTextColor(fg);
        titleView.setText(title == null ? "" : title);
        invalidate();
    }

    /** The 0.2s snapshot cross-fade on enabled color changes (updateColors L644-651). */
    private void fadeColors() {
        if (colorFadeAnimator != null) {
            colorFadeAnimator.cancel();
        }
        final Paint snapshotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        snapshotPaint.setColor(backgroundPaint.getColor());
        colorFadeAnimator = ValueAnimator.ofFloat(1.0f, 0.0f);
        colorFadeAnimator.setDuration(200);
        colorFadeAnimator.addUpdateListener(a -> {
            // The fading snapshot is drawn over the new background in dispatchDraw.
            snapshotAlpha = (float) a.getAnimatedValue();
            snapshotColor = snapshotPaint.getColor();
            invalidate();
        });
        colorFadeAnimator.start();
    }

    private float snapshotAlpha = 0.0f;
    private int snapshotColor = 0;

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = Math.round(AndroidUtilities.dpf2(buttonHeight));
        setMeasuredDimension(width, height);
        titleView.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        titleView.layout(0, 0, r - l, b - t);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float radius = AndroidUtilities.dpf2(buttonCornerRadius);
        backgroundRect.set(0, 0, w, h);
        backgroundPath.reset();
        IosDrawUtils.addContinuousRoundRect(backgroundPath, backgroundRect, radius);
        canvas.drawPath(backgroundPath, backgroundPaint);

        if (snapshotAlpha > 0.0f) {
            int saved = backgroundPaint.getColor();
            backgroundPaint.setColor(snapshotColor);
            canvas.drawPath(backgroundPath, backgroundPaint);
            backgroundPaint.setColor(saved);
        }

        if (progressAlpha > 0.0f) {
            float diameter = AndroidUtilities.dpf2(buttonHeight - 22.0f);
            float cx = w / 2.0f;
            float cy = h / 2.0f;
            float arcRadius = (diameter - AndroidUtilities.dpf2(3.0f)) / 2.0f;
            float start = progressRotation;
            progressPaint.setColor(isEnabled ? theme.buttonForegroundColor() : theme.buttonDisabledForegroundColor());
            progressPaint.setAlpha((int) (255 * progressAlpha));
            for (int i = 0; i < 4; i++) {
                float a0 = start + i * 90.0f;
                canvas.drawArc(cx - arcRadius, cy - arcRadius, cx + arcRadius, cy + arcRadius,
                        a0, 40.0f, false, progressPaint);
            }
            progressPaint.setAlpha(255);
        }
    }

    @Override
    public void setEnabled(boolean enabled) {
        if (this.isEnabled != enabled) {
            this.isEnabled = enabled;
            updateColors(true);
        }
        super.setEnabled(enabled);
    }

    public void setTitle(String title) {
        if (this.title == null ? title != null : !this.title.equals(title)) {
            this.title = title;
            updateColors(false);
        }
    }

    /** animateTitle(to:) L504-519. */
    public void animateTitleTo(String newTitle) {
        fadeColors();
        setTitle(newTitle);
        setEnabled(false);
    }

    /** transitionToProgress() L869-932 (.embedded). */
    public void transitionToProgress() {
        if (inProgress) {
            return;
        }
        inProgress = true;
        setClickable(false);

        progressAlpha = 0.0f;
        progressRotation = 0.0f;
        ValueAnimator fade = ValueAnimator.ofFloat(0.0f, 1.0f);
        fade.setDuration(200);
        fade.addUpdateListener(a -> {
            progressAlpha = (float) a.getAnimatedValue();
            invalidate();
        });
        fade.start();

        progressAnimator = ValueAnimator.ofFloat(0.0f, 360.0f);
        progressAnimator.setDuration(1000);
        progressAnimator.setRepeatCount(ValueAnimator.INFINITE);
        progressAnimator.setInterpolator(new LinearInterpolator());
        progressAnimator.addUpdateListener(a -> {
            progressRotation = (float) a.getAnimatedValue();
            invalidate();
        });
        progressAnimator.start();

        contentAlpha = 0.0f;
        titleView.setAlpha(0.0f);
        invalidate();
    }

    /** transitionFromProgress() L934-970 (.embedded). */
    public void transitionFromProgress() {
        if (!inProgress) {
            return;
        }
        inProgress = false;
        setClickable(true);
        if (progressAnimator != null) {
            progressAnimator.cancel();
            progressAnimator = null;
        }
        ValueAnimator fadeOut = ValueAnimator.ofFloat(1.0f, 0.0f);
        fadeOut.setDuration(200);
        fadeOut.addUpdateListener(a -> {
            progressAlpha = (float) a.getAnimatedValue();
            invalidate();
        });
        fadeOut.start();

        contentAlpha = 1.0f;
        titleView.setAlpha(1.0f);
        invalidate();
    }
}
