package com.exteragram.messenger.ios.login;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;

/**
 * Exact port of {@code ContactSyncNode} (Telegram-iOS release-13.5,
 * submodules/AuthorizationUI/Sources/AuthorizationSequencePhoneEntryControllerNode.swift L270-306)
 * and {@code SwitchNode} (submodules/Display/Source/SwitchNode.swift L20-104).
 */
public final class ContactSyncNode extends FrameLayout {
    private final IosLoginTheme theme;
    private final TextView titleView;
    public final IosSwitchView switchNode;

    public ContactSyncNode(Context context, IosLoginTheme theme, IosLoginStrings strings) {
        super(context);
        this.theme = theme;

        titleView = new TextView(context);
        titleView.setSingleLine(true);
        titleView.setTypeface(IosLoginFont.regular());
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17.0f);
        titleView.setTextColor(theme.itemPrimaryTextColor);
        titleView.setText(strings.privacyContactsSync());
        titleView.setIncludeFontPadding(false);
        titleView.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        addView(titleView, new FrameLayout.LayoutParams(0, 0));

        switchNode = new IosSwitchView(context, theme);
        switchNode.setOn(true);
        addView(switchNode, new FrameLayout.LayoutParams(0, 0));
    }

    /** updateLayout(width:) L290-305. */
    public void updateLayout(float widthPx) {
        float switchW = AndroidUtilities.dpf2(51.0f);
        float switchH = AndroidUtilities.dpf2(31.0f);
        float inset = AndroidUtilities.dpf2(24.0f);

        float titleMaxW = widthPx - switchW - inset * 2.0f - AndroidUtilities.dpf2(8.0f);
        titleView.measure(MeasureSpec.makeMeasureSpec(Math.max(0, (int) titleMaxW), MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        int titleW = titleView.getMeasuredWidth();
        int titleH = titleView.getMeasuredHeight();
        float height = AndroidUtilities.dpf2(40.0f);

        int x = AndroidUtilities.dp2(24.0f);
        int y = (int) Math.floor((height - titleH) / 2.0f);
        titleView.layout(x, y, x + titleW, y + titleH);

        int sx = Math.round(widthPx - inset - switchW);
        int sy = (int) Math.floor((height - switchH) / 2.0f);
        switchNode.layout(sx, sy, sx + Math.round(switchW), sy + Math.round(switchH));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        setMeasuredDimension(width, AndroidUtilities.dp2(40.0f));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        updateLayout(r - l);
    }

    /** UISwitch with SwitchNode's frameColor / onTintColor / handleColor / 51x31 size. */
    public static final class IosSwitchView extends View {
        private final IosLoginTheme theme;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean isOn = false;
        private float position = 0.0f;
        private ValueAnimator animator;

        public IosSwitchView(Context context, IosLoginTheme theme) {
            super(context);
            this.theme = theme;
            setClickable(true);
            setOnClickListener(v -> setOn(!isOn, true));
        }

        public boolean isOn() {
            return isOn;
        }

        public void setOn(boolean on) {
            setOn(on, false);
        }

        public void setOn(boolean on, boolean animated) {
            if (this.isOn == on && animator == null) {
                return;
            }
            this.isOn = on;
            if (animator != null) {
                animator.cancel();
                animator = null;
            }
            float target = on ? 1.0f : 0.0f;
            if (animated) {
                animator = ValueAnimator.ofFloat(position, target);
                animator.setDuration(250);
                animator.addUpdateListener(a -> {
                    position = (float) a.getAnimatedValue();
                    invalidate();
                });
                animator.start();
            } else {
                position = target;
                invalidate();
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            float r = h / 2.0f;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(isOn || position > 0.5f ? theme.switchContentColor : theme.switchFrameColor);
            RectF rect = new RectF(0, 0, w, h);
            canvas.drawRoundRect(rect, r, r, paint);

            float handleSize = h - 4.0f;
            float handleX = 2.0f + (w - handleSize - 4.0f) * position;
            paint.setColor(theme.switchHandleColor);
            canvas.drawCircle(handleX + handleSize / 2.0f, h / 2.0f, handleSize / 2.0f, paint);
        }
    }
}
