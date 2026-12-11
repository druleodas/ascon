package com.ascon.automation.tests;

import com.ascon.automation.config.ConfigManager;
import com.ascon.automation.core.AuthenticationManager;
import com.ascon.automation.core.BrowserManager;
import com.ascon.automation.core.StepLogger;
import com.ascon.automation.utils.BrowserDiagnostics;
import com.ascon.automation.utils.RunDiagnostics;

import com.microsoft.playwright.Page;

import org.testng.annotations.*;
import java.lang.reflect.Method;

public abstract class AuthenticatedBaseTest extends BaseTest {

    private BrowserManager sharedBrowser;
    private Page sharedPage;

    @BeforeClass(alwaysRun = true)
    public void initializeAuthenticatedSession() {

        StepLogger.clear();

        sharedBrowser = new BrowserManager();

        try {

            sharedPage = sharedBrowser.initialize(
                    getModuleProfile()
            );

            String setupId = getClass().getSimpleName() + "-setup";
            RunDiagnostics.event("setup.start", setupId, "");
            try (BrowserDiagnostics diagnostics = BrowserDiagnostics.start(sharedPage, setupId)) {
                try {
                    sharedPage.navigate(ConfigManager.getBaseUrl());
                    AuthenticationManager.login(sharedPage);
                    RunDiagnostics.event("setup.finish", setupId, "PASS");
                } catch (RuntimeException | AssertionError error) {
                    if (diagnostics != null) diagnostics.finish(error, true);
                    RunDiagnostics.event("setup.finish", setupId, "FAIL");
                    throw error;
                }
            }

            sharedPage.setDefaultTimeout(
                    ConfigManager.getInt(
                            getModuleProfile() + ".action.timeout",
                            ConfigManager.getInt("timeout", 30000)
                    )
            );

            System.out.println(
                    "[SESSION] Shared authentication established"
            );

        } catch (RuntimeException | AssertionError e) {
            sharedPage = null;
            try {
                sharedBrowser.close();
            } catch (RuntimeException cleanup) {
                e.addSuppressed(cleanup);
            } finally {
                sharedBrowser = null;
            }
            throw e;
        }
    }

    @Override
    @BeforeMethod(alwaysRun = true)
    public void setUp(Method method) {

        StepLogger.clear();

        page = sharedPage;

        // Browser ownership remains with this class.
        // BaseTest will collect results without closing it.
        browserManager = null;
        startDiagnostics(method);
    }

    @AfterClass(alwaysRun = true)
    public void closeAuthenticatedSession() {

        if (sharedBrowser != null) {

            sharedBrowser.close();

            sharedBrowser = null;
            sharedPage = null;
        }

        System.out.println(
                "[SESSION] Shared authentication closed"
        );
    }
}
