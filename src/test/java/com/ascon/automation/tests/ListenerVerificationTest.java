package com.ascon.automation.tests;

import com.ascon.automation.config.ConfigManager;
import com.ascon.automation.core.StepLogger;
import com.ascon.automation.models.TestCaseInfo;

import org.testng.Assert;
import org.testng.annotations.Test;

public class ListenerVerificationTest extends BaseTest {

    @Test
    @TestCaseInfo(
            id = "FRAMEWORK_002",
            module = "Framework",
            scenario = "Verify automatic result collection",
            expectedResult =
                    "Application URL and title should be correct"
    )
    public void verifyAutomaticResultCollection() {

        String expectedUrl = ConfigManager.getBaseUrl();
        String actualUrl = page.url();

        Assert.assertEquals(actualUrl, expectedUrl);

        StepLogger.pass(
                "Verify application URL",
                expectedUrl,
                actualUrl);

        String actualTitle = page.title();

        Assert.assertEquals(actualTitle, "NMSWORKS");

        StepLogger.pass(
                "Verify application title",
                "NMSWORKS",
                actualTitle);
    }
}
