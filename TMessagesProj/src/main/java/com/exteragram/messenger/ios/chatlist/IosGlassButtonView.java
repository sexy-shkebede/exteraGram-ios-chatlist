package com.exteragram.messenger.ios.chatlist;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/**
 * Android port of the iOS 13.5 chat-list navigation bar glass button:
 *   submodules/TelegramUI/Components/NavigationBarComponent/Sources/NavigationBarComponent.swift (L850-880:
 *     frame 44pt tall, cornerRadius = height * 0.5 -> 22pt circle for one button; press scale on the capsule)
 *   submodules/TelegramUI/Components/GlassBarButtonComponent/Sources/GlassBarButtonComponent.swift
 *   submodules/TelegramUI/Components/ChatList/ChatListV2Screen/Sources/ChatListV2HeaderModel.swift (L711-716:
 *     rightButton id "compose", icon "Chat List/ComposeIcon", tint .accent; L628-634: story button "AddStoryIcon")
 *
 * One button = a 44 x 44pt circle (radius 22) with the translucent "glass" fill, a 1px light rim and the icon in
 * theme.itemAccentColor. Pressing scales the capsule down and back up with a spring-like curve, as the iOS glass
 * capsule does.
 */
public class IosGlassButtonView extends View {

    public enum Icon { COMPOSE, ADD_STORY, PROXY, EDIT, DONE }

    private static final float SIZE_DP = IosChatMetrics.NAV_BUTTON_CONTAINER_HEIGHT; // 44
    private static final long PRESS_IN_MS = 120L;
    private static final long PRESS_OUT_MS = 220L;
    private static final float PRESSED_SCALE = 0.88f;

    private Icon icon = Icon.COMPOSE;
    private IosChatTheme theme = IosChatTheme.day();
    private final float density;
    private float press = 1f;
    private ValueAnimator pressAnimator;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rectF = new RectF();

    public IosGlassButtonView(Context context) {
        this(context, Icon.COMPOSE);
    }

    public IosGlassButtonView(Context context, Icon icon) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        this.icon = icon;
        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(px(0.5f));
        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setStrokeCap(Paint.Cap.ROUND);
        iconPaint.setStrokeJoin(Paint.Join.ROUND);
        textPaint.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        textPaint.setTextAlign(Paint.Align.CENTER);
        setClickable(true);
        setFocusable(true);
        setContentDescription(icon == Icon.COMPOSE ? "New message" : icon.name());
    }

    public void setTheme(IosChatTheme theme) {
        this.theme = theme;
        invalidate();
    }

    public void setIcon(Icon icon) {
        this.icon = icon;
        invalidate();
    }

    public Icon getIcon() {
        return icon;
    }

    private float px(float dp) {
        return dp * density;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int size = (int) Math.ceil(px(SIZE_DP));
        setMeasuredDimension(resolveSize(size, widthMeasureSpec), resolveSize(size, heightMeasureSpec));
    }

    // ------------------------------------------------------------------ press animation (glass capsule scale)

    private void animatePress(float target, long duration) {
        if (pressAnimator != null) pressAnimator.cancel();
        pressAnimator = ValueAnimator.ofFloat(press, target);
        pressAnimator.setDuration(duration);
        pressAnimator.setInterpolator(new DecelerateInterpolator(2f));
        pressAnimator.addUpdateListener(a -> {
            press = (float) a.getAnimatedValue();
            invalidate();
        });
        pressAnimator.start();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                animatePress(PRESSED_SCALE, PRESS_IN_MS);
                break;
            case MotionEvent.ACTION_UP:
                animatePress(1f, PRESS_OUT_MS);
                performClick();
                break;
            case MotionEvent.ACTION_CANCEL:
                animatePress(1f, PRESS_OUT_MS);
                break;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        return super.performClick();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (pressAnimator != null) {
            pressAnimator.cancel();
            pressAnimator = null;
        }
    }

    // ------------------------------------------------------------------ drawing

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        final float s = px(SIZE_DP);
        final float cx = getWidth() / 2f;
        final float cy = getHeight() / 2f;
        final float r = s / 2f; // cornerRadius = height * 0.5 (NavigationBarComponent L864)

        canvas.save();
        canvas.scale(press, press, cx, cy);

        // glass capsule fill: light translucent white in Day, dark translucent grey in Night
        rectF.set(cx - r, cy - r, cx + r, cy + r);
        if (theme.dark) {
            fillPaint.setShader(new LinearGradient(0f, cy - r, 0f, cy + r, 0xFF2C2C2E, 0xFF1C1C1E, Shader.TileMode.CLAMP));
            rimPaint.setColor(0x33FFFFFF);
        } else {
            fillPaint.setShader(new LinearGradient(0f, cy - r, 0f, cy + r, 0xE6FFFFFF, 0xCCF2F2F7, Shader.TileMode.CLAMP));
            rimPaint.setColor(0x14000000);
        }
        fillPaint.setAlpha(press < 1f ? 220 : 255);
        canvas.drawRoundRect(rectF, r, r, fillPaint);
        fillPaint.setShader(null);
        fillPaint.setAlpha(255);
        canvas.drawRoundRect(rectF, r, r, rimPaint);

        iconPaint.setColor(theme.itemAccentColor);
        final float iconSize = px(22f);
        final float ix = cx - iconSize / 2f;
        final float iy = cy - iconSize / 2f;

        switch (icon) {
            case COMPOSE:
                // "Chat List/ComposeIcon": rounded square + diagonal pencil in accent tint
                drawComposeIcon(canvas, ix, iy, iconSize);
                break;
            case ADD_STORY:
                // "Chat List/AddStoryIcon": camera outline + lens
                drawStoryIcon(canvas, ix, iy, iconSize);
                break;
            case PROXY:
                drawProxyIcon(canvas, ix, iy, iconSize);
                break;
            case EDIT:
            case DONE:
                textPaint.setColor(theme.itemAccentColor);
                textPaint.setTextSize(px(17f)); // Font.semibold(17) nav bar text button
                String label = icon == Icon.DONE ? "Done" : "Edit";
                Paint.FontMetrics fm = textPaint.getFontMetrics();
                canvas.drawText(label, cx, cy - (fm.ascent + fm.descent) / 2f, textPaint);
                break;
        }
        canvas.restore();
    }

    private void drawComposeIcon(Canvas canvas, float x, float y, float s) {
        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setStrokeWidth(px(1.75f));
        // open rounded square (top-right corner open for the pencil)
        rectF.set(x + s * 0.10f, y + s * 0.14f, x + s * 0.86f, y + s * 0.90f);
        path.reset();
        path.addRoundRect(rectF, s * 0.20f, s * 0.20f, Path.Direction.CW);
        // clip out the top-right corner with a filled background wedge is not possible over a glass fill,
        // so draw the square as an open path instead
        path.reset();
        final float l = x + s * 0.10f, t = y + s * 0.14f, rr = x + s * 0.86f, b = y + s * 0.90f;
        final float c = s * 0.20f;
        path.moveTo(l + c, t);
        path.lineTo(x + s * 0.46f, t);
        path.moveTo(x + s * 0.72f, t + s * 0.02f);
        path.quadTo(rr, t, rr, t + c);
        path.lineTo(rr, b - c);
        path.quadTo(rr, b, rr - c, b);
        path.lineTo(l + c, b);
        path.quadTo(l, b, l, b - c);
        path.lineTo(l, t + c);
        path.quadTo(l, t, l + c, t);
        canvas.drawPath(path, iconPaint);
        // pencil
        iconPaint.setStyle(Paint.Style.FILL);
        path.reset();
        path.moveTo(x + s * 0.48f, y + s * 0.66f);
        path.lineTo(x + s * 0.76f, y + s * 0.36f);
        path.lineTo(x + s * 0.90f, y + s * 0.50f);
        path.lineTo(x + s * 0.62f, y + s * 0.80f);
        path.lineTo(x + s * 0.42f, y + s * 0.86f);
        path.close();
        canvas.drawPath(path, iconPaint);
        // erase the pencil's inner seam with a slash along its axis in accent colour? keep solid silhouette.
    }

    private void drawStoryIcon(Canvas canvas, float x, float y, float s) {
        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setStrokeWidth(px(1.75f));
        // camera body
        rectF.set(x + s * 0.08f, y + s * 0.26f, x + s * 0.92f, y + s * 0.88f);
        canvas.drawRoundRect(rectF, s * 0.16f, s * 0.16f, iconPaint);
        // top bump
        path.reset();
        path.moveTo(x + s * 0.32f, y + s * 0.26f);
        path.lineTo(x + s * 0.38f, y + s * 0.14f);
        path.lineTo(x + s * 0.62f, y + s * 0.14f);
        path.lineTo(x + s * 0.68f, y + s * 0.26f);
        canvas.drawPath(path, iconPaint);
        // lens
        canvas.drawCircle(x + s * 0.50f, y + s * 0.58f, s * 0.17f, iconPaint);
    }

    private void drawProxyIcon(Canvas canvas, float x, float y, float s) {
        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setStrokeWidth(px(1.75f));
        // shield
        path.reset();
        path.moveTo(x + s * 0.50f, y + s * 0.08f);
        path.lineTo(x + s * 0.86f, y + s * 0.22f);
        path.lineTo(x + s * 0.86f, y + s * 0.52f);
        path.quadTo(x + s * 0.82f, y + s * 0.80f, x + s * 0.50f, y + s * 0.94f);
        path.quadTo(x + s * 0.18f, y + s * 0.80f, x + s * 0.14f, y + s * 0.52f);
        path.lineTo(x + s * 0.14f, y + s * 0.22f);
        path.close();
        canvas.drawPath(path, iconPaint);
        // check
        path.reset();
        path.moveTo(x + s * 0.34f, y + s * 0.50f);
        path.lineTo(x + s * 0.46f, y + s * 0.63f);
        path.lineTo(x + s * 0.68f, y + s * 0.38f);
        canvas.drawPath(path, iconPaint);
    }
}
