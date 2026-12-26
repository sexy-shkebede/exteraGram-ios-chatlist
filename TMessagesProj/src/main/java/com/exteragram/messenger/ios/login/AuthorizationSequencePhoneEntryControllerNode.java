package com.exteragram.messenger.ios.login;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.Components.RLottieDrawable;

import java.util.ArrayList;
import java.util.List;

/**
 * Exact port of {@code AuthorizationSequencePhoneEntryControllerNode} (Telegram-iOS release-13.5,
 * submodules/AuthorizationUI/Sources/AuthorizationSequencePhoneEntryControllerNode.swift L308-805),
 * limited to the login flow (account != nil), which is the phone-entry screen of Telegram iOS 13.5.
 *
 * Layout geometry, weighted spacer solver invocation, IntroPhone -> ManagedPhoneAnimationNode
 * handover, Continue button, contact-sync switch, inProgress / shake behavior are all ported.
 */
public final class AuthorizationSequencePhoneEntryControllerNode extends FrameLayout {
    private final IosLoginTheme theme;
    private final IosLoginStrings strings;
    private final boolean hasOtherAccounts;

    private final View animationView;
    private final RLottieDrawable animationDrawable;
    private final ManagedPhoneAnimationNode managedAnimationNode;
    private final TextView titleNode;
    private final TextView noticeNode;
    public final PhoneAndCountryNode phoneAndCountryNode;
    private final ContactSyncNode contactSyncNode;
    public final SolidRoundedButtonNode proceedNode;

    public Runnable selectCountryCode;
    public Runnable checkPhone;
    public Runnable debugAction;

    private boolean inProgressValue = false;
    private boolean animationCompleted = false;
    private boolean animationStarted = false;
    private boolean animationEnabled = true;
    private boolean isNewNumber = false;

    public AuthorizationSequencePhoneEntryControllerNode(Context context, IosLoginTheme theme,
                                                         IosLoginStrings strings, boolean hasOtherAccounts) {
        super(context);
        this.theme = theme;
        this.strings = strings;
        this.hasOtherAccounts = hasOtherAccounts;
        setBackgroundColor(theme.plainBackgroundColor);

        // animationNode: IntroPhone, width 256 height 256 source, 100x100 layout, playbackMode .once.
        animationDrawable = new RLottieDrawable(R.raw.intro_phone,
                AndroidUtilities.dp2(100.0f), AndroidUtilities.dp2(100.0f), false, null);
        animationDrawable.setAutoRepeat(0);
        animationView = new View(context);
        animationView.setBackground(animationDrawable);
        animationView.setClickable(false);
        addView(animationView, new FrameLayout.LayoutParams(0, 0));

        managedAnimationNode = new ManagedPhoneAnimationNode(context);
        managedAnimationNode.setVisibility(GONE);
        addView(managedAnimationNode, new FrameLayout.LayoutParams(0, 0));

        animationDrawable.setOnAnimationEndListener(() -> {
            animationCompleted = true;
            animationView.setVisibility(GONE);
            managedAnimationNode.setVisibility(animationEnabled ? VISIBLE : GONE);
        });

        titleNode = new TextView(context);
        titleNode.setTypeface(IosLoginFont.bold());
        titleNode.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 28.0f);
        titleNode.setTextColor(theme.itemPrimaryTextColor);
        titleNode.setIncludeFontPadding(false);
        titleNode.setGravity(Gravity.CENTER);
        titleNode.setSingleLine(true);
        titleNode.setText(strings.loginPhoneTitle());
        titleNode.setContentDescription(strings.loginPhoneTitle());
        titleNode.setSoundEffectsEnabled(false);
        addView(titleNode, new FrameLayout.LayoutParams(0, 0));

        // Debug 10-tap gesture on the title (debugTap L706-726).
        final long[] debugTapTime = new long[1];
        final int[] debugTapCount = new int[1];
        titleNode.setOnClickListener(v -> {
            long timestamp = android.os.SystemClock.uptimeMillis();
            if (timestamp - debugTapTime[0] > 400) {
                debugTapTime[0] = timestamp;
                debugTapCount[0] = 0;
            }
            if (timestamp - debugTapTime[0] <= 400) {
                debugTapTime[0] = timestamp;
                debugTapCount[0]++;
            }
            if (debugTapCount[0] >= 10) {
                debugTapCount[0] = 0;
                if (debugAction != null) {
                    debugAction.run();
                }
            }
        });

        noticeNode = new TextView(context);
        noticeNode.setTypeface(IosLoginFont.regular());
        noticeNode.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17.0f);
        noticeNode.setTextColor(theme.itemPrimaryTextColor);
        noticeNode.setIncludeFontPadding(false);
        noticeNode.setGravity(Gravity.CENTER);
        noticeNode.setLineSpacing(AndroidUtilities.dpf2(1.7f), 1.1f);
        noticeNode.setText(strings.loginPhoneAndCountryHelp());
        addView(noticeNode, new FrameLayout.LayoutParams(0, 0));

        phoneAndCountryNode = new PhoneAndCountryNode(context, theme, strings);
        addView(phoneAndCountryNode, new FrameLayout.LayoutParams(0, 0));

        contactSyncNode = new ContactSyncNode(context, theme, strings);
        contactSyncNode.setVisibility(hasOtherAccounts ? VISIBLE : GONE);
        addView(contactSyncNode, new FrameLayout.LayoutParams(0, 0));

        proceedNode = new SolidRoundedButtonNode(context, strings.loginContinue(), theme, 50.0f, 25.0f);
        proceedNode.setEnabled(false);
        proceedNode.setTag("Auth.PhoneEntry.ContinueButton");
        proceedNode.pressed = () -> {
            if (checkPhone != null) checkPhone.run();
        };
        addView(proceedNode, new FrameLayout.LayoutParams(0, 0));

        phoneAndCountryNode.selectCountryCode = () -> {
            if (selectCountryCode != null) selectCountryCode.run();
        };
        phoneAndCountryNode.checkPhone = () -> {
            if (checkPhone != null) checkPhone.run();
        };
        phoneAndCountryNode.hasNumberUpdated = hasNumber -> proceedNode.setEnabled(hasNumber);
        phoneAndCountryNode.keyPressed = digit -> {
            if (managedAnimationNode.getVisibility() == VISIBLE) {
                managedAnimationNode.animate(digit);
            }
        };

        // Swift L199-207: customFormatter resolves the country prefix via lookupCountryIdByNumber,
        // then phoneInputNode.number = "+1" initializes the country code field and country button.
        phoneAndCountryNode.phoneInputNode.customFormatter = number -> {
            IosCountryData.CountryAndCode found = IosCountryData.lookupCountryIdByNumber(number, null);
            return found != null ? found.code.code : null;
        };
        phoneAndCountryNode.phoneInputNode.setNumber("+1");

        // updateCountryCode() L577-580: initial country selection from +1.
        phoneAndCountryNode.processNumberChange(phoneAndCountryNode.phoneInputNode.getNumber());
    }

    private boolean hasAnimation() {
        return animationEnabled && !animationCompleted;
    }

    public String getCurrentNumber() {
        return phoneAndCountryNode.phoneInputNode.getNumber();
    }

    public PhoneInputNode.CountryNameAndNumber getCodeAndNumber() {
        return phoneAndCountryNode.phoneInputNode.getCodeAndNumber();
    }

    public String getFormattedCode() {
        return phoneAndCountryNode.phoneInputNode.getFormattedCode();
    }

    public String getFormattedNumber() {
        return phoneAndCountryNode.phoneInputNode.getFormattedNumber();
    }

    public boolean getSyncContacts() {
        return hasOtherAccounts ? contactSyncNode.switchNode.isOn() : true;
    }

    public void setInProgress(boolean inProgress) {
        if (this.inProgressValue == inProgress) {
            return;
        }
        this.inProgressValue = inProgress;
        phoneAndCountryNode.phoneInputNode.enableEditing = !inProgress;
        phoneAndCountryNode.phoneInputNode.setAlpha(inProgress ? 0.6f : 1.0f);
        phoneAndCountryNode.setCountryButtonEnabled(!inProgress);
        if (inProgress) {
            proceedNode.transitionToProgress();
        } else {
            proceedNode.transitionFromProgress();
        }
    }

    public boolean isInProgress() {
        return inProgressValue;
    }

    /**
     * account == nil selects the "New Number" variant (title Login_NewNumber, notice
     * ChangePhoneNumberNumber_Help, noticeInset 32); the login flow uses Login_PhoneTitle.
     */
    public void setMode(boolean newNumber) {
        isNewNumber = newNumber;
        titleNode.setText(isNewNumber ? strings.loginNewNumber() : strings.loginPhoneTitle());
        titleNode.setContentDescription(titleNode.getText());
        noticeNode.setText(isNewNumber ? strings.changePhoneNumberNumberHelp() : strings.loginPhoneAndCountryHelp());
    }

    public boolean isNewNumber() {
        return isNewNumber;
    }

    /** codeAndNumber setter L338-344. */
    public void setCodeAndNumber(Integer code, String countryName, String number) {
        phoneAndCountryNode.phoneInputNode.setCodeAndNumber(code, countryName, number);
    }

    /** updateCountryCode() L577-580: write codeAndNumber back, then processNumberChange. */
    public void updateCountryCode() {
        PhoneInputNode.CountryNameAndNumber cn = phoneAndCountryNode.phoneInputNode.getCodeAndNumber();
        phoneAndCountryNode.phoneInputNode.setCodeAndNumber(cn.code, cn.countryName, cn.number);
        phoneAndCountryNode.processNumberChange(phoneAndCountryNode.phoneInputNode.getNumber());
    }

    /** activateInput() L697-699 (becomeFirstResponder). */
    public void activateInput() {
        phoneAndCountryNode.phoneInputNode.numberField.requestFocus();
        phoneAndCountryNode.phoneInputNode.numberField.setSelection(
                phoneAndCountryNode.phoneInputNode.numberField.length());
        AndroidUtilities.showKeyboard(phoneAndCountryNode.phoneInputNode.numberField);
    }

    /** animateError() L701-704 + ShakeAnimation.swift L9-35 (amplitude 3, duration 0.3, count 4). */
    public void animateError() {
        shake(phoneAndCountryNode.phoneInputNode.countryCodeField);
        shake(phoneAndCountryNode.phoneInputNode.numberField);
    }

    private static void shake(View view) {
        ValueAnimator animator = ValueAnimator.ofFloat(0.0f, 3.0f, -3.0f, 3.0f, -3.0f, 0.0f);
        animator.setDuration(300);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> view.setTranslationX(AndroidUtilities.dpf2((float) a.getAnimatedValue())));
        animator.start();
    }

    public View getCodeNode() {
        return phoneAndCountryNode.phoneInputNode.countryCodeField;
    }

    public View getNumberNode() {
        return phoneAndCountryNode.phoneInputNode.numberField;
    }

    public View getButtonNode() {
        return proceedNode;
    }

    /**
     * containerLayoutUpdated(_:navigationBarHeight:transition:) L603-695.
     * @param widthPx screen width in px
     * @param heightPx screen height in px
     * @param topInsetPx status bar height in px (fallback 20dp)
     * @param navigationBarHeightPx navigation bar height in px (used on narrow screens / fit failure)
     * @param bottomInsetPx keyboard or bottom system inset in px
     */
    public void containerLayoutUpdated(float widthPx, float heightPx,
                                       float topInsetPx, float navigationBarHeightPx, float bottomInsetPx) {
        float top = topInsetPx > 0 ? topInsetPx : AndroidUtilities.dpf2(20.0f);
        float bottom = bottomInsetPx;

        float widthDp = widthPx / AndroidUtilities.density;
        float titleInset = widthDp > 320.0f ? 18.0f : 0.0f;
        float additionalBottomInset = AndroidUtilities.dpf2(widthDp > 320.0f ? 80.0f : 10.0f);
        float inset = AndroidUtilities.dpf2(24.0f);
        float maximumWidth = Math.min(AndroidUtilities.dpf2(430.0f), widthPx);
        float bottomMaximumWidth = maximumWidth;

        titleNode.setText(strings.loginPhoneTitle());

        float animationSize = AndroidUtilities.dpf2(100.0f);
        titleNode.measure(MeasureSpec.makeMeasureSpec((int) maximumWidth, MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        float titleW = titleNode.getMeasuredWidth();
        float titleH = titleNode.getMeasuredHeight();

        float noticeInset = isNewNumber ? AndroidUtilities.dpf2(32.0f) : 0.0f;
        float noticeMaxWidth = Math.min(AndroidUtilities.dpf2(274.0f + noticeInset), maximumWidth - AndroidUtilities.dpf2(28.0f));
        noticeNode.measure(MeasureSpec.makeMeasureSpec(Math.max(0, (int) noticeMaxWidth), MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        float noticeW = noticeNode.getMeasuredWidth();
        float noticeH = noticeNode.getMeasuredHeight();

        float proceedWidth = bottomMaximumWidth - inset * 2.0f;
        float proceedHeight = AndroidUtilities.dpf2(50.0f);

        List<AuthorizationLayout.Item> items = new ArrayList<>();
        items.add(new AuthorizationLayout.Item(titleNode, titleW, titleH,
                AuthorizationLayout.ItemSpacing.dp(titleInset),
                new AuthorizationLayout.ItemSpacing(0.0f, 0.0f)));
        items.add(new AuthorizationLayout.Item(noticeNode, noticeW, noticeH,
                AuthorizationLayout.ItemSpacing.dp(18.0f),
                new AuthorizationLayout.ItemSpacing(0.0f, 0.0f)));
        items.add(new AuthorizationLayout.Item(phoneAndCountryNode, maximumWidth, AndroidUtilities.dpf2(115.0f),
                AuthorizationLayout.ItemSpacing.dp(30.0f),
                new AuthorizationLayout.ItemSpacing(0.0f, 0.0f)));

        boolean showProceed = widthDp > 320.0f;
        if (widthDp > 320.0f) {
            items.add(0, new AuthorizationLayout.Item(animationView, animationSize, animationSize,
                    AuthorizationLayout.ItemSpacing.dp(10.0f),
                    new AuthorizationLayout.ItemSpacing(0.0f, 0.0f)));
        } else {
            top = navigationBarHeightPx;
        }
        proceedNode.setVisibility(showProceed ? VISIBLE : GONE);

        if (hasOtherAccounts) {
            contactSyncNode.setVisibility(VISIBLE);
            items.add(new AuthorizationLayout.Item(contactSyncNode, maximumWidth, AndroidUtilities.dpf2(40.0f),
                    AuthorizationLayout.ItemSpacing.dp(14.0f),
                    new AuthorizationLayout.ItemSpacing(0.0f, 0.0f)));
        } else {
            contactSyncNode.setVisibility(GONE);
        }

        float boundsHeight = heightPx - top - bottom - additionalBottomInset;
        if (widthDp > 320.0f && !AuthorizationLayout.authorizationLayoutItemsFit(boundsHeight, items)) {
            items.remove(0);
            top = navigationBarHeightPx;
            boundsHeight = heightPx - top - bottom - additionalBottomInset;
        }

        boolean animationIncluded = !items.isEmpty() && items.get(0).view == animationView;
        animationEnabled = animationIncluded;
        if (animationIncluded) {
            animationView.setVisibility(animationCompleted ? GONE : VISIBLE);
            managedAnimationNode.setVisibility(animationCompleted ? VISIBLE : GONE);
            if (!animationCompleted) {
                animationDrawable.setBounds(0, 0, (int) animationSize, (int) animationSize);
                if (!animationStarted) {
                    animationStarted = true;
                    animationDrawable.start();
                }
            }
        } else {
            animationView.setVisibility(GONE);
            managedAnimationNode.setVisibility(GONE);
        }

        float buttonX = (float) Math.floor((bottomMaximumWidth - proceedWidth) / 2.0f);
        float buttonY = heightPx - bottom - proceedHeight - inset;
        layoutChild(proceedNode, buttonX, buttonY, proceedWidth, proceedHeight);

        android.graphics.Rect bounds = new android.graphics.Rect(0, Math.round(top), (int) widthPx, Math.round(top + boundsHeight));
        AuthorizationLayout.layoutAuthorizationItems(bounds, items, false);

        if (animationIncluded) {
            layoutChild(managedAnimationNode, animationView.getLeft(), animationView.getTop(),
                    animationView.getWidth(), animationView.getHeight());
        }
    }

    private static void layoutChild(View view, float x, float y, float w, float h) {
        int ix = Math.round(x);
        int iy = Math.round(y);
        view.layout(ix, iy, ix + Math.round(w), iy + Math.round(h));
    }
}
