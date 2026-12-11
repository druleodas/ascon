package com.ascon.automation.tests;

import com.ascon.automation.pages.DashboardPage;
import com.ascon.automation.core.*;
import com.ascon.automation.models.*;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.AriaRole;

import org.testng.annotations.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.ArrayList;
import java.util.regex.Pattern;

public class DashboardInspectionTest
        extends AuthenticatedBaseTest {

    private DashboardPage dashboard;

    @Test
    @TestCaseInfo(
        id = "DASHBOARD_INSPECTION",
        module = "Dashboard Inspection",
        type = TestType.FUNCTIONAL,
        scenario = "Inspect all Dashboard navigation destinations",
        preconditions = "User is authenticated",
        expectedResult = "All Dashboard destinations are inspected"
    )
    public void inspectDashboard() throws Exception {

        dashboard = new DashboardPage(page);

        Path output = Path.of("dashboard-inspection");

        Files.createDirectories(output);

        List<String> failures = new ArrayList<>();

        for (String key : List.of(
                "total",
                "active",
                "maintenance",
                "decommissioned",
                "categories")) {

            try {

                dashboard.openDashboard();

                long count = dashboard.readCount(key);

                System.out.println(
                    "[DASHBOARD COUNT] " + key + ": " + count
                );

                inspectAction(
                    "card-" + key,
                    dashboard.cardAction(key),
                    output
                );

            } catch (Exception | AssertionError error) {

                failures.add(key + ": " + error.getMessage());

                System.out.println(
                    "[INSPECTION ERROR] " + key + ": " +
                    error.getMessage()
                );
            }
        }

        for (String key : List.of(
                "assets",
                "spares",
                "warehouses",
                "reports")) {

            try {

                dashboard.openDashboard();

                inspectAction(
                    "quick-" + key,
                    dashboard.quickAction(key),
                    output
                );

            } catch (Exception | AssertionError error) {

                failures.add(key + ": " + error.getMessage());

                System.out.println(
                    "[INSPECTION ERROR] " + key + ": " +
                    error.getMessage()
                );
            }
        }

        dashboard.openDashboard();

        capture("dashboard-final", output);

        Files.writeString(
                output.resolve("inspection-errors.txt"),
                String.join("\n", failures)
        );

        org.testng.Assert.assertTrue(
                failures.isEmpty(),
                "Inspection errors: " + failures
        );
    }

    private void inspectAction(
            String name,
            Locator action,
            Path output) throws Exception {

        System.out.println(
                "\n========== " + name + " =========="
        );

        String before = page.url();

        System.out.println("[BEFORE URL] " + before);
        System.out.println("[ACTION COUNT] " + action.count());

        if (action.count() != 1) {
            throw new AssertionError(
                    "Expected exactly one action: " + name
            );
        }

        System.out.println(
                "[ACTION HTML] " +
                action.evaluate("e => e.outerHTML")
        );

        action.click();

        page.locator("body").waitFor();

        // Diagnostic observation only.
        // Final regression tests will use explicit assertions.
        page.waitForTimeout(1200);

        capture(name, output);
    }

    private void capture(
            String name,
            Path output) throws Exception {

        StringBuilder details = new StringBuilder();

        details.append("NAME: ")
                .append(name)
                .append("\n");

        details.append("URL: ")
                .append(page.url())
                .append("\n");

        details.append("TITLE: ")
                .append(page.title())
                .append("\n");

        details.append("\n===== HEADINGS =====\n");

        for (Locator heading :
                page.getByRole(AriaRole.HEADING).all()) {

            if (heading.isVisible()) {
                details.append(heading.innerText())
                        .append("\n");
            }
        }

        details.append("\n===== TABLE HEADERS =====\n");

        for (Locator header :
                page.locator("th").all()) {

            if (header.isVisible()) {
                details.append(header.innerText())
                        .append("\n");
            }
        }

        details.append("\n===== PAGINATION =====\n");

        for (Locator element :
                page.getByText(
                    Pattern.compile(
                        "Showing|entries|records",
                        Pattern.CASE_INSENSITIVE
                    )
                ).all()) {

            if (element.isVisible()) {

                details.append(
                    element.evaluate("e => e.outerHTML")
                ).append("\n");
            }
        }

        details.append("\n===== VISIBLE PAGE CONTENT =====\n");

        details.append(
                page.locator("body").innerText()
        );

        Files.writeString(
                output.resolve(name + ".txt"),
                details.toString()
        );

        page.screenshot(
                new Page.ScreenshotOptions()
                    .setPath(output.resolve(name + ".png"))
                    .setFullPage(true)
        );

        System.out.println(details);
    }
}
