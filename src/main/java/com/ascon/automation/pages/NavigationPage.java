package com.ascon.automation.pages;

import com.ascon.automation.config.ConfigManager;
import com.ascon.automation.config.NavigationConfig;
import com.ascon.automation.core.StepLogger;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;



import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public class NavigationPage {

    private final Page page;
    private final int timeout;

    public NavigationPage(Page page) {

        this.page = page;

        this.timeout = ConfigManager.getInt(
                "panneltest.action.timeout", 2500
        );
    }

    public Locator toggleButton() {

        return page.getByRole(
                AriaRole.BUTTON,
                new Page.GetByRoleOptions()
                        .setName(NavigationConfig.get(
                                "navigation.toggle"))
                        .setExact(true)
        );
    }


    public Locator menu(String key) {

        String name = NavigationConfig.get(
                "navigation." + key
        );

        Locator label = page.locator("li").getByText(
                name,
                new Locator.GetByTextOptions()
                        .setExact(true)
        );

        return label.filter(
                new Locator.FilterOptions()
                        .setVisible(true)
        );
    }

    public Locator link(String key) {

        String name = NavigationConfig.get(
                "navigation." + key
        );

        return page.getByRole(
                AriaRole.LINK,
                new Page.GetByRoleOptions()
                        .setName(name)
                        .setExact(false)
        );
    }

    public void toggleSidebar() {

        toggleButton().click(
                new Locator.ClickOptions()
                        .setTimeout(timeout)
        );
    }

    public void expandSidebar() {

        if (!menu("assets.menu").isVisible()) {
            toggleSidebar();
        }

        assertThat(menu("assets.menu")).isVisible(new com.microsoft.playwright.assertions.LocatorAssertions.IsVisibleOptions().setTimeout(timeout));

        StepLogger.pass(
                "Expand application sidebar",
                "Main menu labels should be visible",
                "Sidebar expanded successfully"
        );
    }

    public void collapseSidebar() {

        if (menu("assets.menu").isVisible()) {
            toggleSidebar();
        }

        assertThat(menu("assets.menu")).isHidden(new com.microsoft.playwright.assertions.LocatorAssertions.IsHiddenOptions().setTimeout(timeout));

        StepLogger.pass(
                "Collapse application sidebar",
                "Main menu labels should be hidden",
                "Sidebar collapsed successfully"
        );
    }

    public void expandGroup(
            String groupKey,
            String childKey) {

        expandSidebar();

        if (!link(childKey).isVisible()) {

            menu(groupKey).click(
                    new Locator.ClickOptions()
                            .setTimeout(timeout)
            );
        }

        assertThat(link(childKey)).isVisible(new com.microsoft.playwright.assertions.LocatorAssertions.IsVisibleOptions().setTimeout(timeout));

        StepLogger.pass(
                "Expand " + groupKey,
                "Submenu should become visible",
                "Submenu displayed successfully"
        );
    }

    public void collapseGroup(
            String groupKey,
            String childKey) {

        expandSidebar();

        if (link(childKey).isVisible()) {

            menu(groupKey).click(
                    new Locator.ClickOptions()
                            .setTimeout(timeout)
            );
        }

        assertThat(link(childKey)).isHidden(new com.microsoft.playwright.assertions.LocatorAssertions.IsHiddenOptions().setTimeout(timeout));

        StepLogger.pass(
                "Collapse " + groupKey,
                "Submenu should become hidden",
                "Submenu hidden successfully"
        );
    }

    public void openPage(
            String linkKey,
            String expectedKey) {

        String name = NavigationConfig.get(
                "navigation." + linkKey
        );

        String expected = NavigationConfig.get(
                "expected." + expectedKey
        );

        Locator destination = link(linkKey);

        String previousUrl = page.url();
        String href = destination.getAttribute("href");

        destination.click(
                new Locator.ClickOptions()
                        .setTimeout(timeout)
        );

        int navigationTimeout = ConfigManager.getInt(
                "panneltest.navigation.timeout", 4000
        );

        if (href != null
                && !href.isBlank()
                && !href.equals("#")
                && !href.startsWith("javascript:")) {

            String expectedUrl = java.net.URI
                    .create(previousUrl)
                    .resolve(href)
                    .toString();

            page.waitForURL(
                    expectedUrl,
                    new Page.WaitForURLOptions()
                            .setTimeout(navigationTimeout)
            );
        }

        if ("ROUTE_ONLY".equals(expected)) {

            String configuredRoute = NavigationConfig.get(
                    "expected.route." + expectedKey
            );

            String configuredUrl = java.net.URI
                    .create(ConfigManager.getBaseUrl())
                    .resolve(configuredRoute)
                    .toString();

            page.waitForURL(
                    configuredUrl,
                    new Page.WaitForURLOptions()
                            .setTimeout(navigationTimeout)
            );

            StepLogger.pass(
                    "Navigate to " + name,
                    "Configured destination route should open",
                    "Destination verified: " + page.url()
            );

            return;
        }

        System.out.println("[NAVIGATION] Menu: " + name);
        System.out.println("[NAVIGATION] Current URL: " + page.url());
        System.out.println("[NAVIGATION] Expected heading: " + expected);

        for (Locator heading : page.getByRole(AriaRole.HEADING).all()) {

            if (heading.isVisible()) {
                System.out.println(
                        "[DISCOVERED HEADING] " + heading.innerText()
                );
            }
        }

        boolean exactHeadingMatch = true;

        try {
            exactHeadingMatch = !"CONTAINS".equalsIgnoreCase(
                    NavigationConfig.get(
                            "expected.match." + expectedKey
                    )
            );
        } catch (IllegalArgumentException |
                 IllegalStateException ignored) {
            // Exact matching remains the default.
        }

        assertThat(
                page.getByRole(
                        AriaRole.HEADING,
                        new Page.GetByRoleOptions()
                                .setName(expected)
                                .setExact(exactHeadingMatch)
                ).first()
        ).isVisible(
                new com.microsoft.playwright.assertions
                        .LocatorAssertions.IsVisibleOptions()
                        .setTimeout(navigationTimeout)
        );

        StepLogger.pass(
                "Navigate to " + name,
                expected + " page should open",
                "Destination verified: " + page.url()
        );
    }
}
