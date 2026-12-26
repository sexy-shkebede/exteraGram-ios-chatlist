package com.exteragram.messenger.ios.login;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.widget.FrameLayout;

import androidx.core.content.ContextCompat;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;

/**
 * Exact port of {@code PhoneKeyNode} (Telegram-iOS release-13.5,
 * submodules/AuthorizationUI/Sources/AuthorizationSequencePhoneEntryControllerNode.swift L1227-1273).
 *
 * clipsToBounds = true, imageNode.frame = (-offset.x, -offset.y, image.size),
 * animatePress(): highlighted overlay fading 1.0 -> 0.0 over 0.16s and
 * transform.scale keyframes [0.75, 0.5, 0.75, 1.0] over 0.16s.
 */
public final class PhoneKeyNode extends FrameLayout {
    private final Drawable image;
    private final Drawable highlightedImage;
    private final float offsetX;
    private final float offsetY;
    private final Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float highlightAlpha = 0.0f;
    private ValueAnimator highlightAnimator;
    private ValueAnimator scaleAnimator;
    private float scale = 1.0f;

    public PhoneKeyNode(Context context, float offsetX, float offsetY, Drawable image, Drawable highlightedImage) {
        super(context);
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.image = image;
        this.highlightedImage = highlightedImage;
        setWillNotDraw(false);
        setClipChildren(true);
        setClickable(false);
    }

    /** animatePress() L1253-1272. */
    public void animatePress() {
        if (highlightAlpha > 0.0f && highlightAnimator != null && highlightAnimator.isRunning()) {
            return;
        }
        if (highlightAnimator != null) {
            highlightAnimator.cancel();
        }
        highlightAlpha = 1.0f;
        highlightAnimator = ValueAnimator.ofFloat(1.0f, 0.0f);
        highlightAnimator.setDuration(160);
        highlightAnimator.addUpdateListener(a -> {
            highlightAlpha = (float) a.getAnimatedValue();
            invalidate();
        });
        highlightAnimator.start();

        // CAKeyframeAnimation transform.scale values [0.75, 0.5, 0.75, 1.0], 0.16s.
        if (scaleAnimator != null) {
            scaleAnimator.cancel();
        }
        scaleAnimator = ValueAnimator.ofFloat(0.75f, 0.5f, 0.75f, 1.0f);
        scaleAnimator.setDuration(160);
        scaleAnimator.addUpdateListener(a -> {
            scale = (float) a.getAnimatedValue();
            setScaleX(scale);
            setScaleY(scale);
        });
        scaleAnimator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float imageW = AndroidUtilities.dpf2(46.0f);
        float imageH = AndroidUtilities.dpf2(32.0f);
        int left = Math.round(-AndroidUtilities.dpf2(offsetX));
        int top = Math.round(-AndroidUtilities.dpf2(offsetY));
        if (image != null) {
            image.setBounds(left, top, left + Math.round(imageW), top + Math.round(imageH));
            image.draw(canvas);
        }
        if (highlightAlpha > 0.0f) {
            highlightPaint.setAlpha((int) (255 * 0.4f * highlightAlpha));
            highlightPaint.setColor(Color.BLACK);
            canvas.drawRect(0, 0, getWidth(), getHeight(), highlightPaint);
        }
    }

    /** Creates the exact highlighted image: black 0.4 tint of Settings/Keypad. */
    public static Drawable createHighlightedDrawable(Context context) {
        Drawable d = ContextCompat.getDrawable(context, R.drawable.ios_login_keypad);
        if (d != null) {
            d = d.mutate();
            d.setColorFilter(new PorterDuffColorFilter(Color.argb(102, 0, 0, 0), PorterDuff.Mode.SRC_IN));
        }
        return d;
    }
}
