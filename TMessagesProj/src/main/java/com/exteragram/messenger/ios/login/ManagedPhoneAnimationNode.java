package com.exteragram.messenger.ios.login;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.widget.FrameLayout;

import androidx.core.content.ContextCompat;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;

/**
 * Exact port of {@code ManagedPhoneAnimationNode} (Telegram-iOS release-13.5,
 * submodules/AuthorizationUI/Sources/AuthorizationSequencePhoneEntryControllerNode.swift L1275-1336).
 *
 * size 100x100, plate at (27, 38, 46, 32) with #c30023,
 * nine 15x10 keys at (28, 38) + {(0,0),(15,0),(30,0),(0,10),(15,10),(30,10),(0,21),(15,21),(30,21)},
 * static trackTo(IntroPhone, frame 0..0), highlight black 0.4 fading 0.16s,
 * scale keyframes [0.75, 0.5, 0.75, 1.0] over 0.16s.
 */
public final class ManagedPhoneAnimationNode extends FrameLayout {
    private static final float[] OFFSET_X = {0.0f, 15.0f, 30.0f, 0.0f, 15.0f, 30.0f, 0.0f, 15.0f, 30.0f};
    private static final float[] OFFSET_Y = {0.0f, 0.0f, 0.0f, 10.0f, 10.0f, 10.0f, 21.0f, 21.0f, 21.0f};

    private final Paint platePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final PhoneKeyNode[] nodes = new PhoneKeyNode[9];

    public ManagedPhoneAnimationNode(Context context) {
        super(context);
        setWillNotDraw(false);
        setClickable(false);
        platePaint.setColor(IosLoginTheme.PHONE_PLATE_COLOR);
        platePaint.setStyle(Paint.Style.FILL);

        android.graphics.drawable.Drawable image = ContextCompat.getDrawable(context, R.drawable.ios_login_keypad);
        android.graphics.drawable.Drawable highlightedImage = PhoneKeyNode.createHighlightedDrawable(context);
        for (int i = 0; i < 9; i++) {
            PhoneKeyNode key = new PhoneKeyNode(context, OFFSET_X[i], OFFSET_Y[i], image, highlightedImage);
            nodes[i] = key;
            addView(key, new FrameLayout.LayoutParams(0, 0));
        }
    }

    /** animate(num:) L1329-1335. */
    public void animate(int num) {
        if (num == 0) {
            return;
        }
        int index = Math.max(0, Math.min(nodes.length - 1, num - 1));
        nodes[index].animatePress();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int size = AndroidUtilities.dp2(100.0f);
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int keyW = AndroidUtilities.dp2(15.0f);
        int keyH = AndroidUtilities.dp2(10.0f);
        int baseX = AndroidUtilities.dp2(28.0f);
        int baseY = AndroidUtilities.dp2(38.0f);
        for (int i = 0; i < 9; i++) {
            int x = baseX + AndroidUtilities.dp2(OFFSET_X[i]);
            int y = baseY + AndroidUtilities.dp2(OFFSET_Y[i]);
            nodes[i].layout(x, y, x + keyW, y + keyH);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawRect(
                AndroidUtilities.dpf2(27.0f), AndroidUtilities.dpf2(38.0f),
                AndroidUtilities.dpf2(27.0f + 46.0f), AndroidUtilities.dpf2(38.0f + 32.0f),
                platePaint);
    }
}
