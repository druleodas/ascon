package com.ascon.automation.tests;

import com.ascon.automation.core.BrowserInfo;
import com.microsoft.playwright.*;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class BrowserSmokeTest {

    @Test
    public void verifyBrowserLaunch() throws Exception {

        Properties config = new Properties();

        try (InputStream input = Files.newInputStream(
                Path.of("environments/local.properties"))) {
            config.load(input);
        }

        String baseUrl = config.getProperty("base.url");

        boolean headless = Boolean.parseBoolean(
                config.getProperty("headless", "false"));

        boolean ignoreHttpsErrors = Boolean.parseBoolean(
                config.getProperty("ignore.https.errors", "false"));

        double timeout = Double.parseDouble(
                config.getProperty("timeout", "30000"));

        double slowMo = Double.parseDouble(
                config.getProperty("slow.mo", "0"));

        System.out.println("========================================");
        System.out.println(" ASCON ZNMS - BROWSER SMOKE TEST");
        System.out.println("========================================");

        try (Playwright playwright = Playwright.create()) {

            Browser browser = playwright.chromium().launch(
                    new BrowserType.LaunchOptions()
                            .setHeadless(headless)
                            .setSlowMo(slowMo));

            try {

                String browserVersion = browser.version();
                BrowserInfo.record(browser.browserType().name(), browserVersion);

                BrowserContext context = browser.newContext(
                        new Browser.NewContextOptions()
                                .setIgnoreHTTPSErrors(ignoreHttpsErrors)
                                .setViewportSize(1440, 900));

                Page page = context.newPage();

                page.setDefaultTimeout(timeout);

                System.out.println("[INFO] Browser launched successfully");
                System.out.println("[INFO] Browser version: "
                        + browserVersion);

                Response response = page.navigate(baseUrl);

                System.out.println("[ACTUAL] Application URL: "
                        + page.url());

                System.out.println("[ACTUAL] Page title: "
                        + page.title());

                Files.createDirectories(Path.of("screenshots"));

                page.screenshot(
                        new Page.ScreenshotOptions()
                                .setPath(Path.of(
                                        "screenshots/browser-smoke-test.png"))
                                .setFullPage(true));

                Assert.assertNotNull(
                        response,
                        "Application response is null");

                System.out.println("[ACTUAL] HTTP Status: "
                        + response.status());

                Assert.assertTrue(
                        response.ok(),
                        "Application returned HTTP "
                                + response.status());

                System.out.println("[PASS] Application is accessible");
                System.out.println("[PASS] Screenshot captured");

            } finally {
                browser.close();
            }
        }

        System.out.println("========================================");
        System.out.println(" BROWSER SMOKE TEST COMPLETED");
        System.out.println("========================================");
    }
}
