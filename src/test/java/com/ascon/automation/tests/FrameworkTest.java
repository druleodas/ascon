package com.ascon.automation.tests;

import com.ascon.automation.config.ConfigManager;
import org.testng.Assert;
import org.testng.annotations.Test;

public class FrameworkTest extends BaseTest {

    @Test
    public void verifyFrameworkInitialization() {

        System.out.println(
                "[TEST] Verify framework initialization");

        Assert.assertNotNull(page);

        Assert.assertEquals(
                page.url(),
                ConfigManager.getBaseUrl(),
                "Application URL mismatch");

        Assert.assertEquals(
                page.title(),
                "NMSWORKS",
                "Application title mismatch");

        System.out.println("[ACTUAL] URL: " + page.url());
        System.out.println("[ACTUAL] Title: " + page.title());

        System.out.println(
                "[PASS] Framework initialized successfully");
    }
}
