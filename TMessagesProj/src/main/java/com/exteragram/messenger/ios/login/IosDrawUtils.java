package com.exteragram.messenger.ios.login;

import android.graphics.Path;
import android.graphics.RectF;

/** Shared drawing helpers for the iOS 13.5 authorization views. */
public final class IosDrawUtils {
    private IosDrawUtils() {}

    /** UIScreenPixel = 1.0 / UIScreen.main.scale, expressed in dp. */
    public static float screenPixelDp() {
        return 1.0f / android.content.res.Resources.getSystem().getDisplayMetrics().density;
    }

    /**
     * iOS CALayer.cornerCurve = .continuous (used by SolidRoundedButtonNode and
     * PhoneConfirmationController.Node.backgroundNode with cornerRadius 42).
     * Approximates Apple's continuous corner with cubic Bezier control points at
     * 0.62 * radius instead of the circular 0.55228475 * radius.
     */
    public static void addContinuousRoundRect(Path path, RectF rect, float radius) {
        float r = Math.min(radius, Math.min(rect.width(), rect.height()) / 2.0f);
        float c = r * 0.62f;
        float left = rect.left;
        float top = rect.top;
        float right = rect.right;
        float bottom = rect.bottom;
        path.moveTo(left + r, top);
        path.lineTo(right - r, top);
        path.cubicTo(right - r + c, top, right, top + r - c, right, top + r);
        path.lineTo(right, bottom - r);
        path.cubicTo(right, bottom - r + c, right - r + c, bottom, right - r, bottom);
        path.lineTo(left + r, bottom);
        path.cubicTo(left + r - c, bottom, left, bottom - r + c, left, bottom - r);
        path.lineTo(left, top + r);
        path.cubicTo(left, top + r - c, left + r - c, top, left + r, top);
        path.close();
    }
}
