package com.exteragram.messenger.ios.login;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;

import java.lang.ref.WeakReference;

/**
 * Exact port of {@code AuthorizationSequencePhoneEntryController} (Telegram-iOS release-13.5,
 * submodules/AuthorizationUI/Sources/AuthorizationSequencePhoneEntryController.swift),
 * limited to the login flow (account == nil, i.e. the "Your Phone" phone-entry screen).
 */
public final class AuthorizationSequencePhoneEntryController {
    private final WeakReference<BaseFragment> fragmentRef;
    private final IosLoginTheme theme;
    private final IosLoginStrings strings;
    private final IosLoginHost host;
    private final AuthorizationSequencePhoneEntryControllerNode node;
    private final boolean hasOtherAccounts;
    private final String currentAccountPhone;

    private PhoneConfirmationController confirmationController;
    private boolean confirmationDismissing = false;

    /** Host callbacks implemented by LoginActivity.PhoneView. */
    public interface IosLoginHost {
        void loginWithNumber(String number, boolean syncContacts);
        void selectCountryCode();
        void switchToAccount(int account);
        void back();
        void debugAction();
        void layoutIosPhoneEntry();
    }

    public AuthorizationSequencePhoneEntryController(BaseFragment fragment, ViewGroup hostContainer,
                                                     boolean hasOtherAccounts, String currentAccountPhone,
                                                     IosLoginHost host) {
        this.fragmentRef = new WeakReference<>(fragment);
        Context context = hostContainer.getContext();
        this.theme = IosLoginTheme.current();
        this.strings = new IosLoginStrings(context);
        this.host = host;
        this.hasOtherAccounts = hasOtherAccounts;
        this.currentAccountPhone = currentAccountPhone;

        node = new AuthorizationSequencePhoneEntryControllerNode(context, theme, strings, hasOtherAccounts);
        node.setVisibility(View.GONE);
        node.selectCountryCode = () -> {
            if (host != null) host.selectCountryCode();
        };
        node.checkPhone = this::nextPressed;
        node.debugAction = () -> {
            if (host != null) host.debugAction();
        };

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        hostContainer.addView(node, lp);
    }

    public AuthorizationSequencePhoneEntryControllerNode getNode() {
        return node;
    }

    public void setVisible(boolean visible) {
        if (visible) {
            node.setVisibility(View.VISIBLE);
            if (host != null) host.layoutIosPhoneEntry();
        } else {
            if (confirmationController != null) {
                dismissConfirmation();
            }
            node.setVisibility(View.GONE);
        }
    }

    /** viewWillDisappear: confirmationController.transitionOut(). */
    public void onHide() {
        if (confirmationController != null) {
            PhoneConfirmationController controller = confirmationController;
            confirmationController = null;
            confirmationDismissing = true;
            controller.cancel = null;
            if (controller.getParent() instanceof ViewGroup) {
                ((ViewGroup) controller.getParent()).removeView(controller);
            }
        }
    }

    /** updateData(countryCode:countryName:number:) L127-132. */
    public void updateData(int countryCode, String countryName, String number) {
        node.setCodeAndNumber(countryCode, countryName, number);
    }

    /** node.updateCountryCode() L577-580. */
    public void updateCountryCode() {
        node.updateCountryCode();
    }

    /** controller.inProgress didSet L50-56. */
    public void setInProgress(boolean inProgress) {
        node.setInProgress(inProgress);
        if (confirmationController != null) {
            confirmationController.setInProgress(inProgress);
        }
    }

    public boolean isInProgress() {
        return node.isInProgress();
    }

    public boolean isConfirming() {
        return confirmationController != null;
    }

    /** activateInput() L697-699, invoked when the screen becomes visible. */
    public void activateInput() {
        node.activateInput();
    }

    /** dismissConfirmation() L379-382. */
    public void dismissConfirmation() {
        PhoneConfirmationController controller = confirmationController;
        confirmationController = null;
        if (controller != null) {
            confirmationDismissing = true;
            controller.cancel = null;
            animateConfirmationOut(controller);
        }
    }

    /** nextPressed() L384-435. */
    public void nextPressed() {
        if (confirmationController != null) {
            return;
        }
        PhoneInputNode.CountryNameAndNumber codeAndNumber = node.getCodeAndNumber();
        String number = codeAndNumber.number == null ? "" : codeAndNumber.number;
        if (number.isEmpty()) {
            performErrorHaptic();
            node.animateError();
            return;
        }

        String logInNumber = PhoneNumbers.cleanPhoneNumber(node.getCurrentNumber(), true);
        int existingAccount = -1;
        if (hasOtherAccounts) {
            int count = org.telegram.messenger.UserConfig.getActivatedAccountsCount();
            for (int a = 0; a < count; a++) {
                org.telegram.messenger.UserConfig config = org.telegram.messenger.UserConfig.getInstance(a);
                if (!config.isClientActivated() || config.getCurrentUser() == null) {
                    continue;
                }
                String phone = config.getCurrentUser().phone;
                if (PhoneNumbers.cleanPhoneNumber(phone, true).equals(logInNumber)) {
                    existingAccount = a;
                }
            }
        }

        BaseFragment fragment = fragmentRef.get();
        if (existingAccount != -1) {
            final int account = existingAccount;
            boolean canSwitch = currentAccountPhone == null
                    || !PhoneNumbers.cleanPhoneNumber(currentAccountPhone, true).equals(logInNumber);
            if (fragment == null || fragment.getParentActivity() == null) {
                return;
            }
            AlertDialog.Builder builder = new AlertDialog.Builder(fragment.getParentActivity());
            builder.setMessage(strings.loginPhoneNumberAlreadyAuthorized());
            if (canSwitch) {
                builder.setPositiveButton(strings.loginPhoneNumberAlreadyAuthorizedSwitch(), (dialog, which) -> {
                    if (host != null) {
                        host.switchToAccount(account);
                        host.back();
                    }
                });
                builder.setNegativeButton(strings.commonOK(), null);
            } else {
                builder.setPositiveButton(strings.commonOK(), null);
            }
            fragment.showDialog(builder.create());
        } else {
            Context context = node.getContext();
            int widthDp = context.getResources().getDisplayMetrics().widthPixels
                    / Math.max(1, (int) AndroidUtilities.density);
            if (widthDp > 320) {
                String code = node.getFormattedCode();
                String formattedNumber = node.getFormattedNumber();
                showConfirmation(code, formattedNumber);
            } else {
                if (fragment == null || fragment.getParentActivity() == null) {
                    return;
                }
                AlertDialog.Builder builder = new AlertDialog.Builder(fragment.getParentActivity());
                builder.setTitle(logInNumber);
                builder.setMessage(strings.loginPhoneNumberConfirmation());
                builder.setNegativeButton(strings.loginEdit(), null);
                builder.setPositiveButton(strings.loginYes(), (dialog, which) -> {
                    if (host != null) {
                        host.loginWithNumber(node.getCurrentNumber(), node.getSyncContacts());
                    }
                });
                fragment.showDialog(builder.create());
            }
        }
    }

    private void showConfirmation(String code, String formattedNumber) {
        ViewGroup hostContainer = (ViewGroup) node.getParent();
        if (hostContainer == null) {
            return;
        }
        final PhoneConfirmationController controller =
                new PhoneConfirmationController(hostContainer.getContext(), theme, strings, code, formattedNumber);
        confirmationController = controller;
        confirmationDismissing = false;
        controller.setVisibility(View.INVISIBLE);
        controller.proceed = () -> {
            if (host != null) {
                host.loginWithNumber(node.getCurrentNumber(), node.getSyncContacts());
            }
        };
        controller.cancel = () -> {
            if (confirmationDismissing) {
                return;
            }
            confirmationDismissing = true;
            animateConfirmationOut(controller);
        };
        if (hostContainer instanceof FrameLayout) {
            hostContainer.addView(controller, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            hostContainer.addView(controller);
        }
        controller.post(() -> {
            if (confirmationDismissing || controller.getParent() == null) {
                return;
            }
            controller.setVisibility(View.VISIBLE);
            if (host != null) {
                host.layoutIosPhoneEntry();
            }
            int w = hostContainer.getWidth();
            int h = hostContainer.getHeight();
            if (w > 0 && h > 0) {
                // Lay the overlay out synchronously so animateIn() sees real frames for the shared elements.
                controller.layout(0, 0, w, h);
            }
            controller.animateIn(node.getCodeNode(), node.getNumberNode(), node.getButtonNode(), null);
        });
    }

    private void animateConfirmationOut(PhoneConfirmationController controller) {
        controller.animateOut(node.getCodeNode(), node.getNumberNode(), node.getButtonNode(), () -> {
            if (confirmationController == controller) {
                confirmationController = null;
            }
            if (controller.getParent() instanceof ViewGroup) {
                ((ViewGroup) controller.getParent()).removeView(controller);
            }
        });
    }

    private void performErrorHaptic() {
        try {
            View view = node;
            view.performHapticFeedback(android.view.HapticFeedbackConstants.REJECT, 0);
        } catch (Throwable ignore) {
        }
    }
}
