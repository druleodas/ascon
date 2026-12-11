package com.ascon.automation.core;

import com.ascon.automation.config.ConfigManager;
import com.ascon.automation.pages.LoginPage;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.TimeoutError;
import com.microsoft.playwright.assertions.LocatorAssertions;
import com.microsoft.playwright.assertions.PageAssertions;

import java.net.URI;
import java.util.Set;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class AuthenticationManager {

    private static final int MAX_ATTEMPTS = 3;
    private static final Set<Integer> RETRYABLE_STATUS = Set.of(500, 502, 503, 504);

    private AuthenticationManager() {
    }

    public static void login(Page page) {

        StepLogger.pass(
                "Load authentication configuration",
                "Environment credentials should be available",
                "Authentication configuration requested"
        );

        String username = ConfigManager.getUsername();
        String password = ConfigManager.getPassword();
        int timeout = ConfigManager.getInt("login.authentication.timeout", 10000);
        LoginPage loginPage = new LoginPage(page);

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            int status = signIn(page, loginPage, username, password, timeout);
            if (status < 400) break;
            if (attempt == MAX_ATTEMPTS || !RETRYABLE_STATUS.contains(status)) {
                String message = "Application sign-in returned HTTP " + status
                        + " after " + attempt + (attempt == 1 ? " attempt" : " attempts");
                System.out.println("[AUTH] " + message);
                throw new IllegalStateException(message);
            }

            System.out.println("[AUTH] Sign-in returned HTTP " + status + ". Retrying before the suite starts.");
            page.waitForTimeout(attempt * 1000.0);
            page.navigate(ConfigManager.getBaseUrl());
        }

        StepLogger.pass(
                "Authenticate application user",
                "User should be authenticated successfully",
                "Authenticated application page displayed"
        );

        System.out.println(
                "[AUTH] Authentication successful"
        );
    }

    private static int signIn(Page page, LoginPage loginPage, String username, String password, int timeout) {
        String endpoint = ConfigManager.get("login.request.path", "/api/auth/login");
        loginPage.enterUsername(username);
        loginPage.enterPassword(password);

        int status;
        try {
            status = page.waitForResponse(
                    response -> response.request().method().equals("POST")
                            && endpoint.equals(URI.create(response.url()).getPath()),
                    new Page.WaitForResponseOptions().setTimeout(timeout),
                    loginPage::submitUsingEnter
            ).status();
        } catch (TimeoutError failure) {
            throw new IllegalStateException("Application sign-in did not respond within " + timeout + " ms", failure);
        }
        if (status >= 400) return status;

        assertThat(page).hasURL(ConfigManager.getLoginSuccessUrl(), new PageAssertions.HasURLOptions().setTimeout(timeout));
        var hidden = new LocatorAssertions.IsHiddenOptions().setTimeout(timeout);
        assertThat(loginPage.getUsernameInput()).isHidden(hidden);
        assertThat(loginPage.getPasswordInput()).isHidden(hidden);
        return status;
    }
}
