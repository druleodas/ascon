package com.ascon.automation.core;

import com.ascon.automation.config.ConfigManager;
import com.microsoft.playwright.*;

import java.nio.file.Path;

public class BrowserManager implements AutoCloseable {

    private Playwright playwright;
    private Browser browser;
    private BrowserContext context;
    private Page page;

    public Page initialize() {
        return initialize("");
    }

    public Page initialize(String module) {

        String profile = module == null
                ? ""
                : module.trim().toLowerCase(
                        java.util.Locale.ROOT);

        String prefix = profile.isEmpty()
                ? ""
                : profile + ".";

        playwright = Playwright.create();

        String browserName =
                ConfigManager.get(
                        prefix + "browser",
                        ConfigManager.get("browser", "chromium"));

        String headlessOverride = System.getProperty("qa.studio.headless");
        boolean headless = headlessOverride == null
                ? ConfigManager.getBoolean(
                        prefix + "headless",
                        ConfigManager.getBoolean("headless", false))
                : Boolean.parseBoolean(headlessOverride);

        int slowMo =
                ConfigManager.getInt(
                        prefix + "slow.mo",
                        ConfigManager.getInt("slow.mo", 0));

        BrowserType browserType = switch (
                browserName.toLowerCase()) {

            case "chromium" -> playwright.chromium();
            case "firefox" -> playwright.firefox();
            case "webkit" -> playwright.webkit();

            default -> throw new IllegalArgumentException(
                    "Unsupported browser: " + browserName);
        };

        browser = browserType.launch(
                new BrowserType.LaunchOptions()
                        .setHeadless(headless)
                        .setSlowMo(slowMo));

        String browserVersion = browser.version();
        BrowserInfo.record(browserType.name(), browserVersion);

        context = browser.newContext(
                new Browser.NewContextOptions()
                        .setIgnoreHTTPSErrors(
                                ConfigManager.getBoolean(
                                        "ignore.https.errors", false))
                        .setViewportSize(1440, 900));

        page = context.newPage();
        String previewFile = System.getProperty("qa.studio.previewFile", "");
        if (!previewFile.isBlank()) {
            LivePreview.attach(page, Path.of(previewFile));
        }

        page.setDefaultTimeout(
                ConfigManager.getInt(
                        prefix + "timeout",
                        ConfigManager.getInt("timeout", 30000)));

        System.out.println(
                "[PROFILE] Module: " +
                        (profile.isEmpty() ? "global" : profile));

        System.out.println("[PROFILE] Slow motion: " + slowMo + " ms");

        System.out.println("[BROWSER] Name: " + browserName);
        System.out.println("[BROWSER] Version: " + browserVersion);
        System.out.println("[BROWSER] Headless: " + headless);
        System.out.println("[BROWSER] Initialization successful");

        return page;
    }

    public Page getPage() {
        return page;
    }

    public BrowserContext getContext() {
        return context;
    }

    public Browser getBrowser() {
        return browser;
    }

    @Override
    public void close() {

        try {
            if (context != null) {
                context.close();
            }
        } finally {
            try {
                if (browser != null) {
                    browser.close();
                }
            } finally {
                if (playwright != null) {
                    playwright.close();
                }
            }
        }

        System.out.println("[BROWSER] Browser resources closed");
    }
}
