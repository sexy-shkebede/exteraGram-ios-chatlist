package com.exteragram.messenger.ios.login;

import android.content.Context;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;

/**
 * Exact iOS 13.5 en.lproj/Localizable.strings values used by the phone-entry flow.
 * Android resource strings are defined in res/values/strings.xml with the IosLogin* prefix.
 */
public final class IosLoginStrings {
    private final Context context;

    public IosLoginStrings(Context context) {
        this.context = context;
    }

    private String s(int resId) {
        return LocaleController.getString(resId);
    }

    public String loginPhoneTitle() {
        return s(R.string.IosLoginPhoneTitle);                 // "Your Phone"
    }

    public String loginNewNumber() {
        return s(R.string.IosLoginNewNumber);                  // "New Number"
    }

    public String loginPhoneAndCountryHelp() {
        return s(R.string.IosLoginPhoneAndCountryHelp);        // "Please confirm your country code\nand enter your phone number."
    }

    public String changePhoneNumberNumberHelp() {
        return "We will send an SMS with a confirmation code to your new number.";
    }

    public String loginPhoneWithPasskeySubtitle() {
        return s(R.string.IosLoginPhoneWithPasskeySubtitle);   // "Enter your phone number\nor log in using Passkey >"
    }

    public String loginContinue() {
        return s(R.string.IosLoginContinue);                   // "Continue"
    }

    public String loginSelectCountry() {
        return s(R.string.IosLoginSelectCountry);              // "Country"
    }

    public String loginPhonePlaceholder() {
        return s(R.string.IosLoginPhonePlaceholder);           // "Your phone number"
    }

    public String loginPhoneNumberConfirmation() {
        return s(R.string.IosLoginPhoneNumberConfirmation);    // "Is this the correct number?"
    }

    public String loginEdit() {
        return s(R.string.IosLoginEdit);                       // "Edit"
    }

    public String loginYes() {
        return s(R.string.IosLoginYes);                        // "Yes"
    }

    public String privacyContactsSync() {
        return s(R.string.IosLoginPrivacyContactsSync);        // "Sync Contacts"
    }

    public String loginAnonymousNumbers() {
        return s(R.string.IosLoginAnonymousNumbers);           // "Anonymous Numbers"
    }

    public String loginPhoneNumberAlreadyAuthorized() {
        return s(R.string.IosLoginPhoneNumberAlreadyAuthorized);
    }

    public String loginPhoneNumberAlreadyAuthorizedSwitch() {
        return s(R.string.IosLoginPhoneNumberAlreadyAuthorizedSwitch);
    }

    public String commonOK() {
        return s(R.string.IosLoginCommonOK);
    }

    public String loginVoiceOverPhoneCountryCode() {
        return "Phone country code";
    }

    public String loginVoiceOverPhoneNumber() {
        return "Phone number";
    }
}
