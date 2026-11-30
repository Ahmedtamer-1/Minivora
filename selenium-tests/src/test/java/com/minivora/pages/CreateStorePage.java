package com.minivora.pages;

import com.minivora.utils.Config;
import com.minivora.utils.Log;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** The landing page at "/", where a new owner creates an account and a store in one step. */
public class CreateStorePage extends BasePage {

    // Locators: where each element is. Ids are the most stable choice.
    private static final By STORE_NAME = By.id("store_name");
    private static final By ADDRESS = By.id("subdomain");
    private static final By ADDRESS_STATUS = By.id("subdomain-status");
    private static final By EMAIL = By.id("email");
    private static final By PASSWORD = By.id("password");
    private static final By SUBMIT = By.xpath("//button[@type='submit' and normalize-space()='Create my store']");

    public CreateStorePage(WebDriver driver) {
        super(driver);
    }

    public CreateStorePage open() {
        driver.get(Config.baseUrl() + "/locale/en"); // switch the site to English
        driver.get(Config.baseUrl() + "/");
        visible(STORE_NAME);
        Log.info("Opened the create-store page");
        return this;
    }

    public CreateStorePage enterStoreName(String name) {
        type(STORE_NAME, name);
        Log.info("Store name: " + name);
        return this;
    }

    public CreateStorePage enterAddress(String subdomain) {
        type(ADDRESS, subdomain);
        Log.info("Store address: " + subdomain);
        return this;
    }

    public CreateStorePage enterEmail(String email) {
        type(EMAIL, email);
        return this;
    }

    public CreateStorePage enterPassword(String password) {
        type(PASSWORD, password);
        return this;
    }

    /** The line under the address field reads "Available", "Taken. Try one of these:", etc. */
    public boolean addressStatusShows(String text) {
        return showsText(ADDRESS_STATUS, text);
    }

    /** Clicks "Create my store". The browser then moves to the new store's dashboard. */
    public DashboardPage submit() {
        click(SUBMIT);
        Log.info("Clicked 'Create my store'");
        return new DashboardPage(driver);
    }
}
