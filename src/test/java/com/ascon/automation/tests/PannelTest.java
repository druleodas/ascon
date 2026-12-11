
package com.ascon.automation.tests;

import com.ascon.automation.core.StepLogger;
import com.ascon.automation.models.TestCaseInfo;
import com.ascon.automation.models.TestType;
import com.ascon.automation.pages.NavigationPage;

import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public class PannelTest extends AuthenticatedBaseTest {

    private NavigationPage nav;

    @BeforeMethod(alwaysRun = true)
    public void initializeNavigation() {
        nav = new NavigationPage(page);
    }

    private void openInventory(String child) {

        nav.expandGroup(
                "inventory.menu",
                "inventory.spare-parts"
        );

        nav.openPage(
                "inventory." + child,
                child
        );
    }

    private void verifyMainMenus() {

        nav.expandSidebar();

        String[] groups = {
                "assets.menu",
                "inventory.menu",
                "itam.menu"
        };

        String[] links = {
                "dashboard",
                "locations",
                "audit-log",
                "zone-configuration",
                "control-center",
                "reports",
                "help"
        };

        for (String group : groups) {

            assertThat(nav.menu(group)).isVisible();

            StepLogger.pass(
                    "Verify menu " + group,
                    "Menu should be visible",
                    "Menu is visible"
            );
        }

        for (String link : links) {

            assertThat(nav.link(link)).isVisible();

            StepLogger.pass(
                    "Verify link " + link,
                    "Link should be visible",
                    "Link is visible"
            );
        }
    }

    private void verifyCollapsedMenus() {

        nav.collapseGroup(
                "assets.menu", "assets.asset-list"
        );

        nav.collapseGroup(
                "inventory.menu", "inventory.spare-parts"
        );

        nav.collapseGroup(
                "itam.menu", "itam.software-assets"
        );

        String[] children = {
                "assets.asset-list",
                "inventory.spare-parts",
                "inventory.spare-movements",
                "inventory.stock-levels",
                "inventory.warehouses",
                "itam.software-assets"
        };

        for (String child : children) {

            assertThat(nav.link(child)).isHidden();

            StepLogger.pass(
                    "Verify hidden submenu " + child,
                    "Collapsed submenu should be hidden",
                    "Submenu is hidden"
            );
        }
    }

    @Test(priority = 1)
    @TestCaseInfo(
            id = "PANNEL_1",
            module = "PannelTest",
            type = TestType.FUNCTIONAL,
            scenario = "Verify sidebar expansion",
            preconditions = "Authenticated application session",
            expectedResult = "Verify sidebar expansion successfully"
    )
    public void pannel1() {

        nav.expandSidebar();

    }

    @Test(priority = 2)
    @TestCaseInfo(
            id = "PANNEL_2",
            module = "PannelTest",
            type = TestType.FUNCTIONAL,
            scenario = "Verify sidebar collapse",
            preconditions = "Authenticated application session",
            expectedResult = "Verify sidebar collapse successfully"
    )
    public void pannel2() {

        nav.collapseSidebar();

    }

    @Test(priority = 3)
    @TestCaseInfo(
            id = "PANNEL_3",
            module = "PannelTest",
            type = TestType.FUNCTIONAL,
            scenario = "Verify repeated sidebar toggle",
            preconditions = "Authenticated application session",
            expectedResult = "Verify repeated sidebar toggle successfully"
    )
    public void pannel3() {

        nav.expandSidebar(); nav.collapseSidebar(); nav.expandSidebar();

    }

    @Test(priority = 4)
    @TestCaseInfo(
            id = "PANNEL_4",
            module = "PannelTest",
            type = TestType.UI,
            scenario = "Verify all main menu entries",
            preconditions = "Authenticated application session",
            expectedResult = "Verify all main menu entries successfully"
    )
    public void pannel4() {

        verifyMainMenus();

    }

    @Test(priority = 5)
    @TestCaseInfo(
            id = "PANNEL_5",
            module = "PannelTest",
            type = TestType.FUNCTIONAL,
            scenario = "Verify Assets menu expansion",
            preconditions = "Authenticated application session",
            expectedResult = "Verify Assets menu expansion successfully"
    )
    public void pannel5() {

        nav.expandGroup("assets.menu", "assets.asset-list");

    }

    @Test(priority = 6)
    @TestCaseInfo(
            id = "PANNEL_6",
            module = "PannelTest",
            type = TestType.POSITIVE,
            scenario = "Verify Asset List navigation",
            preconditions = "Authenticated application session",
            expectedResult = "Verify Asset List navigation successfully"
    )
    public void pannel6() {

        nav.expandGroup("assets.menu", "assets.asset-list"); nav.openPage("assets.asset-list", "asset-list");

    }

    @Test(priority = 7)
    @TestCaseInfo(
            id = "PANNEL_7",
            module = "PannelTest",
            type = TestType.FUNCTIONAL,
            scenario = "Verify Assets menu collapse",
            preconditions = "Authenticated application session",
            expectedResult = "Verify Assets menu collapse successfully"
    )
    public void pannel7() {

        nav.collapseGroup("assets.menu", "assets.asset-list");

    }

    @Test(priority = 8)
    @TestCaseInfo(
            id = "PANNEL_8",
            module = "PannelTest",
            type = TestType.POSITIVE,
            scenario = "Verify Dashboard navigation",
            preconditions = "Authenticated application session",
            expectedResult = "Verify Dashboard navigation successfully"
    )
    public void pannel8() {

        nav.expandSidebar(); nav.openPage("dashboard", "dashboard");

    }

    @Test(priority = 9)
    @TestCaseInfo(
            id = "PANNEL_9",
            module = "PannelTest",
            type = TestType.FUNCTIONAL,
            scenario = "Verify Inventory menu expansion",
            preconditions = "Authenticated application session",
            expectedResult = "Verify Inventory menu expansion successfully"
    )
    public void pannel9() {

        nav.expandGroup("inventory.menu", "inventory.spare-parts");

    }

    @Test(priority = 10)
    @TestCaseInfo(
            id = "PANNEL_10",
            module = "PannelTest",
            type = TestType.POSITIVE,
            scenario = "Verify Spare Parts navigation",
            preconditions = "Authenticated application session",
            expectedResult = "Verify Spare Parts navigation successfully"
    )
    public void pannel10() {

        openInventory("spare-parts");

    }

    @Test(priority = 11)
    @TestCaseInfo(
            id = "PANNEL_11",
            module = "PannelTest",
            type = TestType.POSITIVE,
            scenario = "Verify Spare Movements navigation",
            preconditions = "Authenticated application session",
            expectedResult = "Verify Spare Movements navigation successfully"
    )
    public void pannel11() {

        openInventory("spare-movements");

    }

    @Test(priority = 12)
    @TestCaseInfo(
            id = "PANNEL_12",
            module = "PannelTest",
            type = TestType.POSITIVE,
            scenario = "Verify Stock Levels navigation",
            preconditions = "Authenticated application session",
            expectedResult = "Verify Stock Levels navigation successfully"
    )
    public void pannel12() {

        openInventory("stock-levels");

    }

    @Test(priority = 13)
    @TestCaseInfo(
            id = "PANNEL_13",
            module = "PannelTest",
            type = TestType.POSITIVE,
            scenario = "Verify Warehouses navigation",
            preconditions = "Authenticated application session",
            expectedResult = "Verify Warehouses navigation successfully"
    )
    public void pannel13() {

        openInventory("warehouses");

    }

    @Test(priority = 14)
    @TestCaseInfo(
            id = "PANNEL_14",
            module = "PannelTest",
            type = TestType.FUNCTIONAL,
            scenario = "Verify Inventory menu collapse",
            preconditions = "Authenticated application session",
            expectedResult = "Verify Inventory menu collapse successfully"
    )
    public void pannel14() {

        nav.collapseGroup("inventory.menu", "inventory.spare-parts");

    }

    @Test(priority = 15)
    @TestCaseInfo(
            id = "PANNEL_15",
            module = "PannelTest",
            type = TestType.POSITIVE,
            scenario = "Verify Locations navigation",
            preconditions = "Authenticated application session",
            expectedResult = "Verify Locations navigation successfully"
    )
    public void pannel15() {

        nav.expandSidebar(); nav.openPage("locations", "locations");

    }

    @Test(priority = 16)
    @TestCaseInfo(
            id = "PANNEL_16",
            module = "PannelTest",
            type = TestType.POSITIVE,
            scenario = "Verify Audit Log navigation",
            preconditions = "Authenticated application session",
            expectedResult = "Verify Audit Log navigation successfully"
    )
    public void pannel16() {

        nav.expandSidebar(); nav.openPage("audit-log", "audit-log");

    }

    @Test(priority = 17)
    @TestCaseInfo(
            id = "PANNEL_17",
            module = "PannelTest",
            type = TestType.POSITIVE,
            scenario = "Verify Zone Configuration navigation",
            preconditions = "Authenticated application session",
            expectedResult = "Verify Zone Configuration navigation successfully"
    )
    public void pannel17() {

        nav.expandSidebar(); nav.openPage("zone-configuration", "zone-configuration");

    }

    @Test(priority = 18)
    @TestCaseInfo(
            id = "PANNEL_18",
            module = "PannelTest",
            type = TestType.FUNCTIONAL,
            scenario = "Verify ITAM menu expansion",
            preconditions = "Authenticated application session",
            expectedResult = "Verify ITAM menu expansion successfully"
    )
    public void pannel18() {

        nav.expandGroup("itam.menu", "itam.software-assets");

    }

    @Test(priority = 19)
    @TestCaseInfo(
            id = "PANNEL_19",
            module = "PannelTest",
            type = TestType.POSITIVE,
            scenario = "Verify Software Assets navigation",
            preconditions = "Authenticated application session",
            expectedResult = "Verify Software Assets navigation successfully"
    )
    public void pannel19() {

        nav.expandGroup("itam.menu", "itam.software-assets"); nav.openPage("itam.software-assets", "software-assets");

    }

    @Test(priority = 20)
    @TestCaseInfo(
            id = "PANNEL_20",
            module = "PannelTest",
            type = TestType.FUNCTIONAL,
            scenario = "Verify ITAM menu collapse",
            preconditions = "Authenticated application session",
            expectedResult = "Verify ITAM menu collapse successfully"
    )
    public void pannel20() {

        nav.collapseGroup("itam.menu", "itam.software-assets");

    }

    @Test(priority = 21)
    @TestCaseInfo(
            id = "PANNEL_21",
            module = "PannelTest",
            type = TestType.POSITIVE,
            scenario = "Verify Control Center navigation",
            preconditions = "Authenticated application session",
            expectedResult = "Verify Control Center navigation successfully"
    )
    public void pannel21() {

        nav.expandSidebar(); nav.openPage("control-center", "control-center");

    }

    @Test(priority = 22)
    @TestCaseInfo(
            id = "PANNEL_22",
            module = "PannelTest",
            type = TestType.POSITIVE,
            scenario = "Verify Reports navigation",
            preconditions = "Authenticated application session",
            expectedResult = "Verify Reports navigation successfully"
    )
    public void pannel22() {

        nav.expandSidebar(); nav.openPage("reports", "reports");

    }

    @Test(priority = 23)
    @TestCaseInfo(
            id = "PANNEL_23",
            module = "PannelTest",
            type = TestType.POSITIVE,
            scenario = "Verify Help and Guide navigation",
            preconditions = "Authenticated application session",
            expectedResult = "Verify Help and Guide navigation successfully"
    )
    public void pannel23() {

        nav.expandSidebar(); nav.openPage("help", "help");

    }

    @Test(priority = 24)
    @TestCaseInfo(
            id = "PANNEL_24",
            module = "PannelTest",
            type = TestType.NEGATIVE,
            scenario = "Verify collapsed submenu items are hidden",
            preconditions = "Authenticated application session",
            expectedResult = "Verify collapsed submenu items are hidden successfully"
    )
    public void pannel24() {

        verifyCollapsedMenus();

    }

    @Test(priority = 25)
    @TestCaseInfo(
            id = "PANNEL_25",
            module = "PannelTest",
            type = TestType.FUNCTIONAL,
            scenario = "Verify sidebar collapse after navigation",
            preconditions = "Authenticated application session",
            expectedResult = "Verify sidebar collapse after navigation successfully"
    )
    public void pannel25() {

        nav.collapseSidebar();

    }

}
