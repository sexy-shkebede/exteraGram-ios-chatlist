package com.exteragram.messenger.ios.chatlist;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;

/**
 * Android port of the iOS 13.5 chat list row (ChatListItem.swift + ChatListBadgeNode.swift).
 *
 * Every frame comes from {@link IosChatRowLayout} (pure Java port of ChatListItem.swift), every colour from
 * {@link IosChatTheme} (port of PresentationThemeChatList), every size from {@link IosChatMetrics}.
 * Drawing follows ChatListItem.swift's layout apply block: avatar -> title/date -> preview -> badges -> separator.
 */
public class IosChatRowView extends View {

    /** Row content. Data only; all layout/drawing decisions follow the iOS sources. */
    public static final class RowData {
        public CharSequence title = "";
        public CharSequence dateText = "";
        public CharSequence preview = "";
        /** Optional bold author prefix ("Author: ") drawn in authorNameColor, e.g. group chats / channels. */
        public CharSequence authorPrefix;
        public Bitmap avatar;
        public String avatarInitials = "";
        public int avatarColorTop = 0xFF4F91CD;
        public int avatarColorBottom = 0xFF3B73A8;
        public String badgeText;          // null = no badge; "" = blank dot (mention)
        public boolean badgeMuted;        // muted chats use the inactive badge colours
        public boolean badgeMention;      // draws the @ dot instead of digits
        public boolean pinned;
        public boolean muted;
        public boolean verified;
        public boolean secret;
        public boolean draft;
        public boolean online;
        public boolean selected;
        public boolean last;
        public boolean firstWithHeader;
        public boolean hideSeparator;
        public boolean hasStory;
        /** 0 = seen, 1 = unseen, 2 = unseen private (close friends). */
        public int storyState;
        public boolean storyLive;
        /** 0..1 while uploading, <0 = none. */
        public float storyUploadProgress = -1f;
    }

    private final RowData data = new RowData();
    private final IosChatRowLayout layout = new IosChatRowLayout();
    private IosChatTheme theme = IosChatTheme.day();
    private boolean appearsPinned;
    private boolean nextIsPinned;
    private boolean authorShown;

    private final float density;
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final TextPaint titlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint datePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint badgePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint avatarPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rectF = new RectF();

    // badge state (ChatListBadgeNode: containerNode / backgroundNode / textNode)
    private String badgeText;
    private boolean badgeVisible;
    private float badgeScale = 1f;
    private float badgeAlpha = 1f;
    private float badgeWidthDp;
    private ValueAnimator badgeAnimator;
    private float currentAvatarRadiusDp;
    private BitmapShader avatarShader;

    public IosChatRowView(Context context) {
        this(context, 0);
    }

    public IosChatRowView(Context context, int baseDisplaySizeSp) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        if (baseDisplaySizeSp > 0) {
            // caller can pass a scaled base display size; values are dp, mirroring iOS baseDisplaySize in points
            layout.baseDisplaySize = baseDisplaySizeSp;
        }
        Typeface regular = Typeface.create("sans-serif", Typeface.NORMAL);
        Typeface semibold = Typeface.create("sans-serif-medium", Typeface.NORMAL); // closest Android system face to SF semibold
        titlePaint.setTypeface(semibold);
        textPaint.setTypeface(regular);
        datePaint.setTypeface(regular);
        badgePaint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        badgePaint.setFontFeatureSettings("tnum"); // badgeFont: monospacedNumbers (ChatListItem L2605)
        avatarPaint.setTypeface(regular);
        setClickable(true);
        setFocusable(true);
    }

    public void setTheme(IosChatTheme theme) {
        this.theme = theme;
        invalidate();
    }

    public IosChatTheme getTheme() {
        return theme;
    }

    public RowData getData() {
        return data;
    }

    /** Container grouping flags from the list (item.appearsPinned / nextIsPinned). */
    public void setPinGroup(boolean appearsPinned, boolean nextIsPinned) {
        this.appearsPinned = appearsPinned;
        this.nextIsPinned = nextIsPinned;
        requestLayout();
    }

    /** Port of DialogCell.setDialog()-equivalent data update: replaces the content and re-measures. */
    public void setRow(RowData newData, boolean animated) {
        boolean wasEmpty = badgeText == null || badgeText.isEmpty();
        boolean isEmpty = newData.badgeText == null || newData.badgeText.isEmpty();
        String oldBadge = badgeText;
        String newBadge = newData.badgeText;
        boolean bounce = false;
        if (!wasEmpty && !isEmpty && oldBadge != null && newBadge != null) {
            try {
                bounce = Long.parseLong(newBadge) >= Long.parseLong(oldBadge);
            } catch (NumberFormatException ignored) {
                bounce = true;
            }
        }
        copy(newData, data);
        authorShown = data.authorPrefix != null && data.authorPrefix.length() > 0;
        setBadge(newBadge, animated, wasEmpty, isEmpty, bounce, true);
        requestLayout();
        invalidate();
    }

    private static void copy(RowData s, RowData d) {
        d.title = s.title; d.dateText = s.dateText; d.preview = s.preview; d.authorPrefix = s.authorPrefix;
        d.avatar = s.avatar; d.avatarInitials = s.avatarInitials; d.avatarColorTop = s.avatarColorTop;
        d.avatarColorBottom = s.avatarColorBottom; d.badgeText = s.badgeText; d.badgeMuted = s.badgeMuted;
        d.badgeMention = s.badgeMention; d.pinned = s.pinned; d.muted = s.muted; d.verified = s.verified;
        d.secret = s.secret; d.draft = s.draft; d.online = s.online; d.selected = s.selected; d.last = s.last;
        d.firstWithHeader = s.firstWithHeader; d.hideSeparator = s.hideSeparator; d.hasStory = s.hasStory;
        d.storyState = s.storyState; d.storyLive = s.storyLive; d.storyUploadProgress = s.storyUploadProgress;
    }

    /**
     * Port of ChatListBadgeNode's animation (ChatListBadgeNode.swift L124-190):
     *  - appear:    scale 0.0001 -> 1.2 (0.2s), then 1.15 -> 1.0 (0.12s)   [bounce]  /  0.0001 -> 1.0 (0.2s) [no bounce]
     *  - change:    scale 1.0 -> 1.2 (0.12s), then 1.2 -> 1.0 (0.12s)      [bounce and value did not decrease]
     *  - disappear: scale 1.0 -> 0.0001 (0.12s), then hidden
     */
    private void setBadge(String newText, boolean animated, boolean wasEmpty, boolean isEmpty, boolean bounce, boolean allowBounce) {
        cancelBadgeAnimator();
        if (!animated) {
            badgeText = newText;
            badgeVisible = !isEmpty;
            badgeScale = 1f;
            badgeAlpha = 1f;
            invalidate();
            return;
        }
        if (wasEmpty && !isEmpty) {
            badgeText = newText;
            badgeVisible = true;
            badgeAlpha = 1f;
            if (bounce && allowBounce) {
                badgeScale = 0.0001f;
                runScale(0.0001f, 1.2f, 200, () -> runScale(1.15f, 1.0f, 120, null));
            } else {
                badgeScale = 0.0001f;
                runScale(0.0001f, 1.0f, 200, null);
            }
        } else if (!wasEmpty && !isEmpty) {
            badgeText = newText;
            badgeVisible = true;
            badgeAlpha = 1f;
            if (bounce && allowBounce) {
                runScale(1.0f, 1.2f, 120, () -> runScale(1.2f, 1.0f, 120, null));
            } else {
                invalidate();
            }
        } else if (!wasEmpty && isEmpty) {
            if (allowBounce) {
                runScale(1.0f, 0.0001f, 120, () -> {
                    badgeVisible = false;
                    badgeText = null;
                    badgeScale = 0.0001f;
                    invalidate();
                });
            } else {
                badgeVisible = false;
                badgeText = null;
            }
        } else {
            badgeText = newText;
        }
        invalidate();
    }

    private interface EndAction { void run(); }

    private void runScale(float from, float to, long duration, EndAction end) {
        ValueAnimator a = ValueAnimator.ofFloat(from, to);
        a.setDuration(duration);
        a.addUpdateListener(anim -> {
            badgeScale = (float) anim.getAnimatedValue();
            invalidate();
        });
        a.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                if (badgeAnimator == animation) badgeAnimator = null;
                if (end != null) end.run();
            }
        });
        badgeAnimator = a;
        a.start();
    }

    private void cancelBadgeAnimator() {
        if (badgeAnimator != null) {
            badgeAnimator.cancel();
            badgeAnimator = null;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        cancelBadgeAnimator();
    }

    private float px(float dp) {
        return dp * density;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        computeLayout(w);
        int h = (int) Math.ceil(px(layout.itemHeight));
        setMeasuredDimension(w, h);
    }

    private void computeLayout(int widthPx) {
        layout.width = widthPx / density;
        layout.appearsPinned = appearsPinned;
        layout.nextIsPinned = nextIsPinned;
        layout.last = data.last;
        layout.firstWithHeader = data.firstWithHeader;
        layout.authorShown = authorShown;
        layout.compute();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        computeLayout(w);
        configurePaints();
    }

    private void configurePaints() {
        titlePaint.setTextSize(px(layout.titleFontSize));
        textPaint.setTextSize(px(layout.textFontSize));
        datePaint.setTextSize(px(layout.dateFontSize));
        badgePaint.setTextSize(px(layout.badgeFontSize));
        avatarPaint.setTextSize(px((float) Math.floor(layout.avatarDiameter * 26f / 60f)));
        badgeWidthDp = IosChatMetrics.badgeWidth(badgeText == null ? "" : badgeText, layout.badgeDiameter,
                s -> badgePaint.measureText(s) / density);
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        // visual press feedback only; click handling stays with the parent list (DialogCell/DialogsActivity)
        if (event.getAction() == MotionEvent.ACTION_DOWN || event.getAction() == MotionEvent.ACTION_UP
                || event.getAction() == MotionEvent.ACTION_CANCEL) {
            invalidate();
        }
        return super.onTouchEvent(event);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        computeLayout(getWidth());
        configurePaints();

        // 1. background: item.appearsPinned ? pinnedItemBackgroundColor : itemBackgroundColor (ChatListItem L2503)
        int bg = appearsPinned ? theme.pinnedItemBackgroundColor : theme.itemBackgroundColor;
        canvas.drawColor(bg);
        // highlighted / selected overlays (L2504-2540)
        if (isPressed()) {
            int hl = appearsPinned ? theme.pinnedItemHighlightedBackgroundColor : theme.itemHighlightedBackgroundColor;
            canvas.drawColor(hl);
        } else if (data.selected) {
            canvas.drawColor(theme.itemSelectedBackgroundColor);
        }

        drawAvatar(canvas);
        drawTitleAndDate(canvas);
        drawPreview(canvas);
        drawRightAccessories(canvas);
        drawSeparator(canvas);
    }

    // ------------------------------------------------------------------ avatar

    private void drawAvatar(Canvas canvas) {
        final float x = px(layout.avatarFrame[0]);
        final float y = px(layout.avatarFrame[1]);
        final float d = px(layout.avatarFrame[2]);
        final float r = d / 2f;

        if (data.hasStory) {
            drawStoryRing(canvas, x + r, y + r, r + px(5f), 0f, 1f);
        }

        if (data.avatar != null) {
            if (avatarShader == null || currentAvatarRadiusDp != layout.avatarFrame[2] || bitmapPaint.getShader() == null
                    || lastShaderBitmap != data.avatar) {
                BitmapShader shader = new BitmapShader(data.avatar, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                // center-crop: scale shader matrix so the bitmap covers the circle
                float scale = Math.max(d / data.avatar.getWidth(), d / data.avatar.getHeight());
                android.graphics.Matrix m = new android.graphics.Matrix();
                m.setScale(scale, scale);
                m.postTranslate(x + (d - data.avatar.getWidth() * scale) / 2f, y + (d - data.avatar.getHeight() * scale) / 2f);
                shader.setLocalMatrix(m);
                bitmapPaint.setShader(shader);
                currentAvatarRadiusDp = layout.avatarFrame[2];
                lastShaderBitmap = data.avatar;
            }
            canvas.drawCircle(x + r, y + r, r, bitmapPaint);
        } else {
            // placeholder: avatar gradient + initials
            fillPaint.setShader(new LinearGradient(x, y, x + d, y + d, data.avatarColorTop, data.avatarColorBottom, Shader.TileMode.CLAMP));
            canvas.drawCircle(x + r, y + r, r, fillPaint);
            fillPaint.setShader(null);
            if (data.avatarInitials != null && !data.avatarInitials.isEmpty()) {
                avatarPaint.setColor(0xFFFFFFFF);
                avatarPaint.setTextAlign(Paint.Align.CENTER);
                Paint.FontMetrics fm = avatarPaint.getFontMetrics();
                float baseline = y + r - (fm.ascent + fm.descent) / 2f;
                canvas.drawText(data.avatarInitials, x + r, baseline, avatarPaint);
            }
        }
        bitmapPaint.setShader(null);
        lastShaderBitmap = null;

        if (data.online) {
            // onlineDotColor ring dot at the avatar's bottom-right (theme.chatList.onlineDotColor)
            float dot = px(14f);
            float cx = x + d - dot / 2f - px(0.5f);
            float cy = y + d - dot / 2f - px(0.5f);
            fillPaint.setColor(theme.navigationBarOpaqueBackgroundColor);
            canvas.drawCircle(cx, cy, dot / 2f + px(2f), fillPaint);
            fillPaint.setColor(theme.onlineDotColor);
            canvas.drawCircle(cx, cy, dot / 2f, fillPaint);
        }
    }

    private Bitmap lastShaderBitmap;

    /**
     * Port of StoryPeerListItemComponent's ring geometry (L745-760):
     * indicatorFrame = avatarFrame.insetBy(-8)  -> radius = avatarRadius + 8 - lineWidth / 2
     * unseen gradient top->bottom (theme.chatList.storyUnseenTopColor/BottomColor; private variant for state 2)
     * seen: flat storySeen colors, thinner line (1.33 vs 2.33).
     */
    private void drawStoryRing(Canvas canvas, float cx, float cy, float ringRadiusDp, float scrollUnused, float normalizedScale) {
        float lineDp = data.storyState == 0 ? IosChatMetrics.STORY_RING_LINE_SEEN : IosChatMetrics.STORY_RING_LINE_UNSEEN;
        float radius = px(ringRadiusDp - lineDp / 2f);
        int top, bottom;
        if (data.storyState == 0) {
            top = theme.storySeenTopColor; bottom = theme.storySeenBottomColor;
        } else if (data.storyState == 2) {
            top = theme.storyUnseenPrivateTopColor; bottom = theme.storyUnseenPrivateBottomColor;
        } else {
            top = theme.storyUnseenTopColor; bottom = theme.storyUnseenBottomColor;
        }
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(px(lineDp));
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setShader(new LinearGradient(cx, cy - radius, cx, cy + radius, top, bottom, Shader.TileMode.CLAMP));
        float progress = data.storyUploadProgress;
        rectF.set(cx - radius, cy - radius, cx + radius, cy + radius);
        if (progress >= 0f && progress < 1f) {
            // upload progress arc starts at -90deg (top), round cap like the indicatorShape layers
            canvas.drawArc(rectF, -90f, 360f * progress, false, strokePaint);
        } else {
            canvas.drawCircle(cx, cy, radius, strokePaint);
        }
        strokePaint.setShader(null);
    }

    // ------------------------------------------------------------------ title / date

    private void drawTitleAndDate(Canvas canvas) {
        final float titleX = px(layout.titleFrame[0]);
        final float titleY = px(layout.titleFrame[1]);
        final float contentRight = px(layout.contentRect[0] + layout.contentRect[2]);
        final float dateY = px(layout.dateFrameY[0]);
        final float dateBaseline = dateY - datePaint.getFontMetrics().ascent;

        final String date = data.dateText == null ? "" : data.dateText.toString();
        datePaint.setColor(theme.dateTextColor);
        final float dateWidth = datePaint.measureText(date);
        final float dateX = contentRight - dateWidth;

        // mute icon sits to the left of the date (muteIconColor, ~16pt glyph, 4pt gap — iOS ChatListItem muteIconNode)
        float dateLeftLimit = dateX;
        if (data.muted) {
            float iconSize = px(14f);
            float ix = dateX - iconSize - px(3f);
            float iy = dateY + (px(layout.dateLineHeight) - iconSize) / 2f;
            drawMuteIcon(canvas, ix, iy, iconSize, theme.muteIconColor);
            dateLeftLimit = ix - px(2f);
        }

        // title: SF semibold 16, theme.titleColor (secretTitleColor for secret chats)
        String title = data.title == null ? "" : data.title.toString();
        titlePaint.setColor(data.secret ? theme.secretTitleColor : theme.titleColor);
        float titleMaxWidth = Math.max(0f, dateLeftLimit - px(4f) - titleX);
        CharSequence ellipsized = TextUtils.ellipsize(title, titlePaint, titleMaxWidth, TextUtils.TruncateAt.END);
        float titleBaseline = titleY - titlePaint.getFontMetrics().ascent;
        canvas.drawText(ellipsized, 0, ellipsized.length(), titleX, titleBaseline, titlePaint);
        float titleEnd = titleX + titlePaint.measureText(ellipsized, 0, ellipsized.length());

        if (data.verified) {
            // verifiedIconFillColor circle + verifiedIconForegroundColor check (ChatListItem verified icon)
            float iconSize = px(14f);
            float ix = titleEnd + px(3f);
            if (ix + iconSize <= dateLeftLimit) {
                float iy = titleY + (px(layout.titleLineHeight) - iconSize) / 2f;
                fillPaint.setColor(theme.verifiedIconFillColor);
                canvas.drawCircle(ix + iconSize / 2f, iy + iconSize / 2f, iconSize / 2f, fillPaint);
                strokePaint.setShader(null);
                strokePaint.setStyle(Paint.Style.STROKE);
                strokePaint.setStrokeWidth(px(1.8f));
                strokePaint.setStrokeCap(Paint.Cap.ROUND);
                strokePaint.setStrokeJoin(Paint.Join.ROUND);
                strokePaint.setColor(theme.verifiedIconForegroundColor);
                path.reset();
                path.moveTo(ix + iconSize * 0.28f, iy + iconSize * 0.52f);
                path.lineTo(ix + iconSize * 0.44f, iy + iconSize * 0.68f);
                path.lineTo(ix + iconSize * 0.73f, iy + iconSize * 0.36f);
                canvas.drawPath(path, strokePaint);
            }
        }

        // date: right aligned at contentRect.maxX, y = contentRect.y + 2 (L5009)
        datePaint.setColor(theme.dateTextColor);
        if (dateWidth > 0) {
            canvas.drawText(date, dateX, dateBaseline, datePaint);
        }
    }

    private void drawMuteIcon(Canvas canvas, float x, float y, float s, int color) {
        // small speaker with a slash, drawn with strokes in muteIconColor
        fillPaint.setColor(color);
        path.reset();
        path.moveTo(x + s * 0.08f, y + s * 0.36f);
        path.lineTo(x + s * 0.30f, y + s * 0.36f);
        path.lineTo(x + s * 0.52f, y + s * 0.16f);
        path.lineTo(x + s * 0.52f, y + s * 0.84f);
        path.lineTo(x + s * 0.30f, y + s * 0.64f);
        path.lineTo(x + s * 0.08f, y + s * 0.64f);
        path.close();
        canvas.drawPath(path, fillPaint);
        strokePaint.setShader(null);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(Math.max(px(1.2f), s * 0.1f));
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setColor(color);
        canvas.drawLine(x + s * 0.62f, y + s * 0.38f, x + s * 0.96f, y + s * 0.62f, strokePaint);
        canvas.drawLine(x + s * 0.96f, y + s * 0.38f, x + s * 0.62f, y + s * 0.62f, strokePaint);
    }

    // ------------------------------------------------------------------ preview

    private void drawPreview(Canvas canvas) {
        final float x = px(layout.textFrame[0]);
        final float y = px(layout.textFrame[1]);
        final float contentRight = px(layout.contentRect[0] + layout.contentRect[2]);
        final float baseline = y - textPaint.getFontMetrics().ascent;

        // right side is occupied by badges / pin (nextBadgeX in L5086-5130); keep the preview clear of them
        float rightLimit = contentRight;
        float counterW = 0f;
        if (badgeVisible && badgeText != null && !badgeText.isEmpty()) {
            counterW += px(badgeWidthDp) + px(IosChatMetrics.BADGE_GAP);
        }
        if (data.pinned) {
            counterW += px(16f) + px(IosChatMetrics.BADGE_GAP);
        }
        rightLimit -= counterW;

        float cursor = x;
        if (data.authorPrefix != null && data.authorPrefix.length() > 0) {
            String prefix = data.authorPrefix.toString();
            float prefixW = textPaint.measureText(prefix);
            textPaint.setColor(data.draft ? theme.messageDraftTextColor : theme.authorNameColor);
            float avail = Math.max(0f, rightLimit - cursor);
            if (prefixW > avail) {
                CharSequence p = TextUtils.ellipsize(prefix, textPaint, avail, TextUtils.TruncateAt.END);
                canvas.drawText(p, 0, p.length(), cursor, baseline, textPaint);
                cursor = rightLimit;
                return;
            }
            canvas.drawText(prefix, cursor, baseline, textPaint);
            cursor += prefixW;
        }
        String preview = data.preview == null ? "" : data.preview.toString();
        textPaint.setColor(data.draft && (data.authorPrefix == null || data.authorPrefix.length() == 0)
                ? theme.messageDraftTextColor : theme.messageTextColor);
        float avail = Math.max(0f, rightLimit - cursor);
        CharSequence ellipsized = TextUtils.ellipsize(preview, textPaint, avail, TextUtils.TruncateAt.END);
        canvas.drawText(ellipsized, 0, ellipsized.length(), cursor, baseline, textPaint);
    }

    // ------------------------------------------------------------------ badges / pinned

    private void drawRightAccessories(Canvas canvas) {
        final float contentRight = px(layout.contentRect[0] + layout.contentRect[2]);
        final float badgeY = px(layout.badgeY);
        float nextBadgeX = contentRight;

        if (data.pinned) {
            float iconSize = px(16f);
            float px0 = nextBadgeX - iconSize;
            fillPaint.setColor(theme.pinnedBadgeColor);
            drawPinIcon(canvas, px0, badgeY + (px(layout.badgeDiameter) - iconSize) / 2f, iconSize, theme.pinnedBadgeColor);
            nextBadgeX -= iconSize + px(IosChatMetrics.BADGE_GAP);
        }

        if (badgeVisible && badgeText != null) {
            final float w = px(badgeWidthDp);
            final float h = px(layout.badgeDiameter);
            final float bx = nextBadgeX - w;
            final float by = badgeY;
            final float cx = bx + w / 2f;
            final float cy = by + h / 2f;

            // bounce transform around the badge centre (containerNode.layer.animateScale)
            canvas.save();
            canvas.scale(badgeScale, badgeScale, cx, cy);
            int bgColor = data.badgeMuted ? theme.unreadBadgeInactiveBackgroundColor : theme.unreadBadgeActiveBackgroundColor;
            int fgColor = data.badgeMuted ? theme.unreadBadgeInactiveTextColor : theme.unreadBadgeActiveTextColor;
            fillPaint.setColor(bgColor);
            fillPaint.setAlpha(Math.round(255 * badgeAlpha));
            // stretchable circle: pill with radius = diameter / 2 (generateBadgeBackgroundImage L23-46)
            rectF.set(bx, by, bx + w, by + h);
            canvas.drawRoundRect(rectF, h / 2f, h / 2f, fillPaint);

            if (data.badgeMention || badgeText.isEmpty()) {
                // mention badge: dot / @ glyph in the badge's text colour
                badgePaint.setColor(fgColor);
                badgePaint.setTextAlign(Paint.Align.CENTER);
                Paint.FontMetrics fm = badgePaint.getFontMetrics();
                String glyph = data.badgeMention ? "@" : "";
                float baseline = cy - (fm.ascent + fm.descent) / 2f;
                if (!glyph.isEmpty()) canvas.drawText(glyph, cx, baseline, badgePaint);
                else canvas.drawCircle(cx, cy, h * 0.18f, fillPaint);
            } else {
                badgePaint.setColor(fgColor);
                badgePaint.setTextAlign(Paint.Align.CENTER);
                Paint.FontMetrics fm = badgePaint.getFontMetrics();
                // badgeTextFrame: x = midX - textWidth/2, y = minY + pixel + floor((h - textHeight)/2) (ChatListBadgeNode L198)
                float baseline = by + px(IosChatMetrics.HAIRLINE) + (float) Math.floor((h - (fm.descent - fm.ascent)) / 2f) - fm.ascent;
                canvas.drawText(badgeText, cx, baseline, badgePaint);
            }
            canvas.restore();
            nextBadgeX -= w + px(IosChatMetrics.BADGE_GAP);
        }
    }

    private void drawPinIcon(Canvas canvas, float x, float y, float s, int color) {
        // filled push-pin silhouette in pinnedBadgeColor
        fillPaint.setColor(color);
        path.reset();
        path.moveTo(x + s * 0.30f, y + s * 0.10f);
        path.lineTo(x + s * 0.76f, y + s * 0.10f);
        path.lineTo(x + s * 0.62f, y + s * 0.34f);
        path.lineTo(x + s * 0.74f, y + s * 0.56f);
        path.lineTo(x + s * 0.54f, y + s * 0.56f);
        path.lineTo(x + s * 0.54f, y + s * 0.90f);
        path.lineTo(x + s * 0.46f, y + s * 0.90f);
        path.lineTo(x + s * 0.46f, y + s * 0.56f);
        path.lineTo(x + s * 0.26f, y + s * 0.56f);
        path.lineTo(x + s * 0.38f, y + s * 0.34f);
        path.close();
        canvas.drawPath(path, fillPaint);
    }

    // ------------------------------------------------------------------ separator

    private void drawSeparator(Canvas canvas) {
        if (data.hideSeparator) return;
        float sx = px(layout.separatorFrame[0]);
        float sy = px(layout.separatorFrame[1]);
        float sw = px(layout.separatorFrame[2]);
        float sh = Math.max(1f, px(layout.separatorFrame[3]));
        fillPaint.setColor(theme.itemSeparatorColor);
        canvas.drawRect(sx, sy, sx + sw, sy + sh, fillPaint);
    }
}
