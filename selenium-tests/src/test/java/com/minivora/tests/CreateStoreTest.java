package com.minivora.tests;

import com.minivora.pages.CreateStorePage;
import com.minivora.pages.DashboardPage;
import com.minivora.pages.StorefrontPage;
import com.minivora.utils.DriverManager;
import com.minivora.utils.Log;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Port of e2e/owner-create-store.spec.ts (Playwright) to Selenium + Java.
 * Owner creates a store in one step and lands in its dashboard. FR-ONB-01, FR-ONB-02, FR-ONB-03, FR-ONB-06
 */
public class CreateStoreTest extends BaseTest {

    @Test(description = "FR-ONB-03 owner creates a store and reaches its dashboard")
    public void ownerCreatesStoreAndReachesDashboard() {
        // A unique address every run, e.g. "e2emh3k2x1", so the test never collides with itself.
        String name = "e2e" + Long.toString(System.currentTimeMillis(), 36);

        CreateStorePage signup = new CreateStorePage(driver).open();
        signup.enterStoreName("E2E " + name);
        Assert.assertTrue(signup.addressStatusShows("Available"),
                "The address suggested from the store name should be available");

        // A taken address offers suggestions.
        signup.enterAddress("demo");
        Assert.assertTrue(signup.addressStatusShows("Taken"), "'demo' is a seeded store, so it should be taken");
        signup.enterAddress(name);
        Assert.assertTrue(signup.addressStatusShows("Available"), "A fresh address should be available");

        signup.enterEmail(name + "@example.com");
        signup.enterPassword("secret-pass-1");

        long started = System.currentTimeMillis();
        DashboardPage dashboard = signup.submit().waitUntilLoaded();
        long elapsedMs = System.currentTimeMillis() - started;
        Log.info("Store created in " + elapsedMs + " ms");
        Assert.assertTrue(elapsedMs < 60_000, "Creating a store should take under 60 s, took " + elapsedMs + " ms");

        // The dashboard has changed since the Playwright spec was written: it now greets the owner
        // ("Good morning, …") and shows a "Store setup" card instead of "Welcome to …" / "Setup checklist".
        Assert.assertTrue(dashboard.greeting().matches("Good (morning|afternoon|evening), .*"),
                "Unexpected greeting: " + dashboard.greeting());
        Assert.assertTrue(dashboard.isSetupCardShown(), "The 'Store setup' card should be on the dashboard");

        // Shoppers see "opening soon" until the store is published. A second, separate browser
        // plays the shopper, so it does not share the owner's login cookies.
        WebDriver shopperBrowser = DriverManager.createChrome();
        try {
            StorefrontPage storefront = new StorefrontPage(shopperBrowser).open(name);
            Assert.assertTrue(storefront.isOpeningSoon(), "An unpublished store should show 'Opening soon'");
        } finally {
            DriverManager.quit(shopperBrowser);
        }
    }
}
