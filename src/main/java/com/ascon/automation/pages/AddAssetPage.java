package com.ascon.automation.pages;
import com.microsoft.playwright.*;
import com.microsoft.playwright.options.AriaRole;
import java.util.*;
import java.util.regex.Pattern;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
public class AddAssetPage {
 private final Page page;
 public AddAssetPage(Page page){this.page=page;}
 public Locator modal(){return page.locator(".cygnet-modal-content").filter(new Locator.FilterOptions().setHasText("Add Asset"));}
 public Locator input(String name){return modal().locator("input[name='"+name+"']");}
 public Locator button(String name){return modal().getByRole(AriaRole.BUTTON,new Locator.GetByRoleOptions().setName(name).setExact(true));}
 public Locator trigger(String label){return modal().locator(".dd-root").filter(new Locator.FilterOptions().setHas(page.locator(".dd-label").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^"+label+"\\s*\\*?$"))))).locator(".dd-trigger");}
 public Locator menu(){return page.locator(".dd-menu-open");}
 public void open(){page.locator("button[name=addAsset]").click();assertThat(modal()).isVisible();}
 public void cancel(){if(modal().isVisible()){button("Cancel").click();assertThat(modal()).isHidden();}}
 public void dropdown(String label){trigger(label).click();assertThat(menu()).isVisible();}
 public List<String> options(){return menu().locator(".dd-option").allInnerTexts();}
 public void search(String text){menu().locator(".dd-search").fill(text);}

 public void select(String label, String value) {
     dropdown(label);

     Locator option = menu().locator(".dd-option")
         .filter(new Locator.FilterOptions()
             .setHasText(Pattern.compile(
                 "^\\s*" + escapeRegex(value) + "\\s*$"
             )));

     if (!option.first().isVisible()) {
         search(value);
     }

     assertThat(option).hasCount(1);
     option.click();

     assertThat(trigger(label)).containsText(value);

     System.out.println("[ACTUAL] " + label
         + " selected: " + value);
 }

 private String escapeRegex(String value) {
     return value.replaceAll(
         "([\\\\.\\^$|?*+()\\[\\]{}])", "\\\\$1"
     );
 }

 public String selectFirstLocation() {
     dropdown("Location");

     Locator available = menu().locator(".dd-option");

     assertThat(available.first()).isVisible();

     List<String> locations = available.allInnerTexts();

     System.out.println("[ACTUAL] Available locations: "
         + locations);

     String selected = available.first().innerText().trim();

     available.first().click();

     assertThat(trigger("Location")).containsText(selected);

     System.out.println("[PASS] Location selected: "
         + selected);

     return selected;
 }

 public void closeDropdown(String label){if(menu().isVisible())trigger(label).click();}
 public String firstLocation(){dropdown("Location");try{List<String> values=options();if(values.isEmpty())throw new org.testng.SkipException("No existing location available");return values.get(0);}finally{closeDropdown("Location");}}
 public void fill(int mask,String name,String serial){if((mask&1)!=0)input("name").fill(name);if((mask&2)!=0)select("Category","IT");if((mask&4)!=0)input("serialNo").fill(serial);if((mask&8)!=0)select("Status","Active");if((mask&16)!=0)selectFirstLocation();}
}
