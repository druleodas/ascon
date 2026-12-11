package com.ascon.automation.utils;

import com.ascon.automation.config.ConfigManager;
import com.ascon.automation.core.ExecutionManager;
import com.ascon.automation.models.TestStatus;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

public final class ScreenshotManager {

    private ScreenshotManager() {
    }

    public static String capture(
            Page page,
            String testCaseId,
            TestStatus status) {

        String mode = ConfigManager.get(
                "screenshot.mode", "all");

        if ("none".equalsIgnoreCase(mode)) {
            return "";
        }

        if ("failure".equalsIgnoreCase(mode)
                && status != TestStatus.FAIL) {
            return "";
        }

        if (page == null || page.isClosed()) {
            return "";
        }

        try {

            String safeId = testCaseId.replaceAll(
                    "[^a-zA-Z0-9_-]", "_");

            String fileName = safeId
                    + "_" + status
                    + "_" + UUID.randomUUID()
                            .toString().substring(0, 8)
                    + ".png";

            Path screenshotPath =
                    ExecutionManager
                            .getScreenshotDirectory()
                            .resolve(fileName);

            Locator passwordFields = page.locator("input[type='password'], "
                    + "input[autocomplete~='current-password' i], "
                    + "input[autocomplete~='new-password' i]")
                    .or(page.getByRole(AriaRole.TEXTBOX,
                            new Page.GetByRoleOptions()
                                    .setName("Password")
                                    .setExact(true))
                            .and(page.locator("input")))
                    .filter(new Locator.FilterOptions().setVisible(true));

            page.screenshot(
                    new Page.ScreenshotOptions()
                            .setPath(screenshotPath)
                            .setFullPage(true)
                            .setMask(List.of(passwordFields))
                            .setMaskColor("#e2e8f0"));

            System.out.println(
                    "[SCREENSHOT] " + screenshotPath);

            return ExecutionManager
                    .getExecutionDirectory()
                    .relativize(screenshotPath)
                    .toString();

        } catch (Exception e) {

            System.err.println(
                    "[SCREENSHOT WARNING] Capture failed");

            return "";
        }
    }
}
