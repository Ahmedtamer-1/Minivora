package com.minivora.pages;

import com.minivora.utils.Log;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** The thank-you page after an order, e.g. /en/orders/1042/thank-you. */
public class OrderConfirmationPage extends BasePage {

    private static final By CONFIRMED_LABEL = By.xpath("//p[normalize-space()='Order Confirmed']");
    private static final By HEADING = By.tagName("h1");
    private static final By ORDER_NUMBER = By.xpath("//p[contains(normalize-space(),'Order number:')]/span");
    private static final By TOTAL = By.cssSelector("p.font-display.tabular");
    private static final By ITEM_NAMES = By.cssSelector("section[aria-labelledby='confirmed-items-heading'] li p.font-medium");
    private static final By COD_INSTRUCTIONS = By.xpath("//p[contains(normalize-space(),'in cash to pay the courier')]");

    public OrderConfirmationPage(WebDriver driver) {
        super(driver);
    }

    public OrderConfirmationPage waitUntilLoaded() {
        wait.until(ExpectedConditions.urlMatches("/orders/\\d+/thank-you$"));
        visible(HEADING);
        Log.info("Order confirmation loaded: " + currentUrl());
        return this;
    }

    public boolean isConfirmedLabelShown() {
        return isShown(CONFIRMED_LABEL);
    }

    public String heading() {
        return visible(HEADING).getText().trim();
    }

    /** E.g. "#1042". */
    public String orderNumber() {
        return visible(ORDER_NUMBER).getText().trim();
    }

    /** The order number in the address bar, e.g. "1042". */
    public String orderNumberInUrl() {
        return currentUrl().replaceAll(".*/orders/(\\d+)/thank-you$", "$1");
    }

    public String total() {
        return visible(TOTAL).getText().trim();
    }

    public List<String> itemNames() {
        return driver.findElements(ITEM_NAMES).stream().map(e -> e.getText().trim()).toList();
    }

    public String cashOnDeliveryInstructions() {
        return isShown(COD_INSTRUCTIONS) ? driver.findElement(COD_INSTRUCTIONS).getText().trim() : "";
    }
}
