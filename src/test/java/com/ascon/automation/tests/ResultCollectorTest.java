package com.ascon.automation.tests;

import com.ascon.automation.core.ResultCollector;
import com.ascon.automation.core.StepLogger;
import com.ascon.automation.models.TestCaseResult;
import com.ascon.automation.models.TestStatus;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.LocalDateTime;

public class ResultCollectorTest {

    @Test
    public void verifyResultCollection() {

        ResultCollector.clear();
        StepLogger.clear();

        try {

            LocalDateTime start = LocalDateTime.now();

            StepLogger.pass(
                    "Verify sample application accessibility",
                    "HTTP 200",
                    "HTTP 200");

            StepLogger.pass(
                    "Verify sample page title",
                    "NMSWORKS",
                    "NMSWORKS");

            TestCaseResult result = new TestCaseResult(

                    "FRAMEWORK_001",
                    "Framework",
                    "Verify centralized result collection",
                    "Test result should be collected",
                    "Test result collected successfully",

                    TestStatus.PASS,

                    start,
                    start.plusSeconds(2),
                    2000,

                    "",
                    "",

                    StepLogger.getSteps()
            );

            ResultCollector.addResult(result);

            Assert.assertEquals(
                    ResultCollector.getTotalCount(), 1L);

            Assert.assertEquals(
                    ResultCollector.getPassedCount(), 1L);

            Assert.assertEquals(
                    ResultCollector.getFailedCount(), 0L);

            Assert.assertEquals(
                    result.steps().size(), 2);

            Assert.assertEquals(
                    ResultCollector.getPassPercentage(), 100.0);

            ResultCollector.printSummary();

        } finally {

            StepLogger.clear();
            ResultCollector.clear();
        }
    }
}
