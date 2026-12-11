package com.ascon.automation.pages;

import com.ascon.automation.config.AssetListConfig;
import com.ascon.automation.core.StepLogger;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import static com.microsoft.playwright.assertions
        .PlaywrightAssertions.assertThat;

public class AssetListPage {

    private final Page page;

    public AssetListPage(Page page) {
        this.page = page;
    }

    public Locator heading() {

        return page.getByRole(
                AriaRole.HEADING,
                new Page.GetByRoleOptions()
                        .setName(AssetListConfig.get(
                                "asset.heading"))
                        .setExact(true));
    }

    public Locator searchInput() {

        return page.getByRole(
                AriaRole.TEXTBOX,
                new Page.GetByRoleOptions()
                        .setName(AssetListConfig.get(
                                "asset.toolbar.search"))
                        .setExact(true));
    }

    public Locator toolbarButton(String key) {

        return page.getByRole(
                AriaRole.BUTTON,
                new Page.GetByRoleOptions()
                        .setName(AssetListConfig.get(
                                "asset.toolbar." + key))
                        .setExact(false));
    }

    public Locator tableContainer() {

        return page.locator(
                AssetListConfig.get("asset.table.selector"));
    }

    public void openAssetList() {

        NavigationPage navigation =
                new NavigationPage(page);

        navigation.expandGroup(
                "assets.menu", "assets.asset-list");

        navigation.openPage(
                "assets.asset-list", "asset-list");

        assertThat(heading()).isVisible();

        StepLogger.pass(
                "Open Asset Inventory",
                "Asset Inventory page should display",
                "Asset Inventory page displayed");
    }

    public void verifyVisible(
            Locator locator, String name) {

        assertThat(locator).isVisible();

        StepLogger.pass(
                "Verify " + name,
                name + " should be visible",
                name + " is visible");
    }

    public void verifyEnabled(
            Locator locator, String name) {

        assertThat(locator).isVisible();
        assertThat(locator).isEnabled();

        StepLogger.pass(
                "Verify " + name + " enabled state",
                name + " should be enabled",
                name + " is enabled");
    }

    public void verifyToolbarButton(String key) {

        verifyVisible(
                toolbarButton(key),
                AssetListConfig.get(
                        "asset.toolbar." + key));
    }

    public void verifyToolbarEnabled() {

        String[] controls = {
                "add", "upload", "bulk",
                "template", "refresh",
                "columns", "export"
        };

        verifyEnabled(searchInput(), "Search input");

        for (String key : controls) {

            verifyEnabled(
                    toolbarButton(key),
                    AssetListConfig.get(
                            "asset.toolbar." + key));
        }
    }

    // ==========================================
    // Asset table and column configuration
    // ==========================================

    public String[] configuredHeaders() {

        return AssetListConfig.get("asset.headers")
                .split("\\s*,\\s*");
    }

    public String[] configurableColumns() {

        return AssetListConfig.get("asset.columns")
                .split("\\s*,\\s*");
    }

    public Locator columnHeader(String name) {

        String escaped = name.replace(".", "\\.");

        java.util.regex.Pattern pattern =
                java.util.regex.Pattern.compile(
                    "^\\s*" + escaped +
                    "\\s*[↑↓]?\\s*$",
                    java.util.regex.Pattern.CASE_INSENSITIVE
                );

        Locator headers = page.getByRole(
                AriaRole.COLUMNHEADER,
                new Page.GetByRoleOptions()
                        .setName(pattern));

        Locator cells = page.getByRole(
                AriaRole.CELL,
                new Page.GetByRoleOptions()
                        .setName(pattern));

        return page.locator(".cygnet-table-head-wrap th").filter(new Locator.FilterOptions().setHasText(pattern)).first();
    }

    public Locator columnCheckbox(String name) {

        return page.getByRole(
                AriaRole.CHECKBOX,
                new Page.GetByRoleOptions()
                        .setName(name)
                        .setExact(true));
    }

    public void openColumnsDropdown() {

        Locator reference = columnCheckbox(
                AssetListConfig.get(
                        "asset.columns.reference"));

        if (!reference.isVisible()) {

            toolbarButton("columns").click();
        }

        assertThat(reference).isVisible();

        StepLogger.pass(
                "Open Columns dropdown",
                "Column configuration should display",
                "Column configuration displayed");
    }

    public void closeColumnsDropdown() {

        Locator reference = columnCheckbox(
                AssetListConfig.get(
                        "asset.columns.reference"));

        if (reference.isVisible()) {

            toolbarButton("columns").click();
        }

        assertThat(reference).isHidden();

        StepLogger.pass(
                "Close Columns dropdown",
                "Column configuration should close",
                "Column configuration closed");
    }

    public void verifyColumnHeader(String name) {

        closeColumnsDropdown();

        verifyVisible(
                columnHeader(name),
                name + " column header");
    }

    public void verifyTableHeaders() {

        closeColumnsDropdown();

        for (String name : configuredHeaders()) {

            verifyColumnHeader(name);
        }
    }

    public void verifyColumnCheckboxes() {

        openColumnsDropdown();

        try {

            for (String name : configurableColumns()) {

                verifyVisible(
                        columnCheckbox(name),
                        name + " column checkbox");
            }

        } finally {

            closeColumnsDropdown();
        }
    }

    public void setColumnVisibility(
            String name, boolean visible) {

        openColumnsDropdown();

        Locator checkbox = columnCheckbox(name);

        checkbox.setChecked(visible);

        if (visible) {

            assertThat(checkbox).isChecked();

        } else {

            assertThat(checkbox).not().isChecked();
        }

        closeColumnsDropdown();

        if (visible) {

            assertThat(columnHeader(name)).isVisible();

        } else {

            assertThat(columnHeader(name)).isHidden();
        }

        StepLogger.pass(
                "Set " + name + " column visibility",
                "Column visibility should be " + visible,
                "Column visibility verified: " + visible);
    }

    public boolean getColumnState(String name) {

        openColumnsDropdown();

        return columnCheckbox(name).isChecked();
    }

    public void verifyColumnToggle(String name) {

        boolean original = getColumnState(name);

        try {

            setColumnVisibility(name, !original);

        } finally {

            setColumnVisibility(name, original);

            closeColumnsDropdown();
        }

        StepLogger.pass(
                "Restore " + name + " configuration",
                "Original column state should be restored",
                "Original column state restored: " + original);
    }

    public java.util.Map<String, Boolean>
            captureColumnConfiguration() {

        java.util.Map<String, Boolean> states =
                new java.util.LinkedHashMap<>();

        openColumnsDropdown();

        try {

            for (String name : configurableColumns()) {

                states.put(
                        name,
                        columnCheckbox(name).isChecked());
            }

        } finally {

            closeColumnsDropdown();
        }

        return states;
    }

    public void restoreColumnConfiguration(
            java.util.Map<String, Boolean> states) {

        for (var entry : states.entrySet()) {

            setColumnVisibility(
                    entry.getKey(),
                    entry.getValue());
        }

        closeColumnsDropdown();
    }

    public void verifyConfigurationRestoration() {

        var original = captureColumnConfiguration();

        try {

            for (var entry : original.entrySet()) {

                setColumnVisibility(
                        entry.getKey(),
                        !entry.getValue());

                setColumnVisibility(
                        entry.getKey(),
                        entry.getValue());
            }

        } finally {

            restoreColumnConfiguration(original);
        }

        var restored = captureColumnConfiguration();

        if (!original.equals(restored)) {

            throw new AssertionError(
                    "Column configuration mismatch: "
                    + restored);
        }

        StepLogger.pass(
                "Verify complete configuration restoration",
                original.toString(),
                restored.toString());
    }




    // ==========================================
    // Cross-module inventory data validation
    // ==========================================

    public Locator paginationSummary() {

        return page.locator(".pagination-info")
                .filter(
                    new Locator.FilterOptions()
                            .setVisible(true)
                );
    }

    public long readTotalEntries() {

        Locator summary = paginationSummary();

        assertThat(summary).hasCount(1);
        assertThat(summary).isVisible();

        String text = summary.innerText().trim();

        java.util.regex.Matcher matcher =
                java.util.regex.Pattern.compile(
                    "\\bof\\s+([\\d,]+)",
                    java.util.regex.Pattern.CASE_INSENSITIVE
                ).matcher(text);

        if (!matcher.find()) {
            throw new AssertionError(
                    "Unable to read inventory count: " + text
            );
        }

        long total = Long.parseLong(
                matcher.group(1).replace(",", "")
        );

        StepLogger.pass(
                "Read inventory pagination count",
                "Inventory total should be readable",
                "Total entries: " + total +
                " | Pagination: " + text
        );

        return total;
    }

    public Locator dataRows() {

        return tableContainer()
                .locator("tbody tr")
                .filter(
                    new Locator.FilterOptions()
                            .setVisible(true)
                )
                .filter(
                    new Locator.FilterOptions()
                            .setHas(page.locator("td:nth-child(4)"))
                );
    }

    public int readColumnIndex(String name) {

        Locator headers = page.locator(
                ".cygnet-table-head-wrap th"
        );

        assertThat(columnHeader(name)).isVisible();

        for (int i = 0; i < headers.count(); i++) {

            String actual = headers.nth(i)
                    .innerText()
                    .replace("↑", "")
                    .replace("↓", "")
                    .trim();

            if (actual.equalsIgnoreCase(name)) {
                return i;
            }
        }

        throw new AssertionError(
                "Inventory column not found: " + name
        );
    }

    public java.util.List<String> readVisibleColumn(
            String columnName) {

        int index = readColumnIndex(columnName);

        java.util.List<String> values =
                new java.util.ArrayList<>();

        for (Locator row : dataRows().all()) {

            Locator cell = row.locator("td").nth(index);

            assertThat(cell).isVisible();

            values.add(cell.innerText().trim());
        }

        return values;
    }

    public java.util.List<String> readAllColumn(
            String columnName) {

        long expectedTotal = readTotalEntries();

        java.util.List<String> values =
                new java.util.ArrayList<>();

        if (expectedTotal == 0) {

            assertThat(dataRows()).hasCount(0);
            return values;
        }

        while (true) {

            String previousSummary =
                    paginationSummary().innerText();

            java.util.List<String> currentPage =
                    readVisibleColumn(columnName);

            if (currentPage.isEmpty()) {
                throw new AssertionError(
                    "Inventory contains no readable records"
                );
            }

            values.addAll(currentPage);

            if (values.size() == expectedTotal) {
                break;
            }

            if (values.size() > expectedTotal) {
                throw new AssertionError(
                    "Read more records than pagination total"
                );
            }

            Locator next = page.getByText(
                    "Next",
                    new Page.GetByTextOptions()
                            .setExact(true)
            ).filter(
                    new Locator.FilterOptions()
                            .setVisible(true)
            );

            assertThat(next).hasCount(1);
            assertThat(next).isEnabled();

            next.click();

            assertThat(paginationSummary())
                    .not().hasText(previousSummary);
        }

        StepLogger.pass(
                "Read complete inventory column",
                "All " + expectedTotal +
                " records should be inspected",
                "Column: " + columnName +
                " | Records inspected: " + values.size()
        );

        return values;
    }



    public long countAssetsByStatus(String expectedStatus) {

        java.util.List<String> statuses =
                readAllColumn("Status");

        long matching = statuses.stream()
                .map(String::trim)
                .filter(status ->
                    status.equalsIgnoreCase(expectedStatus)
                )
                .count();

        StepLogger.pass(
                "Inspect inventory status records",
                "Count records with status " + expectedStatus,
                "Matching records: " + matching +
                " | Total inspected: " + statuses.size()
        );

        return matching;
    }

    public long countDistinctCategories() {

        java.util.List<String> categories =
                readAllColumn("Category");

        long count = categories.stream()
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .filter(value -> !value.equals("-"))
                .map(value ->
                    value.toUpperCase(java.util.Locale.ROOT)
                )
                .distinct()
                .count();

        StepLogger.pass(
                "Inspect inventory categories",
                "Count distinct asset categories",
                "Distinct categories: " + count
        );

        return count;
    }

    public java.util.Map<String, Long> readCategoryDistribution() {

        java.util.Map<String, Long> distribution =
                new java.util.TreeMap<>();

        for (String category : readAllColumn("Category")) {

            String normalized = category.trim()
                    .toUpperCase(java.util.Locale.ROOT);

            if (normalized.isBlank() || normalized.equals("-")) {
                throw new AssertionError(
                    "Asset has no valid category"
                );
            }

            distribution.merge(normalized, 1L, Long::sum);
        }

        return distribution;
    }

}
