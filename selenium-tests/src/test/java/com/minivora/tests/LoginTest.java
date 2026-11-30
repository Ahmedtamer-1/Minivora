package com.minivora.tests;

import com.minivora.pages.DashboardPage;
import com.minivora.pages.LoginPage;
import com.minivora.utils.Config;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * Requirement 1: valid and invalid login.
 * Minivora locks an account for 15 minutes after 5 wrong passwords. The invalid cases run first
 * (priority 1) and the valid login last (priority 2); a successful login resets the counter, so
 * re-running the suite never locks the seeded account.
 */
public class LoginTest extends BaseTest {

    @DataProvider(name = "invalidLogins")
    public Object[][] invalidLogins() {
        String unknownEmail = "nobody" + System.currentTimeMillis() + "@example.com";
        return new Object[][] {
            {"wrong password", Config.ownerEmail(), "not-the-password"},
            {"unknown email", unknownEmail, "whatever-123"},
        };
    }

    @Test(priority = 1, dataProvider = "invalidLogins", description = "Invalid login shows an error and stays on /login")
    public void invalidLoginIsRejected(String scenario, String email, String password) {
        LoginPage login = new LoginPage(driver).open().loginAs(email, password);

        Assert.assertTrue(login.errorShows("These credentials do not match our records."),
                scenario + ": the credentials error should be shown");
        Assert.assertTrue(login.currentUrl().endsWith("/login"), scenario + ": should stay on /login");
    }

    @Test(priority = 2, description = "Valid login opens the owner dashboard")
    public void validLoginOpensDashboard() {
        new LoginPage(driver).open().loginAs(Config.ownerEmail(), Config.ownerPassword());

        DashboardPage dashboard = new DashboardPage(driver).waitUntilLoaded();
        Assert.assertTrue(dashboard.greeting().startsWith("Good "), "Unexpected greeting: " + dashboard.greeting());
    }
}
