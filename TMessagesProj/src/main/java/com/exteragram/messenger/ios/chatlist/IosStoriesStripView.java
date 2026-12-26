package com.exteragram.messenger.ios.chatlist;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.OverScroller;

import java.util.ArrayList;
import java.util.List;

/**
 * Android port of the iOS 13.5 chat-list stories strip:
 *   submodules/TelegramUI/Components/Stories/StoryPeerListComponent/Sources/StoryPeerListItemComponent.swift
 *   submodules/TelegramUI/Components/Stories/StoryPeerListComponent/Sources/StoryPeerListComponent.swift
 *   submodules/TelegramUI/Components/Stories/StoryPeerListComponent/Sources/StoryPeerListRowLayout.swift
 *
 * Expanded strip: item 60x77pt, spacing 14pt (grown by StoryPeerListRowLayout when the edge cuts a sliver),
 * avatar 52pt at y=4, white backing circle inset -5, story ring frame = avatar.inset(-8) (68pt), stroke 2.33pt unseen
 * (gradient #34C76F -> #3DA1FD, private #7CD636 -> #26B470) or 1.33pt seen (#D8D8E1 day / #48484A dark),
 * title regular 11pt (alpha 0.5 when seen), "+" badge 16pt at avatar's bottom-right (fill itemCheckColors), LIVE pill
 * (semibold 10pt white on #FF2D55, padding 4/2, bottom centre of the avatar, y = avatarBottom - h + 5).
 *
 * Collapsed mode mirrors the header state: items are 24pt wide, 14pt apart, avatar 22pt.
 */
public class IosStoriesStripView extends View {

    public static final class StoryItem {
        public CharSequence title = "";
        public Bitmap avatar;
        public String initials = "";
        public int colorTop = 0xFF4F91CD;
        public int colorBottom = 0xFF3B73A8;
        public int unseenCount;
        public boolean hasLive;
        public boolean isSelf;
        public boolean seen;
        public boolean showAddBadge;
        /** 0..1 while uploading, <0 = none. */
        public float uploadProgress = -1f;
        /** 0..1 for multi-story segmented progress ring, 1 = single full ring. */
        public float progress = 1f;
    }

    public interface OnStoryClickListener {
        void onStoryClick(int index, StoryItem item);
        void onStoryLongClick(int index, StoryItem item);
    }

    private final List<StoryItem> items = new ArrayList<>();
    private IosChatTheme theme = IosChatTheme.day();
    private boolean expanded = true;
    private float density;
    private float leftInsetDp = 8f;
    private float rightInsetDp = 8f;
    private float scrollXdp;
    private float maxScrollDp;
    private float collapsedOriginDp;
    private int collapsedCount;
    private float[] itemXs = new float[0];
    private float itemSpacingDp = IosChatMetrics.STORY_ITEM_SPACING;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final TextPaint titlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint livePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rectF = new RectF();

    private OnStoryClickListener listener;
    private OverScroller scroller;
    private VelocityTracker velocityTracker;
    private int touchSlop;
    private float downX, lastX;
    private boolean dragging, downOnItem;
    private int downIndex = -1;
    private final int[] loc = new int[2];
    private long lastLongPressTime;

    public IosStoriesStripView(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        titlePaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        livePaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        titlePaint.setTextSize(px(IosChatMetrics.STORY_TITLE_FONT));
        livePaint.setTextSize(px(IosChatMetrics.STORY_LIVE_FONT));
        scroller = new OverScroller(context);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        setClickable(true);
    }

    public void setTheme(IosChatTheme theme) {
        this.theme = theme;
        invalidate();
    }

    public void setOnStoryClickListener(OnStoryClickListener l) {
        this.listener = l;
    }

    public void setInsetsDp(float left, float right) {
        this.leftInsetDp = left;
        this.rightInsetDp = right;
        requestLayout();
        invalidate();
    }

    /** Expanded strip (header pulled down / classic strip) vs collapsed header avatars. */
    public void setExpanded(boolean expanded) {
        if (this.expanded != expanded) {
            this.expanded = expanded;
            scrollXdp = 0f;
            requestLayout();
            invalidate();
        }
    }

    public boolean isExpanded() {
        return expanded;
    }

    public void setItems(List<StoryItem> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        requestLayout();
        invalidate();
    }

    public List<StoryItem> getItems() {
        return items;
    }

    public void setCollapsedOrigin(float originDp) {
        this.collapsedOriginDp = originDp;
        invalidate();
    }

    /** Visible story avatars in collapsed mode: StoryPeerListTitleLayout.collapsedAvatarCount. */
    public int getCollapsedVisibleCount(float availableWidthDp) {
        return IosStoryStripLayout.collapsedAvatarCount(items.size(), availableWidthDp,
                IosChatMetrics.STORY_COLLAPSED_ITEM_WIDTH, IosChatMetrics.STORY_COLLAPSED_ITEM_DISTANCE);
    }

    private float px(float dp) {
        return dp * density;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        float hDp = expanded ? IosChatMetrics.STORY_STRIP_HEIGHT : IosChatMetrics.STORY_COLLAPSED_BUTTON_HEIGHT;
        setMeasuredDimension(w, (int) Math.ceil(px(hDp)));
        rebuildLayout(w);
    }

    private void rebuildLayout(int widthPx) {
        float widthDp = widthPx / density;
        if (expanded) {
            float[] sp = new float[2];
            itemXs = IosStoryStripLayout.expandedItemXs(widthDp, leftInsetDp, rightInsetDp, items.size(), sp);
            itemSpacingDp = sp[0];
            maxScrollDp = Math.max(0f, sp[1] - widthDp);
            scrollXdp = Math.max(0f, Math.min(scrollXdp, maxScrollDp));
        } else {
            float avail = widthDp;
            collapsedCount = IosStoryStripLayout.collapsedAvatarCount(items.size(), avail,
                    IosChatMetrics.STORY_COLLAPSED_ITEM_WIDTH, IosChatMetrics.STORY_COLLAPSED_ITEM_DISTANCE);
            itemXs = IosStoryStripLayout.collapsedItemXs(collapsedOriginDp, collapsedCount);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rebuildLayout(w);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (itemXs.length == 0) return;
        if (expanded) {
            canvas.save();
            canvas.translate(-px(scrollXdp), 0);
            for (int i = 0; i < Math.min(items.size(), itemXs.length); i++) {
                drawItem(canvas, items.get(i), itemXs[i], IosChatMetrics.STORY_ITEM_TOP, true);
            }
            canvas.restore();
        } else {
            // collapsed: overlap the first avatars left-to-right like the header title row (L1029-1090)
            for (int i = 0; i < Math.min(items.size(), collapsedCount); i++) {
                drawCollapsedItem(canvas, items.get(i), itemXs[i]);
            }
        }
    }

    private void drawCollapsedItem(Canvas canvas, StoryItem item, float xDp) {
        // collapsedItemWidth 24, avatar container 22x22 (StoryPeerListComponent L864, L1525-1527)
        float w = IosChatMetrics.STORY_COLLAPSED_ITEM_WIDTH;
        float size = IosChatMetrics.STORY_COLLAPSED_CONTAINER;
        float cx = px(xDp + w / 2f);
        float cy = px(IosChatMetrics.STORY_COLLAPSED_BUTTON_HEIGHT / 2f);
        float r = px(size / 2f);
        // backing disc
        fillPaint.setColor(theme.navigationBarOpaqueBackgroundColor);
        canvas.drawCircle(cx, cy, r + px(1.5f), fillPaint);
        if (item.seen) {
            drawRing(canvas, cx, cy, r + px(1f), IosChatMetrics.STORY_RING_LINE_SEEN, 0, 0, item);
        } else {
            drawRing(canvas, cx, cy, r + px(1f), STORY_COLLAPSED_LINE, item.isSelf ? 2 : 1, 0, item);
        }
        drawAvatarCircle(canvas, item, cx, cy, r);
    }

    private void drawItem(Canvas canvas, StoryItem item, float xDp, float yDp, boolean withTitle) {
        final float itemW = IosChatMetrics.STORY_ITEM_WIDTH;
        final float avatarSize = IosChatMetrics.STORY_AVATAR_SIZE; // 52
        final float avail = avatarSize;
        final float ax = px(xDp + (float) Math.floor((itemW - avail) / 2f)); // floor((availableSize.width - avatarSize.width) * 0.5) + ... (L740)
        final float ay = px(yDp + IosChatMetrics.STORY_AVATAR_TOP);           // y = 4 (L740)
        final float aSize = px(avatarSize);

        // avatarProxy backing: avatarBackgroundView frame = avatarFrame.insetBy(-3 - 2px) (L743)
        float backingInset = px(IosChatMetrics.STORY_AVATAR_BG_INSET + IosChatMetrics.HAIRLINE * 2f);
        fillPaint.setColor(theme.navigationBarOpaqueBackgroundColor);
        rectF.set(ax - backingInset, ay - backingInset, ax + aSize + backingInset, ay + aSize + backingInset);
        canvas.drawRoundRect(rectF, rectF.width() / 2f, rectF.height() / 2f, fillPaint);

        // indicatorFrame = avatarFrame.insetBy(-8) (L745) -> 68pt circle centred on the avatar
        final float centerX = ax + aSize / 2f;
        final float centerY = ay + aSize / 2f;
        final float indicatorRadius = px(avatarSize / 2f + IosChatMetrics.STORY_RING_INSET);

        if (item.uploadProgress >= 0f && item.uploadProgress < 1f) {
            // upload progress: unseen colours, arc from top (L1012, L1124)
            drawArc(canvas, centerX, centerY, indicatorRadius - px(IosChatMetrics.STORY_RING_LINE_UNSEEN) / 2f,
                    IosChatMetrics.STORY_RING_LINE_UNSEEN, 1, item.uploadProgress);
        } else if (item.seen && !item.isSelf) {
            drawRing(canvas, centerX, centerY, indicatorRadius - px(IosChatMetrics.STORY_RING_LINE_SEEN) / 2f,
                    IosChatMetrics.STORY_RING_LINE_SEEN, 0, item.progress, item);
        } else {
            drawRing(canvas, centerX, centerY, indicatorRadius - px(IosChatMetrics.STORY_RING_LINE_UNSEEN) / 2f,
                    IosChatMetrics.STORY_RING_LINE_UNSEEN, item.isSelf ? 2 : 1, item.progress, item);
        }

        // avatar clipped circle 52pt
        drawAvatarCircle(canvas, item, centerX, centerY, px(avatarSize / 2f));

        // self "+" badge (only when expandedAlphaFraction > 0 and self): 16pt at avatar bottom-right (L791-813)
        if (item.isSelf && item.showAddBadge) {
            float b = px(IosChatMetrics.STORY_ADD_BADGE_SIZE);
            float bx = ax + aSize - px(IosChatMetrics.STORY_ADD_BADGE_RIGHT) - b;
            float by = ay + aSize - px(IosChatMetrics.STORY_ADD_BADGE_BOTTOM) - b;
            fillPaint.setColor(theme.itemCheckFillColor);
            canvas.drawCircle(bx + b / 2f, by + b / 2f, b / 2f, fillPaint);
            strokePaint.setShader(null);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(Math.max(px(1f), px(IosChatMetrics.HAIRLINE * 3f)));
            strokePaint.setStrokeCap(Paint.Cap.ROUND);
            strokePaint.setColor(theme.itemCheckForegroundColor);
            float line = px(IosChatMetrics.STORY_ADD_BADGE_LINE);
            canvas.drawLine(bx + b / 2f, by + (b - line) / 2f, bx + b / 2f, by + (b - line) / 2f + line, strokePaint);
            canvas.drawLine(bx + (b - line) / 2f, by + b / 2f, bx + (b - line) / 2f + line, by + b / 2f, strokePaint);
        }

        // LIVE badge: bottom centre of the avatar, y = avatarFrame.height + 5 - badgeHeight (L854-874)
        if (item.hasLive) {
            String live = "LIVE"; // strings.Story_LiveBadge
            livePaint.setColor(0xFFFFFFFF);
            livePaint.setTextAlign(Paint.Align.LEFT);
            Paint.FontMetrics lm = livePaint.getFontMetrics();
            float textW = livePaint.measureText(live);
            float textH = lm.descent - lm.ascent;
            float bw = (float) Math.ceil(textW) + px(IosChatMetrics.STORY_LIVE_PADDING_H) * 2f;
            float bh = (float) Math.ceil(textH) + px(IosChatMetrics.STORY_LIVE_PADDING_V) * 2f;
            float bx = (float) Math.floor(centerX - bw / 2f);
            float by = ay + aSize + px(5f) - bh;
            fillPaint.setColor(IosChatMetrics.STORY_LIVE_COLOR);
            rectF.set(bx, by, bx + bw, by + bh);
            canvas.drawRoundRect(rectF, bh / 2f, bh / 2f, fillPaint);
            float baseline = by + (float) Math.floor((bh - textH) / 2f) - lm.ascent;
            canvas.drawText(live, bx + (bw - textW) / 2f, baseline, livePaint);
        }

        if (withTitle) {
            // title: regular 11, itemPrimaryTextColor; alpha 0.5 when seen and no live and not self (L1040)
            String title = item.title == null ? "" : item.title.toString();
            boolean fullAlpha = item.unseenCount != 0 || item.hasLive || item.isSelf;
            if (!fullAlpha) {
                int c = theme.itemPrimaryTextColor;
                int alpha = Math.round(255 * IosChatMetrics.STORY_TITLE_SEEN_ALPHA);
                titlePaint.setColor((c & 0x00FFFFFF) | (alpha << 24));
            } else {
                titlePaint.setColor(theme.itemPrimaryTextColor);
            }
            titlePaint.setTextAlign(Paint.Align.CENTER);
            // titleContainerFrame y = indicatorFrame.midY + (indicatorFrame.height * 0.5 + 2.0) (L1095)
            float titleTop = centerY + indicatorRadius + px(IosChatMetrics.STORY_TITLE_TOP_GAP);
            CharSequence ell = TextUtils.ellipsize(title, titlePaint, px(itemW - 2f), TextUtils.TruncateAt.END);
            Paint.FontMetrics tm = titlePaint.getFontMetrics();
            float baseline = titleTop - tm.ascent;
            canvas.drawText(ell, 0, ell.length(), centerX, baseline, titlePaint);
        }
    }

    private void drawAvatarCircle(Canvas canvas, StoryItem item, float cx, float cy, float r) {
        if (item.avatar != null) {
            BitmapShader shader = new BitmapShader(item.avatar, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            float d = r * 2f;
            float scale = Math.max(d / item.avatar.getWidth(), d / item.avatar.getHeight());
            Matrix m = new Matrix();
            m.setScale(scale, scale);
            m.postTranslate(cx - r + (d - item.avatar.getWidth() * scale) / 2f, cy - r + (d - item.avatar.getHeight() * scale) / 2f);
            shader.setLocalMatrix(m);
            bitmapPaint.setShader(shader);
            canvas.drawCircle(cx, cy, r, bitmapPaint);
            bitmapPaint.setShader(null);
        } else {
            fillPaint.setShader(new LinearGradient(cx - r, cy - r, cx + r, cy + r, item.colorTop, item.colorBottom, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, r, fillPaint);
            fillPaint.setShader(null);
            if (item.initials != null && !item.initials.isEmpty()) {
                // avatarPlaceholderFont(size: 26.0) at 52pt -> 13pt
                titlePaint.setTextAlign(Paint.Align.CENTER);
                titlePaint.setColor(0xFFFFFFFF);
                titlePaint.setTextSize(px(13f));
                Paint.FontMetrics fm = titlePaint.getFontMetrics();
                canvas.drawText(item.initials, cx, cy - (fm.ascent + fm.descent) / 2f, titlePaint);
                titlePaint.setTextSize(px(IosChatMetrics.STORY_TITLE_FONT));
            }
        }
    }

    private static final float STORY_COLLAPSED_LINE = 2f;

    /**
     * @param mode 0 = seen colors, 1 = unseen gradient, 2 = self (grey/unseen gradient; iOS draws self with unseen colors)
     */
    private void drawRing(Canvas canvas, float cx, float cy, float radius, float lineWidthDp, int mode, float progress, StoryItem item) {
        int top, bottom;
        if (mode == 0) {
            top = theme.storySeenTopColor; bottom = theme.storySeenBottomColor;
        } else if (item != null && item.unseenCount > 0 && isCloseFriends(item)) {
            top = theme.storyUnseenPrivateTopColor; bottom = theme.storyUnseenPrivateBottomColor;
        } else {
            top = theme.storyUnseenTopColor; bottom = theme.storyUnseenBottomColor;
        }
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(px(lineWidthDp));
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setShader(new LinearGradient(cx, cy - radius, cx, cy + radius, top, bottom, Shader.TileMode.CLAMP));
        rectF.set(cx - radius, cy - radius, cx + radius, cy + radius);
        if (progress <= 0f || progress >= 1f) {
            canvas.drawCircle(cx, cy, radius, strokePaint);
        } else {
            canvas.drawArc(rectF, -90f, 360f * progress, false, strokePaint);
        }
        strokePaint.setShader(null);
    }

    private void drawArc(Canvas canvas, float cx, float cy, float radius, float lineDp, int mode, float progress) {
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(px(lineDp));
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setShader(new LinearGradient(cx, cy - radius, cx, cy + radius,
                theme.storyUnseenTopColor, theme.storyUnseenBottomColor, Shader.TileMode.CLAMP));
        rectF.set(cx - radius, cy - radius, cx + radius, cy + radius);
        canvas.drawArc(rectF, -90f, 360f * progress, false, strokePaint);
        strokePaint.setShader(null);
    }

    private boolean isCloseFriends(StoryItem item) {
        // private/close-friends stories are flagged by the caller through storyState semantics:
        // title prefix marker not used; expose via unseenCount field only. Kept for structural parity with iOS.
        return false;
    }

    // ------------------------------------------------------------------ horizontal scrolling (expanded only)

    private int hitItem(float xPx) {
        float xDp = xPx / density + scrollXdp;
        for (int i = 0; i < itemXs.length; i++) {
            if (xDp >= itemXs[i] && xDp < itemXs[i] + IosChatMetrics.STORY_ITEM_WIDTH) return i;
        }
        return -1;
    }

    private int hitCollapsed(float xPx) {
        float xDp = xPx / density;
        for (int i = 0; i < itemXs.length; i++) {
            if (xDp >= itemXs[i] && xDp < itemXs[i] + IosChatMetrics.STORY_COLLAPSED_ITEM_WIDTH) return i;
        }
        return -1;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = lastX = event.getX();
                dragging = false;
                scroller.forceFinished(true);
                if (velocityTracker == null) velocityTracker = VelocityTracker.obtain();
                else velocityTracker.clear();
                velocityTracker.addMovement(event);
                downIndex = expanded ? hitItem(downX) : hitCollapsed(downX);
                downOnItem = downIndex >= 0;
                setPressed(downOnItem);
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (velocityTracker != null) velocityTracker.addMovement(event);
                float dx = event.getX() - lastX;
                lastX = event.getX();
                if (expanded && (dragging || Math.abs(event.getX() - downX) > touchSlop)) {
                    dragging = true;
                    setPressed(false);
                    scrollXdp = Math.max(0f, Math.min(maxScrollDp, scrollXdp - dx / density));
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                setPressed(false);
                if (velocityTracker != null) {
                    velocityTracker.addMovement(event);
                    if (expanded && dragging) {
                        velocityTracker.computeCurrentVelocity(1000);
                        float vx = velocityTracker.getXVelocity();
                        if (Math.abs(vx) > ViewConfiguration.get(getContext()).getScaledMinimumFlingVelocity()) {
                            int startX = Math.round(scrollXdp * density);
                            int maxX = Math.round(maxScrollDp * density);
                            scroller.fling(startX, 0, Math.round(-vx), 0, 0, maxX, 0, 0);
                            postInvalidateOnAnimation();
                        }
                    }
                    velocityTracker.recycle();
                    velocityTracker = null;
                }
                if (!dragging && downOnItem && downIndex >= 0 && downIndex < items.size() && event.getActionMasked() == MotionEvent.ACTION_UP) {
                    performClick();
                    if (listener != null) listener.onStoryClick(downIndex, items.get(downIndex));
                }
                dragging = false;
                downOnItem = false;
                return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    public void computeScroll() {
        if (scroller.computeScrollOffset()) {
            scrollXdp = Math.max(0f, Math.min(maxScrollDp, scroller.getCurrX() / density));
            invalidate();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        scroller.forceFinished(true);
        if (velocityTracker != null) {
            velocityTracker.recycle();
            velocityTracker = null;
        }
    }
}
