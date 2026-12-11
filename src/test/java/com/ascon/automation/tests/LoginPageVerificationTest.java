package com.ascon.automation.tests;

import com.ascon.automation.config.ConfigManager;
import com.ascon.automation.core.StepLogger;
import com.ascon.automation.models.TestCaseInfo;
import com.ascon.automation.pages.LoginPage;

import org.testng.Assert;
import org.testng.annotations.Test;

import static com.microsoft.playwright.assertions
        .PlaywrightAssertions.assertThat;

public class LoginPageVerificationTest extends BaseTest {

    @Test
    @TestCaseInfo(
            id = "FRAMEWORK_003",
            module = "Framework",
            scenario = "Verify Login Page Object Model",
            expectedResult =
                    "Login page elements and reusable operations should work correctly"
    )
    public void verifyLoginPageObjectModel() {

        LoginPage loginPage = new LoginPage(page);

        // Step 1 - Verify username field

        assertThat(loginPage.getUsernameInput())
                .isVisible();

        StepLogger.pass(
                "Verify username field",
                "Username field should be visible",
                "Username field is visible");

        // Step 2 - Verify password field

        assertThat(loginPage.getPasswordInput())
                .isVisible();

        StepLogger.pass(
                "Verify password field",
                "Password field should be visible",
                "Password field is visible");

        // Step 3 - Verify Login button

        assertThat(loginPage.getLoginButton())
                .isVisible();

        StepLogger.pass(
                "Verify Login button",
                "Login button should be visible",
                "Login button is visible");

        // Step 4 - Enter sample username

        String sampleUsername = ConfigManager.get(
                "login.invalid.username");

        loginPage.enterUsername(sampleUsername);

        assertThat(loginPage.getUsernameInput())
                .hasValue(sampleUsername);

        StepLogger.pass(
                "Verify username input operation",
                "Username field should accept input",
                "Sample username entered successfully");

        // Step 5 - Enter sample password

        String samplePassword = ConfigManager.get(
                "login.visibility.password");

        loginPage.enterPassword(samplePassword);

        assertThat(loginPage.getPasswordInput())
                .hasValue(samplePassword);

        StepLogger.pass(
                "Verify password input operation",
                "Password field should accept input",
                "Sample password entered successfully");

        // Step 6 - Verify default password masking

        assertThat(loginPage.getPasswordInput())
                .hasAttribute("type", "password");

        StepLogger.pass(
                "Verify default password masking",
                "Password field type should be password",
                loginPage.getPasswordFieldType());

        // Step 7 - Verify show password

        loginPage.showPassword();

        assertThat(loginPage.getPasswordInput())
                .hasAttribute("type", "text");

        StepLogger.pass(
                "Verify show password operation",
                "Password field type should change to text",
                loginPage.getPasswordFieldType());

        // Step 8 - Verify hide password

        loginPage.hidePassword();

        assertThat(loginPage.getPasswordInput())
                .hasAttribute("type", "password");

        StepLogger.pass(
                "Verify hide password operation",
                "Password field type should change to password",
                loginPage.getPasswordFieldType());

        // Step 9 - Verify clear operation

        loginPage.clearCredentials();

        assertThat(loginPage.getUsernameInput())
                .hasValue("");

        assertThat(loginPage.getPasswordInput())
                .hasValue("");

        StepLogger.pass(
                "Verify clear credentials operation",
                "Both input fields should be empty",
                "Username and password fields are empty");

        // Final verification

        Assert.assertTrue(
                loginPage.isLoginPageDisplayed(),
                "Login page should remain displayed");

        System.out.println(
                "[VERIFIED] Login Page Object Model is working");
    }
}
