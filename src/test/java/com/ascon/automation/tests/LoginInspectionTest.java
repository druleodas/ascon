package com.ascon.automation.tests;

import com.ascon.automation.config.ConfigManager;
import com.ascon.automation.pages.LoginPage;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.AriaRole;

import org.testng.annotations.Test;

public class LoginInspectionTest extends BaseTest {

    @Test
    public void inspectLoginBehaviour() {

        LoginPage loginPage = new LoginPage(page);

        String samplePassword = ConfigManager.get(
                "login.invalid.password");

        // Inspect empty username validation

        System.out.println("\n===== EMPTY USERNAME =====");

        loginPage.clearCredentials();
        loginPage.enterPassword(samplePassword);
        loginPage.clickLogin();

        printValidation(loginPage);

        // Inspect empty password validation

        page.reload();

        System.out.println("\n===== EMPTY PASSWORD =====");

        loginPage.enterUsername(
                ConfigManager.get("login.invalid.username"));

        loginPage.clickLogin();

        printValidation(loginPage);

        // Inspect both empty fields

        page.reload();

        System.out.println("\n===== BOTH FIELDS EMPTY =====");

        loginPage.clearCredentials();
        loginPage.clickLogin();

        printValidation(loginPage);

        // Inspect invalid credentials

        page.reload();

        System.out.println("\n===== INVALID CREDENTIALS =====");

        loginPage.login(
                ConfigManager.get("login.invalid.username"),
                samplePassword);

        // Temporary observation delay for diagnostics only
        page.waitForTimeout(2000);

        printValidation(loginPage);

        // Inspect successful authentication

        page.reload();

        System.out.println("\n===== VALID CREDENTIALS =====");

        loginPage.login(
                ConfigManager.getUsername(),
                ConfigManager.getPassword());

        // Temporary observation delay for diagnostics only
        page.waitForTimeout(3000);

        System.out.println("Current URL: " + page.url());
        System.out.println("Page Title: " + page.title());

        System.out.println("Login page displayed: "
                + loginPage.isLoginPageDisplayed());

        System.out.println("\nVisible navigation links:");

        for (Locator link :
                page.getByRole(AriaRole.LINK).all()) {

            if (link.isVisible()) {

                String name = link.innerText().trim();

                if (!name.isEmpty()) {
                    System.out.println(name);
                }
            }
        }
    }

    private void printValidation(LoginPage loginPage) {

        System.out.println("Current URL: " + page.url());

        System.out.println("Username validation: "
                + loginPage.getUsernameValidationMessage());

        System.out.println("Password validation: "
                + loginPage.getPasswordValidationMessage());

        System.out.println("Username valid: "
                + loginPage.isUsernameValid());

        System.out.println("Password valid: "
                + loginPage.isPasswordValid());

        System.out.println("Login page displayed: "
                + loginPage.isLoginPageDisplayed());

        System.out.println("Visible page text:");

        System.out.println(
                page.locator("body").innerText());
    }
}
