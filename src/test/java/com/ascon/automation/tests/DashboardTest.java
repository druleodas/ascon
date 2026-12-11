package com.ascon.automation.tests;

import com.ascon.automation.pages.DashboardPage;
import com.ascon.automation.pages.NavigationPage;
import com.ascon.automation.core.*;
import com.ascon.automation.models.*;

import org.testng.annotations.*;

import java.util.List;

import static com.microsoft.playwright.assertions
        .PlaywrightAssertions.assertThat;

/**
 * Ascon ZNMS Dashboard regression suite.
 *
 * Read-only functional and data reconciliation tests.
 * Each destination workflow restores Dashboard.
 */
public class DashboardTest extends AuthenticatedBaseTest {

    private DashboardPage dashboard;
    private NavigationPage navigation;

    @BeforeMethod(alwaysRun = true)
    public void initializeDashboard() {

        dashboard = new DashboardPage(page);
        navigation = new NavigationPage(page);
    }

    // DASHBOARD_1

    @Test(priority = 1)
    @TestCaseInfo(
        id = "DASHBOARD_1",
        module = "Dashboard",
        type = TestType.FUNCTIONAL,
        scenario = "Verify sidebar expansion and Dashboard navigation",
        preconditions = "User is authenticated and required modules are accessible",
        expectedResult = "Sidebar expands and Dashboard opens with correct route and selected state"
    )
    public void dashboard1() {

        navigation.collapseSidebar();
        navigation.expandSidebar();
        dashboard.verifyNavigationFromReference();
    }


    // DASHBOARD_2

    @Test(priority = 2)
    @TestCaseInfo(
        id = "DASHBOARD_2",
        module = "Dashboard",
        type = TestType.UI,
        scenario = "Verify all Dashboard cards and sections",
        preconditions = "User is authenticated and required modules are accessible",
        expectedResult = "All five summary cards and Dashboard sections are displayed correctly"
    )
    public void dashboard2() {

        dashboard.openDashboard();

        for (String key : List.of(
                "total",
                "active",
                "maintenance",
                "decommissioned",
                "categories")) {

            assertThat(dashboard.summaryCard(key)).hasCount(1);

            dashboard.verifyCard(key);
            dashboard.verifyCardIcon(key);
            dashboard.readCount(key);

            assertThat(dashboard.cardAction(key)).isEnabled();
        }

        dashboard.verifyAllSections();
    }


    // DASHBOARD_3

    @Test(priority = 3)
    @TestCaseInfo(
        id = "DASHBOARD_3",
        module = "Dashboard",
        type = TestType.FUNCTIONAL,
        scenario = "Verify Total Assets navigation and inventory reconciliation",
        preconditions = "User is authenticated and required modules are accessible",
        expectedResult = "Dashboard total matches complete Asset Inventory record count"
    )
    public void dashboard3() {

        dashboard.verifyInventoryCard("total", null);
    }


    // DASHBOARD_4

    @Test(priority = 4)
    @TestCaseInfo(
        id = "DASHBOARD_4",
        module = "Dashboard",
        type = TestType.FUNCTIONAL,
        scenario = "Verify Active Assets navigation and count reconciliation",
        preconditions = "User is authenticated and required modules are accessible",
        expectedResult = "Dashboard Active count matches active records in destination inventory"
    )
    public void dashboard4() {

        dashboard.verifyInventoryCard("active", "Active");
    }


    // DASHBOARD_5

    @Test(priority = 5)
    @TestCaseInfo(
        id = "DASHBOARD_5",
        module = "Dashboard",
        type = TestType.FUNCTIONAL,
        scenario = "Verify Maintenance Assets navigation and count reconciliation",
        preconditions = "User is authenticated and required modules are accessible",
        expectedResult = "Dashboard Maintenance count matches maintenance records in destination inventory"
    )
    public void dashboard5() {

        dashboard.verifyInventoryCard("maintenance", "Maintenance");
    }


    // DASHBOARD_6

    @Test(priority = 6)
    @TestCaseInfo(
        id = "DASHBOARD_6",
        module = "Dashboard",
        type = TestType.FUNCTIONAL,
        scenario = "Verify Decommissioned Assets navigation and count reconciliation",
        preconditions = "User is authenticated and required modules are accessible",
        expectedResult = "Dashboard Decommissioned count matches decommissioned inventory records"
    )
    public void dashboard6() {

        dashboard.verifyInventoryCard(
            "decommissioned", "Decommissioned"
        );
    }


    // DASHBOARD_7

    @Test(priority = 7)
    @TestCaseInfo(
        id = "DASHBOARD_7",
        module = "Dashboard",
        type = TestType.FUNCTIONAL,
        scenario = "Verify Categories navigation and distinct category count",
        preconditions = "User is authenticated and required modules are accessible",
        expectedResult = "Dashboard category count matches distinct inventory categories"
    )
    public void dashboard7() {

        dashboard.verifyInventoryCard("categories", null);
    }


    // DASHBOARD_8

    @Test(priority = 8)
    @TestCaseInfo(
        id = "DASHBOARD_8",
        module = "Dashboard",
        type = TestType.FUNCTIONAL,
        scenario = "Verify Assets Quick Action and inventory data",
        preconditions = "User is authenticated and required modules are accessible",
        expectedResult = "Assets Quick Action opens inventory with matching asset count"
    )
    public void dashboard8() {

        dashboard.verifyAssetsQuickAction();
    }


    // DASHBOARD_9

    @Test(priority = 9)
    @TestCaseInfo(
        id = "DASHBOARD_9",
        module = "Dashboard",
        type = TestType.FUNCTIONAL,
        scenario = "Verify Spares Quick Action navigation",
        preconditions = "User is authenticated and required modules are accessible",
        expectedResult = "Spare Parts page opens successfully and returns to Dashboard"
    )
    public void dashboard9() {

        dashboard.verifySparesQuickAction();
    }


    // DASHBOARD_10

    @Test(priority = 10)
    @TestCaseInfo(
        id = "DASHBOARD_10",
        module = "Dashboard",
        type = TestType.FUNCTIONAL,
        scenario = "Verify Warehouses Quick Action navigation",
        preconditions = "User is authenticated and required modules are accessible",
        expectedResult = "Warehouses destination opens with its expected heading"
    )
    public void dashboard10() {

        dashboard.verifyQuickDestination(
            "Warehouses", "Warehouse"
        );
    }


    // DASHBOARD_11

    @Test(priority = 11)
    @TestCaseInfo(
        id = "DASHBOARD_11",
        module = "Dashboard",
        type = TestType.FUNCTIONAL,
        scenario = "Verify Reports Quick Action navigation",
        preconditions = "User is authenticated and required modules are accessible",
        expectedResult = "Reports destination opens with its expected heading"
    )
    public void dashboard11() {

        dashboard.verifyQuickDestination("Reports", "Report");
    }


    // DASHBOARD_12

    @Test(priority = 12)
    @TestCaseInfo(
        id = "DASHBOARD_12",
        module = "Dashboard",
        type = TestType.VALIDATION,
        scenario = "Verify Asset Status chart and category distribution",
        preconditions = "User is authenticated and required modules are accessible",
        expectedResult = "Chart counts and category distribution match Dashboard and inventory data"
    )
    public void dashboard12() {

        org.testng.asserts.SoftAssert checks =
                new org.testng.asserts.SoftAssert();

        try {
            dashboard.verifyStatusChart();
        } catch (AssertionError | RuntimeException error) {
            checks.fail("Asset Status chart: " + error.getMessage(), error);
        }

        try {
            dashboard.verifyCategoryDistribution();
        } catch (AssertionError | RuntimeException error) {
            checks.fail("Category distribution: " + error.getMessage(), error);
        }

        checks.assertAll();
    }


    // DASHBOARD_13

    @Test(priority = 13)
    @TestCaseInfo(
        id = "DASHBOARD_13",
        module = "Dashboard",
        type = TestType.VALIDATION,
        scenario = "Verify Low Stock Alerts empty state",
        preconditions = "User is authenticated and required modules are accessible",
        expectedResult = "Low Stock Alerts widget displays its expected empty-state message"
    )
    public void dashboard13() {

        dashboard.verifyAlertWidget(
            "Low Stock Alerts",
            "No upcoming alerts"
        );
    }


    // DASHBOARD_14

    @Test(priority = 14)
    @TestCaseInfo(
        id = "DASHBOARD_14",
        module = "Dashboard",
        type = TestType.VALIDATION,
        scenario = "Verify Expiring Warranties and Contracts empty state",
        preconditions = "User is authenticated and required modules are accessible",
        expectedResult = "Warranty and contract widget displays its expected empty-state message"
    )
    public void dashboard14() {

        dashboard.verifyAlertWidget(
            "Expiring Warranties & Contracts",
            "No upcoming expirations"
        );
    }


    // DASHBOARD_15

    @Test(priority = 15)
    @TestCaseInfo(
        id = "DASHBOARD_15",
        module = "Dashboard",
        type = TestType.FUNCTIONAL,
        scenario = "Verify Dashboard refresh and data consistency",
        preconditions = "User is authenticated and required modules are accessible",
        expectedResult = "Dashboard reloads successfully with consistent summary counts"
    )
    public void dashboard15() {

        dashboard.verifyDashboardRefresh();
    }

}
