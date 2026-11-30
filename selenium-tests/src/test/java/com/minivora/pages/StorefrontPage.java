package com.minivora.pages;

import com.minivora.utils.Config;
import com.minivora.utils.Log;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** A store's public website, e.g. http://demo.localhost:8000/en, as a shopper sees it. */
public class StorefrontPage extends BasePage {

    private static final By OPENING_SOON = By.xpath("//*[normalize-space()='Opening soon']");

    public StorefrontPage(WebDriver driver) {
        super(driver);
    }

    public StorefrontPage open(String subdomain) {
        driver.get(Config.storeUrl(subdomain) + "/en");
        Log.info("Opened storefront " + currentUrl());
        return this;
    }

    /** Unpublished stores show an "Opening soon" page instead of products. */
    public boolean isOpeningSoon() {
        return isShown(OPENING_SOON);
    }
}
