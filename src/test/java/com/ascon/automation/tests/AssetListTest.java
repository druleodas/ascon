package com.ascon.automation.tests;
import com.ascon.automation.pages.*;
import com.ascon.automation.config.ConfigManager;
import com.ascon.automation.core.*;
import com.ascon.automation.models.*;
import com.microsoft.playwright.*;
import com.microsoft.playwright.options.AriaRole;
import org.testng.ITestResult;
import org.testng.SkipException;
import org.testng.annotations.*;
import java.util.*;
import java.nio.file.*;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
public class AssetListTest extends AuthenticatedBaseTest {
 private AssetListPage asset;
 private AddAssetPage form;
 private String inventoryUrl;
 private boolean reuseInventory;

 @BeforeMethod(alwaysRun = true)
 public void initializeAssetPage() {
     if (page == null) return;
     asset = new AssetListPage(page);
     form = new AddAssetPage(page);

     if (reuseInventory && resetInventory()) {
         return;
     }

     if (inventoryUrl != null) {
         page.reload();
     }
     asset.openAssetList();
     inventoryUrl = page.url();
 }

 private boolean resetInventory() {
     if (!page.url().equals(inventoryUrl) || !asset.heading().isVisible()) {
         return false;
     }

     try {
         // Teardown has already captured the previous test's evidence.
         form.cancel();
         return !page.locator(".cygnet-modal-content:visible, .dd-menu-open:visible, "
                 + ".Toastify__toast--error:visible").first().isVisible()
                 && asset.searchInput().inputValue().isEmpty();
     } catch (PlaywrightException | AssertionError e) {
         return false;
     }
 }

 @AfterMethod(alwaysRun = true)
 public void rememberInventoryState(ITestResult result) {
     reuseInventory = inventoryUrl != null
             && (result.isSuccess() || result.getStatus() == ITestResult.SKIP);
 }

 private String unique(){return "QA_"+UUID.randomUUID().toString().replace("-","").substring(0,16);}
 private void mutation(){if(!ConfigManager.getBoolean("assetlist.allow.mutations",false))throw new SkipException("Requires authorized disposable test environment; assetlist.allow.mutations=true");}
 private void search(String text){asset.searchInput().fill(text);asset.searchInput().press("Enter");}
 private void rejectMissingFields(int mask) {
     mutation();
     form.open();
     form.fill(mask, unique(), unique());
     form.button("Save").click();
     assertThat(form.modal()).isVisible();
     Locator evidence = page.locator(
             ".Toastify__toast--error, .cygnet-modal-content input:invalid, "
                     + ".cygnet-modal-content [aria-invalid=true]").first();
     assertThat(evidence).isVisible();
     StepLogger.pass("Reject submission", "Validation evidence visible",
             evidence.evaluate("e => e.validationMessage || e.textContent || e.getAttribute('aria-invalid')")
                     .toString());
 }

 private String create() {

     mutation();

     String name = unique();
     String serial = unique();

     String testCaseId = org.testng.Reporter
         .getCurrentTestResult()
         .getMethod()
         .getConstructorOrMethod()
         .getMethod()
         .getAnnotation(TestCaseInfo.class)
         .id();

     form.open();
     form.fill(31, name, serial);

     com.ascon.automation.utils.TestAssetRegistry.record(
         testCaseId, name, serial, "SUBMISSION_ATTEMPTED"
     );

     form.button("Save").click();

     assertThat(form.modal()).isHidden();

     search(name);

     assertThat(page.locator(".cygnet-table-body-scroll")
         .getByText(name,
             new Locator.GetByTextOptions().setExact(true)))
         .isVisible();

     com.ascon.automation.utils.TestAssetRegistry.record(
         testCaseId, name, serial, "CREATION_VERIFIED"
     );

     StepLogger.pass(
         "Create asset",
         "Created asset visible",
         name + " | Serial: " + serial
     );

     return name;
 }
 private void validateDownload(Download d) throws Exception {Path dir=ExecutionManager.getExecutionDirectory().resolve("downloads"); Files.createDirectories(dir); Path file=dir.resolve(UUID.randomUUID()+"-"+Path.of(d.suggestedFilename()).getFileName()); d.saveAs(file); if(Files.size(file)==0)throw new AssertionError("Empty download"); StepLogger.pass("Download file","Nonempty file",file.getFileName()+" : "+Files.size(file)+" bytes");}
 private void downloadTemplate(String category) throws Exception {page.locator(".templateDownloadDrpDown .dd-trigger").click(); validateDownload(page.waitForDownload(()->page.locator(".dd-menu-open").getByRole(AriaRole.BUTTON,new Locator.GetByRoleOptions().setName(category).setExact(true)).click()));}
 @Test(priority=1) @TestCaseInfo(id="ASSET_1",module="Asset List",type=TestType.POSITIVE,scenario="Open Asset Inventory",preconditions="Authenticated test environment",expectedResult="Inventory heading and table visible")
 public void asset1() throws Exception { asset.openAssetList(); assertThat(asset.tableContainer()).isVisible(); StepLogger.pass("Open Asset Inventory","Inventory heading and table visible","Assertions passed"); }
 @Test(priority=2) @TestCaseInfo(id="ASSET_2",module="Asset List",type=TestType.FUNCTIONAL,scenario="Inventory state",preconditions="Authenticated test environment",expectedResult="Records or empty state displayed")
 public void asset2() throws Exception { assertThat(page.locator(".cygnet-table-body-scroll tbody tr, .no-data").first()).isVisible(); StepLogger.pass("Inventory state","Records or empty state displayed","Assertions passed"); }
 @Test(priority=3) @TestCaseInfo(id="ASSET_3",module="Asset List",type=TestType.UI,scenario="Open Add Asset",preconditions="Authenticated test environment",expectedResult="Form and actions visible")
 public void asset3() throws Exception { form.open(); for(String b:List.of("Save","Reset","Cancel")) assertThat(form.button(b)).isVisible(); StepLogger.pass("Open Add Asset","Form and actions visible","Assertions passed"); }
 @Test(priority=4) @TestCaseInfo(id="ASSET_4",module="Asset List",type=TestType.UI,scenario="Verify field name",preconditions="Authenticated test environment",expectedResult="Input visible")
 public void asset4() throws Exception { form.open(); assertThat(form.input("name")).isVisible(); StepLogger.pass("Verify field name","Input visible","Assertions passed"); }
 @Test(priority=5) @TestCaseInfo(id="ASSET_5",module="Asset List",type=TestType.UI,scenario="Verify field serialNo",preconditions="Authenticated test environment",expectedResult="Input visible")
 public void asset5() throws Exception { form.open(); assertThat(form.input("serialNo")).isVisible(); StepLogger.pass("Verify field serialNo","Input visible","Assertions passed"); }
 @Test(priority=6) @TestCaseInfo(id="ASSET_6",module="Asset List",type=TestType.UI,scenario="Verify field assetTag",preconditions="Authenticated test environment",expectedResult="Input visible")
 public void asset6() throws Exception { form.open(); assertThat(form.input("assetTag")).isVisible(); StepLogger.pass("Verify field assetTag","Input visible","Assertions passed"); }
 @Test(priority=7) @TestCaseInfo(id="ASSET_7",module="Asset List",type=TestType.UI,scenario="Verify field manufacturer",preconditions="Authenticated test environment",expectedResult="Input visible")
 public void asset7() throws Exception { form.open(); assertThat(form.input("manufacturer")).isVisible(); StepLogger.pass("Verify field manufacturer","Input visible","Assertions passed"); }
 @Test(priority=8) @TestCaseInfo(id="ASSET_8",module="Asset List",type=TestType.UI,scenario="Verify field customerName",preconditions="Authenticated test environment",expectedResult="Input visible")
 public void asset8() throws Exception { form.open(); assertThat(form.input("customerName")).isVisible(); StepLogger.pass("Verify field customerName","Input visible","Assertions passed"); }
 @Test(priority=9) @TestCaseInfo(id="ASSET_9",module="Asset List",type=TestType.UI,scenario="Verify field model",preconditions="Authenticated test environment",expectedResult="Input visible")
 public void asset9() throws Exception { form.open(); assertThat(form.input("model")).isVisible(); StepLogger.pass("Verify field model","Input visible","Assertions passed"); }
 @Test(priority=10) @TestCaseInfo(id="ASSET_10",module="Asset List",type=TestType.UI,scenario="Verify field owner",preconditions="Authenticated test environment",expectedResult="Input visible")
 public void asset10() throws Exception { form.open(); assertThat(form.input("owner")).isVisible(); StepLogger.pass("Verify field owner","Input visible","Assertions passed"); }
 @Test(priority=11) @TestCaseInfo(id="ASSET_11",module="Asset List",type=TestType.UI,scenario="Verify dropdown Category",preconditions="Authenticated test environment",expectedResult="Dropdown visible")
 public void asset11() throws Exception { form.open(); assertThat(form.trigger("Category")).isVisible(); StepLogger.pass("Verify dropdown Category","Dropdown visible","Assertions passed"); }
 @Test(priority=12) @TestCaseInfo(id="ASSET_12",module="Asset List",type=TestType.UI,scenario="Verify dropdown Sub Category",preconditions="Authenticated test environment",expectedResult="Dropdown visible")
 public void asset12() throws Exception { form.open(); assertThat(form.trigger("Sub Category")).isVisible(); StepLogger.pass("Verify dropdown Sub Category","Dropdown visible","Assertions passed"); }
 @Test(priority=13) @TestCaseInfo(id="ASSET_13",module="Asset List",type=TestType.UI,scenario="Verify dropdown Status",preconditions="Authenticated test environment",expectedResult="Dropdown visible")
 public void asset13() throws Exception { form.open(); assertThat(form.trigger("Status")).isVisible(); StepLogger.pass("Verify dropdown Status","Dropdown visible","Assertions passed"); }
 @Test(priority=14) @TestCaseInfo(id="ASSET_14",module="Asset List",type=TestType.UI,scenario="Verify dropdown Location",preconditions="Authenticated test environment",expectedResult="Dropdown visible")
 public void asset14() throws Exception { form.open(); assertThat(form.trigger("Location")).isVisible(); StepLogger.pass("Verify dropdown Location","Dropdown visible","Assertions passed"); }
 @Test(priority=15) @TestCaseInfo(id="ASSET_15",module="Asset List",type=TestType.UI,scenario="Verify dropdown Parent Asset(Optional)",preconditions="Authenticated test environment",expectedResult="Dropdown visible")
 public void asset15() throws Exception { form.open(); assertThat(form.trigger("Parent Asset\\(Optional\\)")).isVisible(); StepLogger.pass("Verify dropdown Parent Asset(Optional)","Dropdown visible","Assertions passed"); }
 @Test(priority=16) @TestCaseInfo(id="ASSET_16",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 00000",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset16() throws Exception { rejectMissingFields(0); StepLogger.pass("Required field combination 00000","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=17) @TestCaseInfo(id="ASSET_17",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 00001",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset17() throws Exception { rejectMissingFields(1); StepLogger.pass("Required field combination 00001","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=18) @TestCaseInfo(id="ASSET_18",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 00010",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset18() throws Exception { rejectMissingFields(2); StepLogger.pass("Required field combination 00010","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=19) @TestCaseInfo(id="ASSET_19",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 00011",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset19() throws Exception { rejectMissingFields(3); StepLogger.pass("Required field combination 00011","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=20) @TestCaseInfo(id="ASSET_20",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 00100",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset20() throws Exception { rejectMissingFields(4); StepLogger.pass("Required field combination 00100","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=21) @TestCaseInfo(id="ASSET_21",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 00101",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset21() throws Exception { rejectMissingFields(5); StepLogger.pass("Required field combination 00101","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=22) @TestCaseInfo(id="ASSET_22",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 00110",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset22() throws Exception { rejectMissingFields(6); StepLogger.pass("Required field combination 00110","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=23) @TestCaseInfo(id="ASSET_23",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 00111",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset23() throws Exception { rejectMissingFields(7); StepLogger.pass("Required field combination 00111","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=24) @TestCaseInfo(id="ASSET_24",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 01000",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset24() throws Exception { rejectMissingFields(8); StepLogger.pass("Required field combination 01000","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=25) @TestCaseInfo(id="ASSET_25",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 01001",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset25() throws Exception { rejectMissingFields(9); StepLogger.pass("Required field combination 01001","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=26) @TestCaseInfo(id="ASSET_26",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 01010",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset26() throws Exception { rejectMissingFields(10); StepLogger.pass("Required field combination 01010","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=27) @TestCaseInfo(id="ASSET_27",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 01011",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset27() throws Exception { rejectMissingFields(11); StepLogger.pass("Required field combination 01011","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=28) @TestCaseInfo(id="ASSET_28",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 01100",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset28() throws Exception { rejectMissingFields(12); StepLogger.pass("Required field combination 01100","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=29) @TestCaseInfo(id="ASSET_29",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 01101",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset29() throws Exception { rejectMissingFields(13); StepLogger.pass("Required field combination 01101","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=30) @TestCaseInfo(id="ASSET_30",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 01110",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset30() throws Exception { rejectMissingFields(14); StepLogger.pass("Required field combination 01110","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=31) @TestCaseInfo(id="ASSET_31",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 01111",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset31() throws Exception { rejectMissingFields(15); StepLogger.pass("Required field combination 01111","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=32) @TestCaseInfo(id="ASSET_32",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 10000",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset32() throws Exception { rejectMissingFields(16); StepLogger.pass("Required field combination 10000","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=33) @TestCaseInfo(id="ASSET_33",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 10001",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset33() throws Exception { rejectMissingFields(17); StepLogger.pass("Required field combination 10001","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=34) @TestCaseInfo(id="ASSET_34",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 10010",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset34() throws Exception { rejectMissingFields(18); StepLogger.pass("Required field combination 10010","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=35) @TestCaseInfo(id="ASSET_35",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 10011",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset35() throws Exception { rejectMissingFields(19); StepLogger.pass("Required field combination 10011","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=36) @TestCaseInfo(id="ASSET_36",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 10100",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset36() throws Exception { rejectMissingFields(20); StepLogger.pass("Required field combination 10100","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=37) @TestCaseInfo(id="ASSET_37",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 10101",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset37() throws Exception { rejectMissingFields(21); StepLogger.pass("Required field combination 10101","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=38) @TestCaseInfo(id="ASSET_38",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 10110",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset38() throws Exception { rejectMissingFields(22); StepLogger.pass("Required field combination 10110","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=39) @TestCaseInfo(id="ASSET_39",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 10111",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset39() throws Exception { rejectMissingFields(23); StepLogger.pass("Required field combination 10111","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=40) @TestCaseInfo(id="ASSET_40",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 11000",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset40() throws Exception { rejectMissingFields(24); StepLogger.pass("Required field combination 11000","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=41) @TestCaseInfo(id="ASSET_41",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 11001",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset41() throws Exception { rejectMissingFields(25); StepLogger.pass("Required field combination 11001","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=42) @TestCaseInfo(id="ASSET_42",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 11010",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset42() throws Exception { rejectMissingFields(26); StepLogger.pass("Required field combination 11010","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=43) @TestCaseInfo(id="ASSET_43",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 11011",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset43() throws Exception { rejectMissingFields(27); StepLogger.pass("Required field combination 11011","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=44) @TestCaseInfo(id="ASSET_44",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 11100",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset44() throws Exception { rejectMissingFields(28); StepLogger.pass("Required field combination 11100","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=45) @TestCaseInfo(id="ASSET_45",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 11101",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset45() throws Exception { rejectMissingFields(29); StepLogger.pass("Required field combination 11101","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=46) @TestCaseInfo(id="ASSET_46",module="Asset List",type=TestType.VALIDATION,scenario="Required field combination 11110",preconditions="Authenticated test environment",expectedResult="Incomplete submission rejected with validation evidence")
 public void asset46() throws Exception { rejectMissingFields(30); StepLogger.pass("Required field combination 11110","Incomplete submission rejected with validation evidence","Assertions passed"); }
 @Test(priority=47) @TestCaseInfo(id="ASSET_47",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select category Electrical",preconditions="Authenticated test environment",expectedResult="Category selected")
 public void asset47() throws Exception { form.open(); form.select("Category","Electrical"); StepLogger.pass("Select category Electrical","Category selected","Assertions passed"); }
 @Test(priority=48) @TestCaseInfo(id="ASSET_48",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select category Civil",preconditions="Authenticated test environment",expectedResult="Category selected")
 public void asset48() throws Exception { form.open(); form.select("Category","Civil"); StepLogger.pass("Select category Civil","Category selected","Assertions passed"); }
 @Test(priority=49) @TestCaseInfo(id="ASSET_49",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select category Mechanical",preconditions="Authenticated test environment",expectedResult="Category selected")
 public void asset49() throws Exception { form.open(); form.select("Category","Mechanical"); StepLogger.pass("Select category Mechanical","Category selected","Assertions passed"); }
 @Test(priority=50) @TestCaseInfo(id="ASSET_50",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select category Fire & Life Safety",preconditions="Authenticated test environment",expectedResult="Category selected")
 public void asset50() throws Exception { form.open(); form.select("Category","Fire & Life Safety"); StepLogger.pass("Select category Fire & Life Safety","Category selected","Assertions passed"); }
 @Test(priority=51) @TestCaseInfo(id="ASSET_51",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select category Security",preconditions="Authenticated test environment",expectedResult="Category selected")
 public void asset51() throws Exception { form.open(); form.select("Category","Security"); StepLogger.pass("Select category Security","Category selected","Assertions passed"); }
 @Test(priority=52) @TestCaseInfo(id="ASSET_52",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select category Plumbing",preconditions="Authenticated test environment",expectedResult="Category selected")
 public void asset52() throws Exception { form.open(); form.select("Category","Plumbing"); StepLogger.pass("Select category Plumbing","Category selected","Assertions passed"); }
 @Test(priority=53) @TestCaseInfo(id="ASSET_53",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select category IT",preconditions="Authenticated test environment",expectedResult="Category selected")
 public void asset53() throws Exception { form.open(); form.select("Category","IT"); StepLogger.pass("Select category IT","Category selected","Assertions passed"); }
 @Test(priority=54) @TestCaseInfo(id="ASSET_54",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select category Network Device",preconditions="Authenticated test environment",expectedResult="Category selected")
 public void asset54() throws Exception { form.open(); form.select("Category","Network Device"); StepLogger.pass("Select category Network Device","Category selected","Assertions passed"); }
 @Test(priority=55) @TestCaseInfo(id="ASSET_55",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select category Passive Infrastructure",preconditions="Authenticated test environment",expectedResult="Category selected")
 public void asset55() throws Exception { form.open(); form.select("Category","Passive Infrastructure"); StepLogger.pass("Select category Passive Infrastructure","Category selected","Assertions passed"); }
 @Test(priority=56) @TestCaseInfo(id="ASSET_56",module="Asset List",type=TestType.FUNCTIONAL,scenario="IT / Server",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset56() throws Exception { form.open(); form.select("Category","IT"); form.select("Sub Category","Server"); StepLogger.pass("IT / Server","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=57) @TestCaseInfo(id="ASSET_57",module="Asset List",type=TestType.FUNCTIONAL,scenario="IT / Laptop",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset57() throws Exception { form.open(); form.select("Category","IT"); form.select("Sub Category","Laptop"); StepLogger.pass("IT / Laptop","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=58) @TestCaseInfo(id="ASSET_58",module="Asset List",type=TestType.FUNCTIONAL,scenario="IT / Desktop",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset58() throws Exception { form.open(); form.select("Category","IT"); form.select("Sub Category","Desktop"); StepLogger.pass("IT / Desktop","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=59) @TestCaseInfo(id="ASSET_59",module="Asset List",type=TestType.FUNCTIONAL,scenario="IT / Switch",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset59() throws Exception { form.open(); form.select("Category","IT"); form.select("Sub Category","Switch"); StepLogger.pass("IT / Switch","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=60) @TestCaseInfo(id="ASSET_60",module="Asset List",type=TestType.FUNCTIONAL,scenario="IT / Router",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset60() throws Exception { form.open(); form.select("Category","IT"); form.select("Sub Category","Router"); StepLogger.pass("IT / Router","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=61) @TestCaseInfo(id="ASSET_61",module="Asset List",type=TestType.FUNCTIONAL,scenario="IT / Keyboard",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset61() throws Exception { form.open(); form.select("Category","IT"); form.select("Sub Category","Keyboard"); StepLogger.pass("IT / Keyboard","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=62) @TestCaseInfo(id="ASSET_62",module="Asset List",type=TestType.FUNCTIONAL,scenario="IT / Mouse",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset62() throws Exception { form.open(); form.select("Category","IT"); form.select("Sub Category","Mouse"); StepLogger.pass("IT / Mouse","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=63) @TestCaseInfo(id="ASSET_63",module="Asset List",type=TestType.FUNCTIONAL,scenario="IT / Printer",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset63() throws Exception { form.open(); form.select("Category","IT"); form.select("Sub Category","Printer"); StepLogger.pass("IT / Printer","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=64) @TestCaseInfo(id="ASSET_64",module="Asset List",type=TestType.FUNCTIONAL,scenario="IT / IP Phone",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset64() throws Exception { form.open(); form.select("Category","IT"); form.select("Sub Category","IP Phone"); StepLogger.pass("IT / IP Phone","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=65) @TestCaseInfo(id="ASSET_65",module="Asset List",type=TestType.FUNCTIONAL,scenario="IT / CCTV",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset65() throws Exception { form.open(); form.select("Category","IT"); form.select("Sub Category","CCTV"); StepLogger.pass("IT / CCTV","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=66) @TestCaseInfo(id="ASSET_66",module="Asset List",type=TestType.FUNCTIONAL,scenario="IT / Display Unit",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset66() throws Exception { form.open(); form.select("Category","IT"); form.select("Sub Category","Display Unit"); StepLogger.pass("IT / Display Unit","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=67) @TestCaseInfo(id="ASSET_67",module="Asset List",type=TestType.FUNCTIONAL,scenario="Civil / Building",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset67() throws Exception { form.open(); form.select("Category","Civil"); form.select("Sub Category","Building"); StepLogger.pass("Civil / Building","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=68) @TestCaseInfo(id="ASSET_68",module="Asset List",type=TestType.FUNCTIONAL,scenario="Civil / Foundation",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset68() throws Exception { form.open(); form.select("Category","Civil"); form.select("Sub Category","Foundation"); StepLogger.pass("Civil / Foundation","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=69) @TestCaseInfo(id="ASSET_69",module="Asset List",type=TestType.FUNCTIONAL,scenario="Civil / Roof",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset69() throws Exception { form.open(); form.select("Category","Civil"); form.select("Sub Category","Roof"); StepLogger.pass("Civil / Roof","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=70) @TestCaseInfo(id="ASSET_70",module="Asset List",type=TestType.FUNCTIONAL,scenario="Electrical / UPS",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset70() throws Exception { form.open(); form.select("Category","Electrical"); form.select("Sub Category","UPS"); StepLogger.pass("Electrical / UPS","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=71) @TestCaseInfo(id="ASSET_71",module="Asset List",type=TestType.FUNCTIONAL,scenario="Electrical / Transformer",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset71() throws Exception { form.open(); form.select("Category","Electrical"); form.select("Sub Category","Transformer"); StepLogger.pass("Electrical / Transformer","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=72) @TestCaseInfo(id="ASSET_72",module="Asset List",type=TestType.FUNCTIONAL,scenario="Electrical / Generator",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset72() throws Exception { form.open(); form.select("Category","Electrical"); form.select("Sub Category","Generator"); StepLogger.pass("Electrical / Generator","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=73) @TestCaseInfo(id="ASSET_73",module="Asset List",type=TestType.FUNCTIONAL,scenario="Electrical / Panel",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset73() throws Exception { form.open(); form.select("Category","Electrical"); form.select("Sub Category","Panel"); StepLogger.pass("Electrical / Panel","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=74) @TestCaseInfo(id="ASSET_74",module="Asset List",type=TestType.FUNCTIONAL,scenario="Security / Camera",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset74() throws Exception { form.open(); form.select("Category","Security"); form.select("Sub Category","Camera"); StepLogger.pass("Security / Camera","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=75) @TestCaseInfo(id="ASSET_75",module="Asset List",type=TestType.FUNCTIONAL,scenario="Security / Access Control",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset75() throws Exception { form.open(); form.select("Category","Security"); form.select("Sub Category","Access Control"); StepLogger.pass("Security / Access Control","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=76) @TestCaseInfo(id="ASSET_76",module="Asset List",type=TestType.FUNCTIONAL,scenario="Security / Motion Sensor",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset76() throws Exception { form.open(); form.select("Category","Security"); form.select("Sub Category","Motion Sensor"); StepLogger.pass("Security / Motion Sensor","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=77) @TestCaseInfo(id="ASSET_77",module="Asset List",type=TestType.FUNCTIONAL,scenario="Fire & Life Safety / Fire Detector",preconditions="Authenticated test environment",expectedResult="Dependent subcategory selectable")
 public void asset77() throws Exception { form.open(); form.select("Category","Fire & Life Safety"); form.select("Sub Category","Fire Detector"); StepLogger.pass("Fire & Life Safety / Fire Detector","Dependent subcategory selectable","Assertions passed"); }
 @Test(priority=78) @TestCaseInfo(id="ASSET_78",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select status In Stock",preconditions="Authenticated test environment",expectedResult="Status selected")
 public void asset78() throws Exception { form.open(); form.select("Status","In Stock"); StepLogger.pass("Select status In Stock","Status selected","Assertions passed"); }
 @Test(priority=79) @TestCaseInfo(id="ASSET_79",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select status Active",preconditions="Authenticated test environment",expectedResult="Status selected")
 public void asset79() throws Exception { form.open(); form.select("Status","Active"); StepLogger.pass("Select status Active","Status selected","Assertions passed"); }
 @Test(priority=80) @TestCaseInfo(id="ASSET_80",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select status In Transit",preconditions="Authenticated test environment",expectedResult="Status selected")
 public void asset80() throws Exception { form.open(); form.select("Status","In Transit"); StepLogger.pass("Select status In Transit","Status selected","Assertions passed"); }
 @Test(priority=81) @TestCaseInfo(id="ASSET_81",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select status In Maintenance",preconditions="Authenticated test environment",expectedResult="Status selected")
 public void asset81() throws Exception { form.open(); form.select("Status","In Maintenance"); StepLogger.pass("Select status In Maintenance","Status selected","Assertions passed"); }
 @Test(priority=82) @TestCaseInfo(id="ASSET_82",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select status Under Repair",preconditions="Authenticated test environment",expectedResult="Status selected")
 public void asset82() throws Exception { form.open(); form.select("Status","Under Repair"); StepLogger.pass("Select status Under Repair","Status selected","Assertions passed"); }
 @Test(priority=83) @TestCaseInfo(id="ASSET_83",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select status Decommissioned",preconditions="Authenticated test environment",expectedResult="Status selected")
 public void asset83() throws Exception { form.open(); form.select("Status","Decommissioned"); StepLogger.pass("Select status Decommissioned","Status selected","Assertions passed"); }
 @Test(priority=84) @TestCaseInfo(id="ASSET_84",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select status Retired",preconditions="Authenticated test environment",expectedResult="Status selected")
 public void asset84() throws Exception { form.open(); form.select("Status","Retired"); StepLogger.pass("Select status Retired","Status selected","Assertions passed"); }
 @Test(priority=85) @TestCaseInfo(id="ASSET_85",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select status Spare In Chassis",preconditions="Authenticated test environment",expectedResult="Status selected")
 public void asset85() throws Exception { form.open(); form.select("Status","Spare In Chassis"); StepLogger.pass("Select status Spare In Chassis","Status selected","Assertions passed"); }
 @Test(priority=86) @TestCaseInfo(id="ASSET_86",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select status In Use",preconditions="Authenticated test environment",expectedResult="Status selected")
 public void asset86() throws Exception { form.open(); form.select("Status","In Use"); StepLogger.pass("Select status In Use","Status selected","Assertions passed"); }
 @Test(priority=87) @TestCaseInfo(id="ASSET_87",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select status Commissioned",preconditions="Authenticated test environment",expectedResult="Status selected")
 public void asset87() throws Exception { form.open(); form.select("Status","Commissioned"); StepLogger.pass("Select status Commissioned","Status selected","Assertions passed"); }
 @Test(priority=88) @TestCaseInfo(id="ASSET_88",module="Asset List",type=TestType.FUNCTIONAL,scenario="Search Category using Electrical",preconditions="Authenticated test environment",expectedResult="Expected option displayed")
 public void asset88() throws Exception { form.open(); form.dropdown("Category"); form.search("Electrical"); assertThat(form.menu().getByRole(AriaRole.BUTTON,new Locator.GetByRoleOptions().setName("Electrical").setExact(true))).isVisible(); StepLogger.pass("Search Category using Electrical","Expected option displayed","Assertions passed"); }
 @Test(priority=89) @TestCaseInfo(id="ASSET_89",module="Asset List",type=TestType.FUNCTIONAL,scenario="Search Category using ELECTRICAL",preconditions="Authenticated test environment",expectedResult="Expected option displayed")
 public void asset89() throws Exception { form.open(); form.dropdown("Category"); form.search("ELECTRICAL"); assertThat(form.menu().getByRole(AriaRole.BUTTON,new Locator.GetByRoleOptions().setName("Electrical").setExact(true))).isVisible(); StepLogger.pass("Search Category using ELECTRICAL","Expected option displayed","Assertions passed"); }
 @Test(priority=90) @TestCaseInfo(id="ASSET_90",module="Asset List",type=TestType.FUNCTIONAL,scenario="Search Category using electrical",preconditions="Authenticated test environment",expectedResult="Expected option displayed")
 public void asset90() throws Exception { form.open(); form.dropdown("Category"); form.search("electrical"); assertThat(form.menu().getByRole(AriaRole.BUTTON,new Locator.GetByRoleOptions().setName("Electrical").setExact(true))).isVisible(); StepLogger.pass("Search Category using electrical","Expected option displayed","Assertions passed"); }
 @Test(priority=91) @TestCaseInfo(id="ASSET_91",module="Asset List",type=TestType.FUNCTIONAL,scenario="Search Category using Ele",preconditions="Authenticated test environment",expectedResult="Expected option displayed")
 public void asset91() throws Exception { form.open(); form.dropdown("Category"); form.search("Ele"); assertThat(form.menu().getByRole(AriaRole.BUTTON,new Locator.GetByRoleOptions().setName("Electrical").setExact(true))).isVisible(); StepLogger.pass("Search Category using Ele","Expected option displayed","Assertions passed"); }
 @Test(priority=92) @TestCaseInfo(id="ASSET_92",module="Asset List",type=TestType.FUNCTIONAL,scenario="Search Status using Active",preconditions="Authenticated test environment",expectedResult="Expected option displayed")
 public void asset92() throws Exception { form.open(); form.dropdown("Status"); form.search("Active"); assertThat(form.menu().getByRole(AriaRole.BUTTON,new Locator.GetByRoleOptions().setName("Active").setExact(true))).isVisible(); StepLogger.pass("Search Status using Active","Expected option displayed","Assertions passed"); }
 @Test(priority=93) @TestCaseInfo(id="ASSET_93",module="Asset List",type=TestType.FUNCTIONAL,scenario="Search Status using ACTIVE",preconditions="Authenticated test environment",expectedResult="Expected option displayed")
 public void asset93() throws Exception { form.open(); form.dropdown("Status"); form.search("ACTIVE"); assertThat(form.menu().getByRole(AriaRole.BUTTON,new Locator.GetByRoleOptions().setName("Active").setExact(true))).isVisible(); StepLogger.pass("Search Status using ACTIVE","Expected option displayed","Assertions passed"); }
 @Test(priority=94) @TestCaseInfo(id="ASSET_94",module="Asset List",type=TestType.FUNCTIONAL,scenario="Search Status using active",preconditions="Authenticated test environment",expectedResult="Expected option displayed")
 public void asset94() throws Exception { form.open(); form.dropdown("Status"); form.search("active"); assertThat(form.menu().getByRole(AriaRole.BUTTON,new Locator.GetByRoleOptions().setName("Active").setExact(true))).isVisible(); StepLogger.pass("Search Status using active","Expected option displayed","Assertions passed"); }
 @Test(priority=95) @TestCaseInfo(id="ASSET_95",module="Asset List",type=TestType.FUNCTIONAL,scenario="Search Status using Act",preconditions="Authenticated test environment",expectedResult="Expected option displayed")
 public void asset95() throws Exception { form.open(); form.dropdown("Status"); form.search("Act"); assertThat(form.menu().getByRole(AriaRole.BUTTON,new Locator.GetByRoleOptions().setName("Active").setExact(true))).isVisible(); StepLogger.pass("Search Status using Act","Expected option displayed","Assertions passed"); }
 @Test(priority=96) @TestCaseInfo(id="ASSET_96",module="Asset List",type=TestType.FUNCTIONAL,scenario="Search Sub Category using Server",preconditions="Authenticated test environment",expectedResult="Expected option displayed")
 public void asset96() throws Exception { form.open(); form.select("Category","IT"); form.dropdown("Sub Category"); form.search("Server"); assertThat(form.menu().getByRole(AriaRole.BUTTON,new Locator.GetByRoleOptions().setName("Server").setExact(true))).isVisible(); StepLogger.pass("Search Sub Category using Server","Expected option displayed","Assertions passed"); }
 @Test(priority=97) @TestCaseInfo(id="ASSET_97",module="Asset List",type=TestType.FUNCTIONAL,scenario="Search Sub Category using SERVER",preconditions="Authenticated test environment",expectedResult="Expected option displayed")
 public void asset97() throws Exception { form.open(); form.select("Category","IT"); form.dropdown("Sub Category"); form.search("SERVER"); assertThat(form.menu().getByRole(AriaRole.BUTTON,new Locator.GetByRoleOptions().setName("Server").setExact(true))).isVisible(); StepLogger.pass("Search Sub Category using SERVER","Expected option displayed","Assertions passed"); }
 @Test(priority=98) @TestCaseInfo(id="ASSET_98",module="Asset List",type=TestType.FUNCTIONAL,scenario="Search Sub Category using server",preconditions="Authenticated test environment",expectedResult="Expected option displayed")
 public void asset98() throws Exception { form.open(); form.select("Category","IT"); form.dropdown("Sub Category"); form.search("server"); assertThat(form.menu().getByRole(AriaRole.BUTTON,new Locator.GetByRoleOptions().setName("Server").setExact(true))).isVisible(); StepLogger.pass("Search Sub Category using server","Expected option displayed","Assertions passed"); }
 @Test(priority=99) @TestCaseInfo(id="ASSET_99",module="Asset List",type=TestType.FUNCTIONAL,scenario="Search Sub Category using Ser",preconditions="Authenticated test environment",expectedResult="Expected option displayed")
 public void asset99() throws Exception { form.open(); form.select("Category","IT"); form.dropdown("Sub Category"); form.search("Ser"); assertThat(form.menu().getByRole(AriaRole.BUTTON,new Locator.GetByRoleOptions().setName("Server").setExact(true))).isVisible(); StepLogger.pass("Search Sub Category using Ser","Expected option displayed","Assertions passed"); }
 @Test(priority=100) @TestCaseInfo(id="ASSET_100",module="Asset List",type=TestType.FUNCTIONAL,scenario="Select existing location",preconditions="Authenticated test environment",expectedResult="Existing location selectable")
 public void asset100() throws Exception { form.open(); form.selectFirstLocation(); StepLogger.pass("Select existing location","Existing location selectable","Assertions passed"); }

 @Test(priority=101)
 @TestCaseInfo(
     id="ASSET_101",
     module="Asset List",
     type=TestType.FUNCTIONAL,
     scenario="Additional Details expand and collapse",
     preconditions="Authenticated test environment",
     expectedResult="Accordion expands and collapses correctly"
 )
 public void asset101() throws Exception {

     form.open();

     Locator header = form.modal()
         .locator(".cygnet-form-group-header")
         .filter(new Locator.FilterOptions()
             .setHasText("Additional Details (Optional)"));

     Locator chevron = header.locator(
         ".cygnet-form-group-chevron"
     );

     Locator track = form.input("bimId").locator(
         "xpath=ancestor::div[contains(concat(' ', normalize-space(@class), ' '), ' cygnet-form-group-content-track ')][1]"
     );

     // Verify initial collapsed state
     assertThat(chevron).hasClass(
         java.util.regex.Pattern.compile(".*down.*")
     );

     assertThat(track).isHidden();

     StepLogger.pass(
         "Verify initial accordion state",
         "Additional Details should be collapsed",
         "Chevron down and container collapsed"
     );

     // Expand Additional Details
     header.click();

     assertThat(chevron).hasClass(
         java.util.regex.Pattern.compile(".*up.*")
     );

     assertThat(track).isVisible();
     assertThat(form.input("bimId")).isVisible();

     StepLogger.pass(
         "Expand Additional Details",
         "Optional fields should be displayed",
         "Chevron up and content container visible"
     );

     // Collapse Additional Details
     header.click();

     assertThat(chevron).hasClass(
         java.util.regex.Pattern.compile(".*down.*")
     );

     assertThat(track).isHidden();

     StepLogger.pass(
         "Collapse Additional Details",
         "Optional fields should be visually collapsed",
         "Chevron down and content container has zero height"
     );
 }

 @Test(priority=102) @TestCaseInfo(id="ASSET_102",module="Asset List",type=TestType.FUNCTIONAL,scenario="Reset populated fields",preconditions="Authenticated test environment",expectedResult="Name and serial cleared")
 public void asset102() throws Exception { form.open(); form.input("name").fill(unique()); form.input("serialNo").fill(unique()); form.button("Reset").click(); assertThat(form.input("name")).hasValue(""); assertThat(form.input("serialNo")).hasValue(""); StepLogger.pass("Reset populated fields","Name and serial cleared","Assertions passed"); }
 @Test(priority=103) @TestCaseInfo(id="ASSET_103",module="Asset List",type=TestType.FUNCTIONAL,scenario="Cancel populated form",preconditions="Authenticated test environment",expectedResult="Form closes")
 public void asset103() throws Exception { form.open(); form.input("name").fill(unique()); form.cancel(); StepLogger.pass("Cancel populated form","Form closes","Assertions passed"); }
 @Test(priority=104) @TestCaseInfo(id="ASSET_104",module="Asset List",type=TestType.POSITIVE,scenario="Create valid asset",preconditions="Authenticated test environment",expectedResult="Created asset visible in inventory")
 public void asset104() throws Exception { create(); StepLogger.pass("Create valid asset","Created asset visible in inventory","Assertions passed"); }
 @Test(priority=105) @TestCaseInfo(id="ASSET_105",module="Asset List",type=TestType.NEGATIVE,scenario="Reject duplicate serial number",preconditions="Authenticated test environment",expectedResult="Duplicate serial number rejected")
 public void asset105() throws Exception {
     mutation();

     String firstName = unique();
     String secondName = unique();
     String serial = unique();

     System.out.println("[TEST DATA] First name: " + firstName);
     System.out.println("[TEST DATA] Second name: " + secondName);
     System.out.println("[TEST DATA] Serial number: " + serial);

     form.open();
     form.fill(31, firstName, serial);
     form.button("Save").click();
     assertThat(form.modal()).isHidden();

     search(firstName);
     assertThat(page.locator(".cygnet-table-body-scroll")
         .getByText(firstName,
             new Locator.GetByTextOptions().setExact(true)))
         .isVisible();

     StepLogger.pass(
         "Create initial asset",
         "Asset with unique serial number should be created",
         firstName + " | " + serial
     );

     form.open();
     form.fill(31, secondName, serial);
     form.button("Save").click();

     assertThat(form.modal()).isVisible();

     Locator error = page.locator(".Toastify__toast--error");

     assertThat(error).containsText(
         java.util.regex.Pattern.compile(
             "duplicate|already exists|already in use|unique",
             java.util.regex.Pattern.CASE_INSENSITIVE
         )
     );

     StepLogger.pass(
         "Reject duplicate serial number",
         "Duplicate serial number should be rejected",
         error.innerText()
     );

 }
 @Test(priority=106) @TestCaseInfo(id="ASSET_106",module="Asset List",type=TestType.POSITIVE,scenario="Search created asset",preconditions="Authenticated test environment",expectedResult="Created name found")
 public void asset106() throws Exception { String name=create(); search(name); assertThat(page.locator(".cygnet-table-body-scroll").getByText(name,new Locator.GetByTextOptions().setExact(true))).isVisible(); StepLogger.pass("Search created asset","Created name found","Assertions passed"); }
 @Test(priority=107) @TestCaseInfo(id="ASSET_107",module="Asset List",type=TestType.NEGATIVE,scenario="Search nonexistent asset",preconditions="Authenticated test environment",expectedResult="Empty results displayed")
 public void asset107() throws Exception { search(unique()); assertThat(page.locator(".no-data")).isVisible(); StepLogger.pass("Search nonexistent asset","Empty results displayed","Assertions passed"); }
 @Test(priority=108) @TestCaseInfo(id="ASSET_108",module="Asset List",type=TestType.FUNCTIONAL,scenario="Clear search",preconditions="Authenticated test environment",expectedResult="Search value cleared")
 public void asset108() throws Exception { search(unique()); search(""); assertThat(asset.searchInput()).hasValue(""); StepLogger.pass("Clear search","Search value cleared","Assertions passed"); }
 @Test(priority=109) @TestCaseInfo(id="ASSET_109",module="Asset List",type=TestType.UI,scenario="Upload CSV control",preconditions="Authenticated test environment",expectedResult="Upload input attached and button visible")
 public void asset109() throws Exception { assertThat(page.locator("button[name=uploadAsset]")).isVisible(); assertThat(page.locator("input.assetList-upload")).isAttached(); StepLogger.pass("Upload CSV control","Upload input attached and button visible","Assertions passed"); }
 @Test(priority=110) @TestCaseInfo(id="ASSET_110",module="Asset List",type=TestType.FUNCTIONAL,scenario="Bulk Update opens",preconditions="Authenticated test environment",expectedResult="Bulk Update dialog visible")
 public void asset110() throws Exception { page.locator("button[name=bulkUpdate]").click(); assertThat(page.locator(".cygnet-modal-content")).isVisible(); StepLogger.pass("Bulk Update opens","Bulk Update dialog visible","Assertions passed"); }
 @Test(priority=111) @TestCaseInfo(id="ASSET_111",module="Asset List",type=TestType.POSITIVE,scenario="Download Electrical template",preconditions="Authenticated test environment",expectedResult="Nonempty downloaded file")
 public void asset111() throws Exception { downloadTemplate("Electrical"); StepLogger.pass("Download Electrical template","Nonempty downloaded file","Assertions passed"); }
 @Test(priority=112) @TestCaseInfo(id="ASSET_112",module="Asset List",type=TestType.POSITIVE,scenario="Download Civil template",preconditions="Authenticated test environment",expectedResult="Nonempty downloaded file")
 public void asset112() throws Exception { downloadTemplate("Civil"); StepLogger.pass("Download Civil template","Nonempty downloaded file","Assertions passed"); }
 @Test(priority=113) @TestCaseInfo(id="ASSET_113",module="Asset List",type=TestType.POSITIVE,scenario="Download Mechanical template",preconditions="Authenticated test environment",expectedResult="Nonempty downloaded file")
 public void asset113() throws Exception { downloadTemplate("Mechanical"); StepLogger.pass("Download Mechanical template","Nonempty downloaded file","Assertions passed"); }
 @Test(priority=114) @TestCaseInfo(id="ASSET_114",module="Asset List",type=TestType.POSITIVE,scenario="Download Fire & Life Safety template",preconditions="Authenticated test environment",expectedResult="Nonempty downloaded file")
 public void asset114() throws Exception { downloadTemplate("Fire & Life Safety"); StepLogger.pass("Download Fire & Life Safety template","Nonempty downloaded file","Assertions passed"); }
 @Test(priority=115) @TestCaseInfo(id="ASSET_115",module="Asset List",type=TestType.POSITIVE,scenario="Download Security template",preconditions="Authenticated test environment",expectedResult="Nonempty downloaded file")
 public void asset115() throws Exception { downloadTemplate("Security"); StepLogger.pass("Download Security template","Nonempty downloaded file","Assertions passed"); }
 @Test(priority=116) @TestCaseInfo(id="ASSET_116",module="Asset List",type=TestType.POSITIVE,scenario="Download Plumbing template",preconditions="Authenticated test environment",expectedResult="Nonempty downloaded file")
 public void asset116() throws Exception { downloadTemplate("Plumbing"); StepLogger.pass("Download Plumbing template","Nonempty downloaded file","Assertions passed"); }
 @Test(priority=117) @TestCaseInfo(id="ASSET_117",module="Asset List",type=TestType.POSITIVE,scenario="Download IT template",preconditions="Authenticated test environment",expectedResult="Nonempty downloaded file")
 public void asset117() throws Exception { downloadTemplate("IT"); StepLogger.pass("Download IT template","Nonempty downloaded file","Assertions passed"); }
 @Test(priority=118) @TestCaseInfo(id="ASSET_118",module="Asset List",type=TestType.POSITIVE,scenario="Download Network Device template",preconditions="Authenticated test environment",expectedResult="Nonempty downloaded file")
 public void asset118() throws Exception { downloadTemplate("Network Device"); StepLogger.pass("Download Network Device template","Nonempty downloaded file","Assertions passed"); }
 @Test(priority=119) @TestCaseInfo(id="ASSET_119",module="Asset List",type=TestType.POSITIVE,scenario="Download Passive Infrastructure template",preconditions="Authenticated test environment",expectedResult="Nonempty downloaded file")
 public void asset119() throws Exception { downloadTemplate("Passive Infrastructure"); StepLogger.pass("Download Passive Infrastructure template","Nonempty downloaded file","Assertions passed"); }
 @Test(priority=120) @TestCaseInfo(id="ASSET_120",module="Asset List",type=TestType.FUNCTIONAL,scenario="Refresh inventory",preconditions="Authenticated test environment",expectedResult="Inventory remains visible")
 public void asset120() throws Exception { page.locator("button[title=Reload]").click(); assertThat(asset.heading()).isVisible(); assertThat(asset.tableContainer()).isVisible(); StepLogger.pass("Refresh inventory","Inventory remains visible","Assertions passed"); }
 @Test(priority=121) @TestCaseInfo(id="ASSET_121",module="Asset List",type=TestType.FUNCTIONAL,scenario="Toggle Name column",preconditions="Authenticated test environment",expectedResult="Column hides, shows and restores")
 public void asset121() throws Exception { asset.verifyColumnToggle("Name"); StepLogger.pass("Toggle Name column","Column hides, shows and restores","Assertions passed"); }
 @Test(priority=122) @TestCaseInfo(id="ASSET_122",module="Asset List",type=TestType.FUNCTIONAL,scenario="Toggle Category column",preconditions="Authenticated test environment",expectedResult="Column hides, shows and restores")
 public void asset122() throws Exception { asset.verifyColumnToggle("Category"); StepLogger.pass("Toggle Category column","Column hides, shows and restores","Assertions passed"); }
 @Test(priority=123) @TestCaseInfo(id="ASSET_123",module="Asset List",type=TestType.FUNCTIONAL,scenario="Toggle Status column",preconditions="Authenticated test environment",expectedResult="Column hides, shows and restores")
 public void asset123() throws Exception { asset.verifyColumnToggle("Status"); StepLogger.pass("Toggle Status column","Column hides, shows and restores","Assertions passed"); }
 @Test(priority=124) @TestCaseInfo(id="ASSET_124",module="Asset List",type=TestType.FUNCTIONAL,scenario="Toggle Location column",preconditions="Authenticated test environment",expectedResult="Column hides, shows and restores")
 public void asset124() throws Exception { asset.verifyColumnToggle("Location"); StepLogger.pass("Toggle Location column","Column hides, shows and restores","Assertions passed"); }
 @Test(priority=125) @TestCaseInfo(id="ASSET_125",module="Asset List",type=TestType.FUNCTIONAL,scenario="Toggle Serial No column",preconditions="Authenticated test environment",expectedResult="Column hides, shows and restores")
 public void asset125() throws Exception { asset.verifyColumnToggle("Serial No"); StepLogger.pass("Toggle Serial No column","Column hides, shows and restores","Assertions passed"); }
 @Test(priority=126) @TestCaseInfo(id="ASSET_126",module="Asset List",type=TestType.FUNCTIONAL,scenario="Toggle Manufacturer column",preconditions="Authenticated test environment",expectedResult="Column hides, shows and restores")
 public void asset126() throws Exception { asset.verifyColumnToggle("Manufacturer"); StepLogger.pass("Toggle Manufacturer column","Column hides, shows and restores","Assertions passed"); }
 @Test(priority=127) @TestCaseInfo(id="ASSET_127",module="Asset List",type=TestType.FUNCTIONAL,scenario="Toggle Model column",preconditions="Authenticated test environment",expectedResult="Column hides, shows and restores")
 public void asset127() throws Exception { asset.verifyColumnToggle("Model"); StepLogger.pass("Toggle Model column","Column hides, shows and restores","Assertions passed"); }
 @Test(priority=128) @TestCaseInfo(id="ASSET_128",module="Asset List",type=TestType.FUNCTIONAL,scenario="Toggle Actions column",preconditions="Authenticated test environment",expectedResult="Column hides, shows and restores")
 public void asset128() throws Exception { asset.verifyColumnToggle("Actions"); StepLogger.pass("Toggle Actions column","Column hides, shows and restores","Assertions passed"); }
 @Test(priority=129) @TestCaseInfo(id="ASSET_129",module="Asset List",type=TestType.POSITIVE,scenario="Export PDF",preconditions="Authenticated test environment",expectedResult="Nonempty downloadable file")
 public void asset129() throws Exception { page.locator("button[title=Export]").click(); validateDownload(page.waitForDownload(()->page.getByText("PDF",new Page.GetByTextOptions().setExact(true)).click())); StepLogger.pass("Export PDF","Nonempty downloadable file","Assertions passed"); }
 @Test(priority=130) @TestCaseInfo(id="ASSET_130",module="Asset List",type=TestType.POSITIVE,scenario="Export XLS",preconditions="Authenticated test environment",expectedResult="Nonempty downloadable file")
 public void asset130() throws Exception { page.locator("button[title=Export]").click(); validateDownload(page.waitForDownload(()->page.getByText("XLS",new Page.GetByTextOptions().setExact(true)).click())); StepLogger.pass("Export XLS","Nonempty downloadable file","Assertions passed"); }
 @Test(priority=131) @TestCaseInfo(id="ASSET_131",module="Asset List",type=TestType.POSITIVE,scenario="Export CSV",preconditions="Authenticated test environment",expectedResult="Nonempty downloadable file")
 public void asset131() throws Exception { page.locator("button[title=Export]").click(); validateDownload(page.waitForDownload(()->page.getByText("CSV",new Page.GetByTextOptions().setExact(true)).click())); StepLogger.pass("Export CSV","Nonempty downloadable file","Assertions passed"); }
}
