package com.minivora.pages;

import com.minivora.utils.Log;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** The owner's home page at /dashboard ("Good morning, …" plus the store setup card). */
public class DashboardPage extends BasePage {

    private static final By GREETING = By.tagName("h1");
    private static final By SETUP_CARD_TITLE = By.xpath("//h2[normalize-space()='Store setup']");

    public DashboardPage(WebDriver driver) {
        super(driver);
    }

    /** Waits until the browser has reached /dashboard and the greeting has rendered. */
    public DashboardPage waitUntilLoaded() {
        wait.until(ExpectedConditions.urlMatches("/dashboard(\\?.*)?$"));
        visible(GREETING);
        Log.info("Dashboard loaded: " + currentUrl());
        return this;
    }

    public String greeting() {
        return visible(GREETING).getText().trim();
    }

    public boolean isSetupCardShown() {
        return isShown(SETUP_CARD_TITLE);
    }
}
