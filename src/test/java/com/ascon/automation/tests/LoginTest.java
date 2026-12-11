package com.ascon.automation.tests;

import com.ascon.automation.config.ConfigManager;
import com.ascon.automation.core.StepLogger;
import com.ascon.automation.models.TestCaseInfo;
import com.ascon.automation.models.TestType;
import com.ascon.automation.pages.AssetListPage;
import com.ascon.automation.pages.LoginPage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.TimeoutError;
import com.microsoft.playwright.assertions.LocatorAssertions;

import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions
        .PlaywrightAssertions.assertThat;

public class LoginTest extends BaseTest {

    private LoginPage loginPage;

    @BeforeMethod(alwaysRun = true)
    public void initializeLoginPage() {

        loginPage = new LoginPage(page);
    }

    // ==================================================
    // LOGIN_8 - VERIFY PASSWORD MASKING
    // ==================================================

    @Test(priority = 8)
    @TestCaseInfo(
            id = "LOGIN_8",
            type = TestType.FUNCTIONAL,
            preconditions = "Application login page is accessible",
            module = "Login",
            scenario = "Verify default password masking",
            expectedResult =
                    "Password should be masked by default"
    )
    public void verifyPasswordMasking() {

        assertThat(loginPage.getPasswordInput())
                .isVisible();

        StepLogger.pass(
                "Verify password field visibility",
                "Password field should be visible",
                "Password field is visible");

        String samplePassword = ConfigManager.get(
                "login.visibility.password");

        loginPage.enterPassword(samplePassword);

        assertThat(loginPage.getPasswordInput())
                .hasValue(samplePassword);

        StepLogger.pass(
                "Enter sample password",
                "Password field should accept input",
                "Sample password entered successfully");

        assertThat(loginPage.getPasswordInput())
                .hasAttribute("type", "password");

        StepLogger.pass(
                "Verify password masking",
                "Password field type should be password",
                "Password is masked by default");

        assertThat(loginPage.getShowPasswordButton())
                .isVisible();

        StepLogger.pass(
                "Verify show password control",
                "Show password control should be visible",
                "Show password control is visible");
    }

    // ==================================================
    // LOGIN_9 - VERIFY SHOW PASSWORD
    // ==================================================

    @Test(priority = 9)
    @TestCaseInfo(
            id = "LOGIN_9",
            type = TestType.FUNCTIONAL,
            preconditions = "Application login page is accessible",
            module = "Login",
            scenario = "Verify show password functionality",
            expectedResult =
                    "Password should become visible without changing its value"
    )
    public void verifyShowPassword() {

        String samplePassword = ConfigManager.get(
                "login.visibility.password");

        loginPage.enterPassword(samplePassword);

        assertThat(loginPage.getPasswordInput())
                .hasAttribute("type", "password");

        StepLogger.pass(
                "Verify initial password state",
                "Password should initially be masked",
                "Password is masked");

        loginPage.showPassword();

        assertThat(loginPage.getPasswordInput())
                .hasAttribute("type", "text");

        StepLogger.pass(
                "Click show password control",
                "Password should become visible",
                "Password field type changed to text");

        assertThat(loginPage.getPasswordInput())
                .hasValue(samplePassword);

        StepLogger.pass(
                "Verify password value preservation",
                "Password value should remain unchanged",
                "Password value is unchanged");

        assertThat(loginPage.getHidePasswordButton())
                .isVisible();

        StepLogger.pass(
                "Verify hide password control",
                "Hide password control should be visible",
                "Hide password control is visible");
    }

    // ==================================================
    // LOGIN_10 - VERIFY HIDE PASSWORD
    // ==================================================

    @Test(priority = 10)
    @TestCaseInfo(
            id = "LOGIN_10",
            type = TestType.FUNCTIONAL,
            preconditions = "Application login page is accessible",
            module = "Login",
            scenario = "Verify hide password functionality",
            expectedResult =
                    "Visible password should become masked without changing its value"
    )
    public void verifyHidePassword() {

        String samplePassword = ConfigManager.get(
                "login.visibility.password");

        loginPage.enterPassword(samplePassword);

        loginPage.showPassword();

        assertThat(loginPage.getPasswordInput())
                .hasAttribute("type", "text");

        StepLogger.pass(
                "Make password visible",
                "Password field type should be text",
                "Password is visible");

        loginPage.hidePassword();

        assertThat(loginPage.getPasswordInput())
                .hasAttribute("type", "password");

        StepLogger.pass(
                "Click hide password control",
                "Password should become masked",
                "Password field type changed to password");

        assertThat(loginPage.getPasswordInput())
                .hasValue(samplePassword);

        StepLogger.pass(
                "Verify password value preservation",
                "Password value should remain unchanged",
                "Password value is unchanged");

        assertThat(loginPage.getShowPasswordButton())
                .isVisible();

        StepLogger.pass(
                "Verify show password control",
                "Show password control should be visible",
                "Show password control is visible");
    }


    // ==================================================
    // REUSABLE AUTHENTICATION VERIFICATION
    // ==================================================

    private void verifyLoginRejected() {

        String loginUrl = ConfigManager.getBaseUrl();
        String authenticatedUrl = ConfigManager.getLoginSuccessUrl();
        int observationMs = ConfigManager.getInt("login.rejection.observation.ms", 3000);
        Locator authenticatedHeading = new AssetListPage(page).heading();

        try {
            if (loginUrl.equals(authenticatedUrl)) {
                authenticatedHeading.waitFor(
                        new Locator.WaitForOptions().setTimeout(observationMs));
            } else {
                page.waitForURL(authenticatedUrl,
                        new Page.WaitForURLOptions().setTimeout(observationMs));
            }
            Assert.fail("Authenticated application opened after an invalid login attempt");
        } catch (TimeoutError expected) {
            // Continue checking the unauthenticated UI after the observation window.
        }

        assertThat(page)
                .hasURL(loginUrl);

        assertThat(authenticatedHeading)
                .isHidden();

        StepLogger.pass(
                "Verify login navigation",
                "Application should stay on the login page and keep Asset Inventory hidden",
                "Login URL retained and Asset Inventory is hidden");

        assertThat(loginPage.getUsernameInput())
                .isVisible();

        assertThat(loginPage.getPasswordInput())
                .isVisible();

        assertThat(loginPage.getLoginButton())
                .isVisible();

        StepLogger.pass(
                "Verify login interface",
                "Login interface should remain available",
                "Username, password and Login controls are visible");
    }

    // ==================================================
    // LOGIN_1 - VALID CREDENTIALS
    // ==================================================

    @Test(priority = 1)
    @TestCaseInfo(
            id = "LOGIN_1",
            type = TestType.POSITIVE,
            preconditions = "Application login page is accessible",
            module = "Login",
            scenario = "Verify login with valid credentials",
            expectedResult =
                    "User should navigate to the authenticated application"
    )
    public void verifyValidCredentials() {

        loginPage.enterUsername(
                ConfigManager.getUsername());

        StepLogger.pass(
                "Enter valid username",
                "Configured username should be entered",
                "Configured username entered");

        loginPage.enterPassword(
                ConfigManager.getPassword());

        StepLogger.pass(
                "Enter valid password",
                "Configured password should be entered",
                "Configured password entered");

        loginPage.clickLogin();

        assertThat(page)
                .hasURL(ConfigManager.getLoginSuccessUrl());

        StepLogger.pass(
                "Verify successful login navigation",
                "Application should navigate to authenticated URL",
                page.url());

        assertThat(loginPage.getUsernameInput())
                .isHidden();

        assertThat(loginPage.getPasswordInput())
                .isHidden();

        StepLogger.pass(
                "Verify login interface is dismissed",
                "Login fields should no longer be visible",
                "Login interface is not displayed");

        int timeout = ConfigManager.getInt("login.authentication.timeout",
                ConfigManager.getInt("timeout", 30000));

        assertThat(new AssetListPage(page).heading())
                .isVisible(new LocatorAssertions.IsVisibleOptions().setTimeout(timeout));

        Locator loading = page.getByText(Pattern.compile("^Loading(?:\\.\\.\\.|…)$"))
                .filter(new Locator.FilterOptions().setVisible(true));

        assertThat(loading)
                .hasCount(0, new LocatorAssertions.HasCountOptions().setTimeout(timeout));

        StepLogger.pass(
                "Verify authenticated page is ready",
                "Asset Inventory should be visible after loading",
                "Asset Inventory is visible and the loading indicator is gone");
    }

    // ==================================================
    // LOGIN_2 - INVALID CREDENTIALS
    // ==================================================

    @Test(priority = 2)
    @TestCaseInfo(
            id = "LOGIN_2",
            type = TestType.NEGATIVE,
            preconditions = "Application login page is accessible",
            module = "Login",
            scenario = "Verify login with invalid credentials",
            expectedResult =
                    "Invalid credentials should not grant application access"
    )
    public void verifyInvalidCredentials() {

        loginPage.enterUsername(
                ConfigManager.get("login.invalid.username"));

        StepLogger.pass(
                "Enter invalid username",
                "Invalid test username should be entered",
                "Invalid username entered");

        loginPage.enterPassword(
                ConfigManager.get("login.invalid.password"));

        StepLogger.pass(
                "Enter invalid password",
                "Invalid test password should be entered",
                "Invalid password entered");

        loginPage.clickLogin();

        verifyLoginRejected();
    }

    // ==================================================
    // LOGIN_3 - VALID USERNAME AND INVALID PASSWORD
    // ==================================================

    @Test(priority = 3)
    @TestCaseInfo(
            id = "LOGIN_3",
            type = TestType.NEGATIVE,
            preconditions = "Application login page is accessible",
            module = "Login",
            scenario = "Verify valid username with invalid password",
            expectedResult =
                    "Incorrect password should not grant application access"
    )
    public void verifyInvalidPassword() {

        loginPage.enterUsername(
                ConfigManager.getUsername());

        StepLogger.pass(
                "Enter valid username",
                "Configured username should be entered",
                "Valid username entered");

        loginPage.enterPassword(
                ConfigManager.get("login.invalid.password"));

        StepLogger.pass(
                "Enter invalid password",
                "Invalid password should be entered",
                "Invalid password entered");

        loginPage.clickLogin();

        verifyLoginRejected();
    }

    // ==================================================
    // LOGIN_4 - INVALID USERNAME AND VALID PASSWORD
    // ==================================================

    @Test(priority = 4)
    @TestCaseInfo(
            id = "LOGIN_4",
            type = TestType.NEGATIVE,
            preconditions = "Application login page is accessible",
            module = "Login",
            scenario = "Verify invalid username with valid password",
            expectedResult =
                    "Incorrect username should not grant application access"
    )
    public void verifyInvalidUsername() {

        loginPage.enterUsername(
                ConfigManager.get("login.invalid.username"));

        StepLogger.pass(
                "Enter invalid username",
                "Invalid username should be entered",
                "Invalid username entered");

        loginPage.enterPassword(
                ConfigManager.getPassword());

        StepLogger.pass(
                "Enter valid password",
                "Configured password should be entered",
                "Configured password entered");

        loginPage.clickLogin();

        verifyLoginRejected();
    }

    // ==================================================
    // LOGIN_5 - EMPTY USERNAME
    // ==================================================

    @Test(priority = 5)
    @TestCaseInfo(
            id = "LOGIN_5",
            type = TestType.NEGATIVE,
            preconditions = "Application login page is accessible",
            module = "Login",
            scenario = "Verify login with empty username",
            expectedResult =
                    "Login should not succeed without a username"
    )
    public void verifyEmptyUsername() {

        loginPage.clearUsername();

        assertThat(loginPage.getUsernameInput())
                .hasValue("");

        StepLogger.pass(
                "Leave username empty",
                "Username field should be empty",
                "Username field is empty");

        loginPage.enterPassword(
                ConfigManager.getPassword());

        StepLogger.pass(
                "Enter password",
                "Configured password should be entered",
                "Password entered");

        loginPage.clickLogin();

        verifyLoginRejected();
    }

    // ==================================================
    // LOGIN_6 - EMPTY PASSWORD
    // ==================================================

    @Test(priority = 6)
    @TestCaseInfo(
            id = "LOGIN_6",
            type = TestType.NEGATIVE,
            preconditions = "Application login page is accessible",
            module = "Login",
            scenario = "Verify login with empty password",
            expectedResult =
                    "Login should not succeed without a password"
    )
    public void verifyEmptyPassword() {

        loginPage.enterUsername(
                ConfigManager.getUsername());

        StepLogger.pass(
                "Enter valid username",
                "Configured username should be entered",
                "Username entered");

        loginPage.clearPassword();

        assertThat(loginPage.getPasswordInput())
                .hasValue("");

        StepLogger.pass(
                "Leave password empty",
                "Password field should be empty",
                "Password field is empty");

        loginPage.clickLogin();

        verifyLoginRejected();
    }

    // ==================================================
    // LOGIN_7 - BOTH FIELDS EMPTY
    // ==================================================

    @Test(priority = 7)
    @TestCaseInfo(
            id = "LOGIN_7",
            type = TestType.NEGATIVE,
            preconditions = "Application login page is accessible",
            module = "Login",
            scenario = "Verify login with both fields empty",
            expectedResult =
                    "Login should not succeed with empty credentials"
    )
    public void verifyBothFieldsEmpty() {

        loginPage.clearCredentials();

        assertThat(loginPage.getUsernameInput())
                .hasValue("");

        StepLogger.pass(
                "Verify empty username",
                "Username field should be empty",
                "Username field is empty");

        assertThat(loginPage.getPasswordInput())
                .hasValue("");

        StepLogger.pass(
                "Verify empty password",
                "Password field should be empty",
                "Password field is empty");

        loginPage.clickLogin();

        verifyLoginRejected();
    }




    // ==================================================
    // LOGIN_11 - LOGIN USING ENTER KEY
    // ==================================================

    @Test(priority = 11)
    @TestCaseInfo(
            id = "LOGIN_11",
            type = TestType.POSITIVE,
            preconditions = "Application login page is accessible",
            module = "Login",
            scenario = "Verify login using Enter key",
            expectedResult =
                    "Valid credentials submitted using Enter should authenticate successfully"
    )
    public void verifyLoginUsingEnterKey() {

        loginPage.enterUsername(
                ConfigManager.getUsername());

        StepLogger.pass(
                "Enter valid username",
                "Configured username should be entered",
                "Username entered successfully");

        loginPage.enterPassword(
                ConfigManager.getPassword());

        StepLogger.pass(
                "Enter valid password",
                "Configured password should be entered",
                "Password entered successfully");

        loginPage.submitUsingEnter();

        assertThat(page)
                .hasURL(ConfigManager.getLoginSuccessUrl());

        StepLogger.pass(
                "Submit credentials using Enter key",
                "Application should navigate to authenticated URL",
                page.url());

        assertThat(loginPage.getUsernameInput())
                .isHidden();

        assertThat(loginPage.getPasswordInput())
                .isHidden();

        StepLogger.pass(
                "Verify successful authentication",
                "Login interface should no longer be displayed",
                "Login interface is dismissed");
    }

    // ==================================================
    // LOGIN_12 - TAB KEY NAVIGATION
    // ==================================================

    @Test(priority = 12)
    @TestCaseInfo(
            id = "LOGIN_12",
            type = TestType.FUNCTIONAL,
            preconditions = "Application login page is accessible",
            module = "Login",
            scenario = "Verify keyboard navigation using Tab key",
            expectedResult =
                    "Keyboard focus should move logically through login controls"
    )
    public void verifyTabNavigation() {

        loginPage.focusUsername();

        assertThat(loginPage.getUsernameInput())
                .isFocused();

        StepLogger.pass(
                "Focus username field",
                "Username field should receive keyboard focus",
                "Username field is focused");

        loginPage.pressTab();

        assertThat(loginPage.getPasswordInput())
                .isFocused();

        StepLogger.pass(
                "Navigate from username using Tab",
                "Password field should receive keyboard focus",
                "Password field is focused");

        boolean loginButtonReached = false;

        // Allow intermediate password visibility controls.
        for (int i = 0; i < 5; i++) {

            loginPage.pressTab();

            if (loginPage.isLoginButtonFocused()) {

                loginButtonReached = true;
                break;
            }
        }

        org.testng.Assert.assertTrue(
                loginButtonReached,
                "Login button should be reachable using Tab");

        StepLogger.pass(
                "Navigate to Login button",
                "Login button should be keyboard accessible",
                "Login button reached using Tab navigation");

        assertThat(loginPage.getLoginButton())
                .isFocused();

        StepLogger.pass(
                "Verify final keyboard focus",
                "Login button should receive keyboard focus",
                "Login button is focused");
    }

    // ==================================================
    // LOGIN_13 - WHITESPACE-ONLY CREDENTIALS
    // ==================================================

    @Test(priority = 13)
    @TestCaseInfo(
            id = "LOGIN_13",
            type = TestType.NEGATIVE,
            preconditions = "Application login page is accessible",
            module = "Login",
            scenario = "Verify login with whitespace-only credentials",
            expectedResult =
                    "Whitespace-only credentials should not grant application access"
    )
    public void verifyWhitespaceCredentials() {

        loginPage.enterUsername("   ");

        String usernameValue =
                loginPage.getUsernameValue();

        org.testng.Assert.assertTrue(
                usernameValue.isBlank(),
                "Username should contain only whitespace or be empty");

        StepLogger.pass(
                "Enter whitespace-only username",
                "Username should contain no meaningful characters",
                "Username is blank");

        loginPage.enterPassword("   ");

        org.testng.Assert.assertTrue(
                loginPage.getPasswordInput()
                        .inputValue().isBlank(),
                "Password should contain only whitespace or be empty");

        StepLogger.pass(
                "Enter whitespace-only password",
                "Password should contain no meaningful characters",
                "Password is blank");

        loginPage.clickLogin();

        verifyLoginRejected();
    }

    // ==================================================
    // LOGIN_14 - PASSWORD CASE SENSITIVITY
    // ==================================================

    @Test(priority = 14)
    @TestCaseInfo(
            id = "LOGIN_14",
            type = TestType.NEGATIVE,
            preconditions = "Application login page is accessible",
            module = "Login",
            scenario = "Verify password case sensitivity",
            expectedResult =
                    "Password with modified letter case should be rejected"
    )
    public void verifyPasswordCaseSensitivity() {

        String validPassword =
                ConfigManager.getPassword();

        StringBuilder modifiedPassword =
                new StringBuilder();

        for (char character : validPassword.toCharArray()) {

            if (Character.isUpperCase(character)) {

                modifiedPassword.append(
                        Character.toLowerCase(character));

            } else if (Character.isLowerCase(character)) {

                modifiedPassword.append(
                        Character.toUpperCase(character));

            } else {

                modifiedPassword.append(character);
            }
        }

        String caseChangedPassword =
                modifiedPassword.toString();

        if (validPassword.equals(caseChangedPassword)) {

            throw new org.testng.SkipException(
                    "Configured password contains no case-changeable characters");
        }

        loginPage.enterUsername(
                ConfigManager.getUsername());

        StepLogger.pass(
                "Enter valid username",
                "Configured username should be entered",
                "Valid username entered");

        loginPage.enterPassword(caseChangedPassword);

        StepLogger.pass(
                "Enter password with modified case",
                "Password letter case should differ from configured password",
                "Password case modified without exposing credentials");

        loginPage.clickLogin();

        verifyLoginRejected();
    }

    // ==================================================
    // LOGIN_15 - LOGIN PAGE REFRESH
    // ==================================================

    @Test(priority = 15)
    @TestCaseInfo(
            id = "LOGIN_15",
            type = TestType.FUNCTIONAL,
            preconditions = "Application login page is accessible",
            module = "Login",
            scenario = "Verify login page refresh functionality",
            expectedResult =
                    "Login page should reload with usable controls and masked password field"
    )
    public void verifyLoginPageRefresh() {

        loginPage.enterUsername(
                ConfigManager.get("login.invalid.username"));

        loginPage.enterPassword(
                ConfigManager.get("login.visibility.password"));

        loginPage.showPassword();

        assertThat(loginPage.getPasswordInput())
                .hasAttribute("type", "text");

        StepLogger.pass(
                "Prepare login page before refresh",
                "Login fields should accept sample data",
                "Sample credentials entered and password made visible");

        loginPage.refreshPage();

        assertThat(page)
                .hasURL(ConfigManager.getBaseUrl());

        StepLogger.pass(
                "Refresh login page",
                "Login page URL should remain unchanged",
                page.url());

        assertThat(loginPage.getUsernameInput())
                .isVisible();

        assertThat(loginPage.getPasswordInput())
                .isVisible();

        assertThat(loginPage.getLoginButton())
                .isVisible();

        StepLogger.pass(
                "Verify login interface after refresh",
                "All login controls should remain available",
                "Username, password and Login controls are visible");

        assertThat(loginPage.getPasswordInput())
                .hasAttribute("type", "password");

        StepLogger.pass(
                "Verify password masking after refresh",
                "Password field should return to masked state",
                "Password field is masked");

        assertThat(loginPage.getLoginButton())
                .isEnabled();

        StepLogger.pass(
                "Verify Login button availability",
                "Login button should remain usable",
                "Login button is enabled");
    }


}
