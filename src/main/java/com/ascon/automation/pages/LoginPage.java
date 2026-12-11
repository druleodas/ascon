package com.ascon.automation.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.regex.Pattern;

public class LoginPage {

    private final Page page;

    private final Locator usernameInput;
    private final Locator passwordInput;
    private final Locator loginButton;
    private final Locator showPasswordButton;
    private final Locator hidePasswordButton;

    public LoginPage(Page page) {

        this.page = page;

        usernameInput = page.getByRole(
                AriaRole.TEXTBOX,
                new Page.GetByRoleOptions()
                        .setName("User Name")
                        .setExact(true));

        passwordInput = page.getByRole(
                AriaRole.TEXTBOX,
                new Page.GetByRoleOptions()
                        .setName("Password")
                        .setExact(true));

        loginButton = page.getByRole(
                AriaRole.BUTTON,
                new Page.GetByRoleOptions()
                        .setName(Pattern.compile("^Login")));

        showPasswordButton =
                page.getByTitle("Show Password");

        hidePasswordButton =
                page.getByTitle("Hide Password");
    }

    // ==================================================
    // LOGIN PAGE ELEMENTS
    // ==================================================

    public Locator getUsernameInput() {
        return usernameInput;
    }

    public Locator getPasswordInput() {
        return passwordInput;
    }

    public Locator getLoginButton() {
        return loginButton;
    }

    public Locator getShowPasswordButton() {
        return showPasswordButton;
    }

    public Locator getHidePasswordButton() {
        return hidePasswordButton;
    }

    // ==================================================
    // LOGIN OPERATIONS
    // ==================================================

    public void enterUsername(String username) {

        usernameInput.fill(username);
    }

    public void enterPassword(String password) {

        passwordInput.fill(password);
    }

    public void clickLogin() {

        loginButton.click();
    }

    public void login(String username, String password) {

        enterUsername(username);

        enterPassword(password);

        clickLogin();
    }

    public void clearUsername() {

        usernameInput.clear();
    }

    public void clearPassword() {

        passwordInput.clear();
    }

    public void clearCredentials() {

        clearUsername();

        clearPassword();
    }

    // ==================================================
    // PASSWORD VISIBILITY
    // ==================================================

    public void showPassword() {

        showPasswordButton.click();
    }

    public void hidePassword() {

        hidePasswordButton.click();
    }

    public String getPasswordFieldType() {

        return passwordInput.getAttribute("type");
    }

    public boolean isPasswordMasked() {

        return "password".equalsIgnoreCase(
                getPasswordFieldType());
    }

    public boolean isPasswordVisible() {

        return "text".equalsIgnoreCase(
                getPasswordFieldType());
    }

    // ==================================================
    // FIELD VALIDATION
    // ==================================================

    public String getUsernameValue() {

        return usernameInput.inputValue();
    }

    public boolean isUsernameEmpty() {

        return usernameInput.inputValue().isEmpty();
    }

    public boolean isPasswordEmpty() {

        return passwordInput.inputValue().isEmpty();
    }

    public boolean isLoginButtonEnabled() {

        return loginButton.isEnabled();
    }

    public boolean isLoginPageDisplayed() {

        return usernameInput.isVisible()
                && passwordInput.isVisible()
                && loginButton.isVisible();
    }

    public String getUsernameValidationMessage() {

        return (String) usernameInput.evaluate(
                "element => element.validationMessage");
    }

    public String getPasswordValidationMessage() {

        return (String) passwordInput.evaluate(
                "element => element.validationMessage");
    }

    public boolean isUsernameValid() {

        return Boolean.TRUE.equals(
                usernameInput.evaluate(
                        "element => element.validity.valid"));
    }

    public boolean isPasswordValid() {

        return Boolean.TRUE.equals(
                passwordInput.evaluate(
                        "element => element.validity.valid"));
    }

    // ==================================================
    // KEYBOARD OPERATIONS
    // ==================================================

    public void submitUsingEnter() {

        passwordInput.press("Enter");
    }

    public void focusUsername() {

        usernameInput.focus();
    }

    public void pressTab() {

        page.keyboard().press("Tab");
    }

    public boolean isUsernameFocused() {

        return Boolean.TRUE.equals(
                usernameInput.evaluate(
                        "element => document.activeElement === element"));
    }

    public boolean isPasswordFocused() {

        return Boolean.TRUE.equals(
                passwordInput.evaluate(
                        "element => document.activeElement === element"));
    }

    public boolean isLoginButtonFocused() {

        return Boolean.TRUE.equals(
                loginButton.evaluate(
                        "element => document.activeElement === element"));
    }

    // ==================================================
    // PAGE OPERATIONS
    // ==================================================

    public void refreshPage() {

        page.reload();
    }

    public String getCurrentUrl() {

        return page.url();
    }

    public String getPageTitle() {

        return page.title();
    }
}
