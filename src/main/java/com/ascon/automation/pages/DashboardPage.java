package com.ascon.automation.pages;

import com.ascon.automation.config.ConfigManager;
import com.ascon.automation.config.DashboardConfig;
import com.ascon.automation.core.StepLogger;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.AriaRole;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public class DashboardPage {

    private final Page page;
    private final int timeout;

    public DashboardPage(Page page) {

        this.page = page;

        this.timeout = ConfigManager.getInt(
                "dashboard.navigation.timeout", 10000
        );
    }

    public String config(String key) {
        return DashboardConfig.get("dashboard." + key);
    }

    public Locator dashboardMenu() {

        return page.locator(config("sidebar.selector"))
                .getByRole(
                    AriaRole.LINK,
                    new Locator.GetByRoleOptions()
                            .setName(config("menu"))
                            .setExact(false)
                );
    }

    public Locator exactText(String text) {

        return page.getByText(
                text,
                new Page.GetByTextOptions()
                        .setExact(true)
        ).filter(
                new Locator.FilterOptions()
                        .setVisible(true)
        );
    }

    public String expectedUrl() {

        return URI.create(ConfigManager.getBaseUrl())
                .resolve(config("route"))
                .toString();
    }

    public void openDashboard() {

        NavigationPage navigation =
                new NavigationPage(page);

        navigation.expandSidebar();

        assertThat(dashboardMenu()).isVisible();

        dashboardMenu().click();

        page.waitForURL(
                expectedUrl(),
                new Page.WaitForURLOptions()
                        .setTimeout(timeout)
        );

        assertThat(section("status")).isVisible();
        assertThat(section("quick.actions")).isVisible();

        StepLogger.pass(
                "Open Dashboard",
                "Dashboard should load successfully",
                "Dashboard displayed: " + page.url()
        );
    }

    public Locator section(String key) {
        return exactText(config("section." + key));
    }

    public Locator sectionContainer(String key) {

        return section(key).locator(
                "xpath=ancestor::div[.//div][2]"
        );
    }

    public Locator cardTitle(String key) {
        return exactText(config("card." + key));
    }

    public Locator summaryCard(String key) {

        String action = key.equals("total")
                ? config("action.view.all")
                : config("action.view");

        Locator actionLocator = page.getByRole(
                AriaRole.LINK,
                new Page.GetByRoleOptions()
                        .setName(action)
                        .setExact(true)
        );

        return cardTitle(key).locator(
                "xpath=ancestor::div[.//a][1]"
        ).filter(
                new Locator.FilterOptions()
                        .setHas(actionLocator)
        );
    }

    public Locator cardAction(String key) {

        String action = key.equals("total")
                ? config("action.view.all")
                : config("action.view");

        return summaryCard(key).getByRole(
                AriaRole.LINK,
                new Locator.GetByRoleOptions()
                        .setName(action)
                        .setExact(true)
        );
    }

    public Locator cardIcon(String key) {

        return summaryCard(key)
                .locator("svg, img, i")
                .first();
    }

    public Locator cardCount(String key) {

        return summaryCard(key).getByText(
                Pattern.compile("^\\d[\\d,]*$")
        );
    }

    public long readCount(String key) {

        Locator count = cardCount(key);

        assertThat(count).isVisible();

        String actual = count.innerText()
                .trim()
                .replace(",", "");

        long value = Long.parseLong(actual);

        if (value < 0) {
            throw new AssertionError(
                    "Negative count for " + key
            );
        }

        StepLogger.pass(
                "Read " + config("card." + key),
                "Valid non-negative integer",
                String.valueOf(value)
        );

        return value;
    }

    public void verifyVisible(
            Locator locator, String name) {

        assertThat(locator).isVisible();

        StepLogger.pass(
                "Verify " + name,
                name + " should be visible",
                name + " is visible"
        );
    }

    public void verifyCard(String key) {

        String title = config("card." + key);

        verifyVisible(summaryCard(key), title + " card");
        verifyVisible(cardTitle(key), title + " label");
        verifyVisible(cardCount(key), title + " count");
        verifyVisible(cardAction(key), title + " action");
    }

    public void verifyCardIcon(String key) {

        verifyVisible(
                cardIcon(key),
                config("card." + key) + " icon"
        );
    }

    public void verifyAllSections() {

        for (String key : List.of(
                "status",
                "quick.actions",
                "categories",
                "stock",
                "warranty"
        )) {
            verifyVisible(
                    section(key),
                    config("section." + key)
            );
        }
    }

    public void verifyRoute() {

        page.waitForURL(
                expectedUrl(),
                new Page.WaitForURLOptions()
                        .setTimeout(timeout)
        );

        StepLogger.pass(
                "Verify Dashboard URL",
                expectedUrl(),
                page.url()
        );
    }

    public void verifySelectedMenu() {

        Locator selectedItems = page.locator(
                ".cygnet-nav-bar > ul > li.menu-current"
        );

        assertThat(selectedItems).hasCount(1);

        Locator selectedDashboard = selectedItems.getByRole(
                AriaRole.LINK,
                new Locator.GetByRoleOptions()
                        .setName(config("menu"))
        );

        assertThat(selectedDashboard).hasCount(1);
        assertThat(selectedDashboard).isVisible();

        StepLogger.pass(
                "Verify Dashboard selected state",
                "Dashboard should be the selected sidebar menu",
                "Selected menu: " +
                selectedDashboard.innerText()
        );
    }

    public Locator quickAction(String key) {

        return sectionContainer("quick.actions")
                .getByText(
                    config("quick." + key),
                    new Locator.GetByTextOptions()
                            .setExact(true)
                );
    }

    public void refresh() {

        page.reload();

        assertThat(section("status")).isVisible();
        assertThat(section("quick.actions")).isVisible();

        verifyRoute();

        StepLogger.pass(
                "Refresh Dashboard",
                "Dashboard should reload successfully",
                "Dashboard reloaded successfully"
        );
    }


    public void openReferenceModule() {

        new NavigationPage(page).expandSidebar();

        Locator reference = page.locator(
                config("sidebar.selector")
        ).getByRole(
                AriaRole.LINK,
                new Locator.GetByRoleOptions()
                        .setName(config("navigation.reference"))
        );

        assertThat(reference).hasCount(1);
        assertThat(reference).isVisible();

        String href = reference.getAttribute("href");

        if (href == null || href.isBlank()) {
            throw new AssertionError(
                    "Reference module has no destination"
            );
        }

        String destination = URI.create(page.url())
                .resolve(href)
                .toString();

        if (destination.equals(expectedUrl())) {
            throw new AssertionError(
                    "Reference module resolves to Dashboard"
            );
        }

        reference.click();

        page.waitForURL(
                destination,
                new Page.WaitForURLOptions()
                        .setTimeout(timeout)
        );

        StepLogger.pass(
                "Navigate away from Dashboard",
                "Reference module should open",
                "Actual destination: " + page.url()
        );
    }

    public void verifyNavigationFromReference() {

        openReferenceModule();

        Locator selectedDashboard = page.locator(
                ".cygnet-nav-bar > ul > li.menu-current"
        ).getByRole(
                AriaRole.LINK,
                new Locator.GetByRoleOptions()
                        .setName(config("menu"))
        );

        assertThat(selectedDashboard).hasCount(0);

        openDashboard();
        verifyRoute();
        verifySelectedMenu();
        verifyAllSections();

        StepLogger.pass(
                "Verify Dashboard navigation",
                "Dashboard should open and become selected",
                "Dashboard navigation verified: " + page.url()
        );
    }

    public void verifyCountConsistency(String key) {

        long total = readCount("total");
        long actual = readCount(key);

        org.testng.Assert.assertTrue(
                actual <= total,
                config("card." + key) +
                " exceeds Total Assets: " +
                actual + " > " + total
        );

        StepLogger.pass(
                "Validate " + config("card." + key),
                "Status count must not exceed Total Assets",
                "Status count: " + actual +
                " | Total Assets: " + total
        );
    }

    public void verifyCombinedStatusCounts() {

        long total = readCount("total");
        long active = readCount("active");
        long maintenance = readCount("maintenance");
        long decommissioned = readCount("decommissioned");

        long combined = active + maintenance + decommissioned;

        org.testng.Assert.assertTrue(
                combined <= total,
                "Combined status counts exceed Total Assets"
        );

        StepLogger.pass(
                "Reconcile displayed asset status counts",
                "Combined displayed statuses must not exceed total",
                "Total: " + total +
                " | Active: " + active +
                " | Maintenance: " + maintenance +
                " | Decommissioned: " + decommissioned +
                " | Combined: " + combined +
                " | Unaccounted: " + (total - combined)
        );
    }



    // ==========================================
    // Dashboard to Inventory reconciliation
    // ==========================================

    



    // ==========================================
    // Dashboard business workflow validation
    // ==========================================

    private void compareDashboardCount(
            String name,
            long expected,
            long actual) {

        System.out.println(
                "[RECONCILIATION] " + name +
                " | Expected: " + expected +
                " | Actual: " + actual
        );

        org.testng.Assert.assertEquals(
                actual,
                expected,
                name + " count mismatch"
        );

        StepLogger.pass(
                "Reconcile " + name,
                "Expected count: " + expected,
                "Actual count: " + actual
        );
    }

    private void captureDestinationEvidence(String name) {

        try {

            java.nio.file.Path directory =
                    java.nio.file.Path.of("dashboard-evidence");

            java.nio.file.Files.createDirectories(directory);

            java.nio.file.Path evidence = directory.resolve(
                    name + "-" +
                    System.currentTimeMillis() + ".png"
            );

            page.screenshot(
                    new Page.ScreenshotOptions()
                            .setPath(evidence)
                            .setFullPage(true)
            );

            System.out.println("[EVIDENCE] " + evidence);

        } catch (Exception error) {

            System.out.println(
                    "[EVIDENCE ERROR] " + error.getMessage()
            );
        }
    }

    private void executeDestinationWorkflow(
            String name,
            Runnable workflow) {

        Throwable failure = null;

        try {

            workflow.run();

        } catch (RuntimeException | AssertionError error) {

            failure = error;

            System.out.println(
                    "[WORKFLOW FAILURE] " +
                    name + ": " + error.getMessage()
            );

            throw error;

        } finally {

            captureDestinationEvidence(name);

            try {

                openDashboard();
                verifyRoute();

                StepLogger.pass(
                        "Return to Dashboard",
                        "Dashboard should be restored",
                        page.url()
                );

            } catch (RuntimeException | AssertionError cleanup) {

                if (failure != null) {
                    failure.addSuppressed(cleanup);
                } else {
                    throw cleanup;
                }
            }
        }
    }

    public void verifyInventoryCard(
            String key,
            String expectedStatus) {

        openDashboard();
        verifyCard(key);

        long expectedCount = readCount(key);

        executeDestinationWorkflow(
                "card-" + key,
                () -> {

            Locator action = cardAction(key);

            assertThat(action).hasCount(1);
            assertThat(action).isVisible();
            assertThat(action).isEnabled();

            action.click();

            AssetListPage inventory =
                    new AssetListPage(page);

            assertThat(inventory.heading()).isVisible();

            StepLogger.pass(
                    "Open " + config("card." + key),
                    "Asset Inventory should open",
                    page.url()
            );

            long actualCount;

            if ("categories".equals(key)) {

                actualCount =
                        inventory.countDistinctCategories();

            } else if (expectedStatus != null) {

                actualCount =
                        inventory.countAssetsByStatus(
                                expectedStatus
                        );

            } else {

                actualCount = inventory.readTotalEntries();

                long inspected =
                        inventory.readAllColumn("Status").size();

                compareDashboardCount(
                        "Inventory pagination versus records",
                        actualCount,
                        inspected
                );
            }

            compareDashboardCount(
                    config("card." + key),
                    expectedCount,
                    actualCount
            );
        });
    }

    // ==========================================
    // Quick Actions
    // ==========================================

    private Locator quickActionsPanel() {

        return page.getByText(
                "Quick Actions",
                new Page.GetByTextOptions().setExact(true)
        ).locator(
                "xpath=ancestor::*[" +
                ".//*[normalize-space(.)='Assets'] and " +
                ".//*[normalize-space(.)='Spares'] and " +
                ".//*[normalize-space(.)='Warehouses'] and " +
                ".//*[normalize-space(.)='Reports']" +
                "][1]"
        );
    }

    public Locator dashboardQuickAction(String name) {

        return quickActionsPanel().getByText(
                name,
                new Locator.GetByTextOptions()
                        .setExact(true)
        ).filter(
                new Locator.FilterOptions()
                        .setVisible(true)
        );
    }

    public void verifyAssetsQuickAction() {

        openDashboard();

        long expected = readCount("total");

        executeDestinationWorkflow(
                "quick-assets",
                () -> {

            Locator action = dashboardQuickAction("Assets");

            assertThat(action).hasCount(1);
            assertThat(action).isVisible();

            action.click();

            AssetListPage inventory =
                    new AssetListPage(page);

            assertThat(inventory.heading()).isVisible();

            long actual = inventory.readTotalEntries();

            compareDashboardCount(
                    "Assets Quick Action",
                    expected,
                    actual
            );

            compareDashboardCount(
                    "Inventory record completeness",
                    actual,
                    inventory.readAllColumn("Status").size()
            );
        });
    }

    public void verifyQuickDestination(
            String name,
            String expectedHeading) {

        openDashboard();

        String previousUrl = page.url();

        executeDestinationWorkflow(
                "quick-" + name.toLowerCase(
                        java.util.Locale.ROOT),
                () -> {

            Locator action = dashboardQuickAction(name);

            assertThat(action).hasCount(1);
            assertThat(action).isVisible();

            action.click();

            page.waitForCondition(
                    () -> !page.url().equals(previousUrl),
                    new Page.WaitForConditionOptions()
                            .setTimeout(10000)
            );

            Locator heading = page.getByRole(
                    AriaRole.HEADING,
                    new Page.GetByRoleOptions()
                            .setName(expectedHeading)
                            .setExact(false)
            );

            assertThat(heading).hasCount(1);
            assertThat(heading).isVisible();

            System.out.println(
                    "[DESTINATION URL] " + page.url()
            );

            System.out.println(
                    "[DESTINATION CONTENT]\n" +
                    page.locator("body").innerText()
            );

            StepLogger.pass(
                    "Verify " + name + " destination",
                    "Expected heading: " + expectedHeading,
                    "Actual heading: " + heading.innerText() +
                    " | URL: " + page.url()
            );
        });
    }

    // ==========================================
    // Dashboard status chart
    // ==========================================

    private record StatusCounts(long active, long maintenance, long decommissioned) {
        long total() {
            return active + maintenance + decommissioned;
        }
    }

    private static long readChartStatus(String chartText, String label) {
        Matcher matcher = Pattern.compile("(?m)^" + Pattern.quote(label) + ":\\h*([\\d,]+)\\h*$")
                .matcher(chartText);
        if (!matcher.find()) {
            throw new AssertionError("Chart status not found: " + label);
        }
        return Long.parseLong(matcher.group(1).replace(",", ""));
    }

    private long readChartCard(String key) {
        String count = cardCount(key).innerText(new Locator.InnerTextOptions().setTimeout(600));
        return Long.parseLong(count.strip().replace(",", ""));
    }

    private void waitForChart(String chart, Runnable validate) {
        int chartTimeout = ConfigManager.getInt("dashboard.chart.timeout", timeout);
        AtomicReference<Throwable> lastMismatch = new AtomicReference<>();
        try {
            page.waitForCondition(() -> {
                try {
                    validate.run();
                    return true;
                } catch (AssertionError | PlaywrightException | NumberFormatException mismatch) {
                    lastMismatch.set(mismatch);
                    return false;
                }
            }, new Page.WaitForConditionOptions().setTimeout(chartTimeout));
        } catch (TimeoutError timeoutError) {
            Throwable mismatch = lastMismatch.get();
            throw new AssertionError(chart + " did not match the inventory within " + chartTimeout + " ms"
                    + (mismatch == null ? "" : ". " + mismatch.getMessage()), mismatch == null ? timeoutError : mismatch);
        }
    }

    public void verifyStatusChart() {
        openDashboard();
        List<String> statuses = new ArrayList<>();
        executeDestinationWorkflow("status-chart-inventory", () -> {
            cardAction("total").click();
            AssetListPage inventory = new AssetListPage(page);
            assertThat(inventory.heading()).isVisible();
            statuses.addAll(inventory.readAllColumn("Status"));
        });

        StatusCounts expected = new StatusCounts(
                statuses.stream().filter("Active"::equalsIgnoreCase).count(),
                statuses.stream().filter("Maintenance"::equalsIgnoreCase).count(),
                statuses.stream().filter("Decommissioned"::equalsIgnoreCase).count());
        waitForChart("Asset Status chart", () -> {
            String body = page.locator("body").innerText();
            StatusCounts chart = new StatusCounts(readChartStatus(body, "Active"),
                    readChartStatus(body, "In Maint"), readChartStatus(body, "Decommissioned"));
            StatusCounts cards = new StatusCounts(readChartCard("active"),
                    readChartCard("maintenance"), readChartCard("decommissioned"));
            org.testng.Assert.assertEquals(readChartCard("total"), (long) statuses.size(), "Total Assets");
            org.testng.Assert.assertEquals(cards, expected, "Dashboard status cards");
            org.testng.Assert.assertEquals(chart, expected, "Status chart counts");
        });
        StepLogger.pass("Reconcile Asset Status chart", expected.toString(),
                expected + " | Inventory: " + statuses.size() + " | Other statuses: " + (statuses.size() - expected.total()));
    }

    // ==========================================
    // Category distribution
    // ==========================================

    private Map<String, Long> readChartCategories() {
        String text = page.locator("body").innerText();
        String heading = config("section.categories");
        int start = text.indexOf(heading);
        int end = text.indexOf(config("section.stock"), start);
        org.testng.Assert.assertTrue(start >= 0 && end > start, "Category distribution section not found");
        String content = text.substring(start + heading.length(), end).trim();
        Map<String, Long> categories = new TreeMap<>();
        Matcher matcher = Pattern.compile("(?m)^([^\\r\\n]+)\\s*\\R\\s*([\\d,]+)\\s*$").matcher(content);
        while (matcher.find()) {
            String category = matcher.group(1).strip().toUpperCase(Locale.ROOT);
            long count = Long.parseLong(matcher.group(2).replace(",", ""));
            if (categories.put(category, count) != null) {
                throw new AssertionError("Duplicate chart category: " + category);
            }
        }
        return categories;
    }

    public void verifyCategoryDistribution() {
        openDashboard();
        Map<String, Long> expected = new TreeMap<>();
        executeDestinationWorkflow("category-distribution", () -> {
            cardAction("total").click();
            AssetListPage inventory = new AssetListPage(page);
            assertThat(inventory.heading()).isVisible();
            expected.putAll(inventory.readCategoryDistribution());
        });
        long inventoryTotal = expected.values().stream().mapToLong(Long::longValue).sum();
        waitForChart("Category distribution", () -> {
            org.testng.Assert.assertEquals(readChartCard("categories"), (long) expected.size(), "Categories card");
            org.testng.Assert.assertEquals(readChartCard("total"), inventoryTotal, "Total Assets");
            org.testng.Assert.assertEquals(readChartCategories(), expected, "Asset by Category chart");
        });
        StepLogger.pass("Reconcile category distribution", expected.toString(), expected.toString());
    }

    // ==========================================
    // Alert widgets
    // ==========================================

    public void verifyAlertWidget(
            String title,
            String emptyMessage) {

        openDashboard();

        Locator widgetTitle = page.getByText(
                title,
                new Page.GetByTextOptions().setExact(true)
        );

        assertThat(widgetTitle).hasCount(1);
        assertThat(widgetTitle).isVisible();

        Locator emptyState = page.getByText(
                emptyMessage,
                new Page.GetByTextOptions().setExact(true)
        );

        assertThat(emptyState).hasCount(1);
        assertThat(emptyState).isVisible();

        StepLogger.pass(
                "Verify " + title + " empty state",
                emptyMessage,
                emptyState.innerText()
        );
    }

    // ==========================================
    // Refresh validation
    // ==========================================

    public void verifyDashboardRefresh() {

        openDashboard();

        java.util.Map<String, Long> before =
                new java.util.LinkedHashMap<>();

        for (String key : java.util.List.of(
                "total",
                "active",
                "maintenance",
                "decommissioned",
                "categories")) {

            before.put(key, readCount(key));
        }

        page.reload();

        verifyRoute();
        verifyAllSections();

        for (String key : before.keySet()) {

            verifyCard(key);

            long actual = readCount(key);

            compareDashboardCount(
                    "Refresh - " + key,
                    before.get(key),
                    actual
            );
        }

        StepLogger.pass(
                "Refresh Dashboard",
                "Dashboard should reload with consistent data",
                page.url()
        );
    }



    public void verifySparesQuickAction() {

        verifyQuickDestination("Spares", "Spare Parts");
    }

}
