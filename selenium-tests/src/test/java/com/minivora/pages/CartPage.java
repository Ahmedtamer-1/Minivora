package com.minivora.pages;

import com.minivora.utils.Config;
import com.minivora.utils.Log;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** The shopper's cart at /en/cart. */
public class CartPage extends BasePage {

    private static final By HEADING = By.xpath("//h1[normalize-space()='Your cart']");
    private static final By LINES = By.cssSelector("[data-cart-line]");
    private static final By LINE_NAME = By.cssSelector("p:first-child");
    private static final By LINE_QUANTITY = By.cssSelector(".mv-qty input");
    private static final By LINE_REMOVE = By.cssSelector("[data-line-remove]");
    private static final By SUBTOTAL = By.cssSelector(".mv-summary .mv-summary__row b");
    private static final By CHECKOUT = By.cssSelector(".mv-summary a[href$='/checkout']");
    private static final By EMPTY_MESSAGE = By.xpath("//p[normalize-space()='Your cart is empty.']");

    public CartPage(WebDriver driver) {
        super(driver);
    }

    public CartPage open() {
        driver.get(Config.storeUrl(Config.storeSubdomain()) + "/en/cart");
        return waitUntilLoaded();
    }

    public CartPage waitUntilLoaded() {
        visible(HEADING);
        return this;
    }

    public List<String> itemNames() {
        return driver.findElements(LINES).stream()
                .map(line -> line.findElement(LINE_NAME).getText().trim())
                .toList();
    }

    public int quantityOf(String name) {
        return Integer.parseInt(line(name).findElement(LINE_QUANTITY).getAttribute("value"));
    }

    /** Clicks "Remove" on that item. JavaScript deletes it and reloads the page, so we wait for the reload. */
    public CartPage remove(String name) {
        WebElement line = line(name);
        WebElement removeButton = line.findElement(LINE_REMOVE);
        scrollIntoView(removeButton);
        removeButton.click();
        wait.until(ExpectedConditions.stalenessOf(line));
        Log.info("Removed '" + name + "' from the cart");
        return waitUntilLoaded();
    }

    public String subtotal() {
        return visible(SUBTOTAL).getText().trim();
    }

    public boolean isEmptyMessageShown() {
        return isShown(EMPTY_MESSAGE);
    }

    public CheckoutPage proceedToCheckout() {
        click(CHECKOUT);
        Log.info("Clicked 'Checkout'");
        return new CheckoutPage(driver).waitUntilLoaded();
    }

    private WebElement line(String name) {
        visible(LINES);
        return driver.findElements(LINES).stream()
                .filter(l -> l.findElement(LINE_NAME).getText().trim().equals(name))
                .findFirst()
                .orElseThrow(() -> new AssertionError("'" + name + "' is not in the cart: " + itemNames()));
    }
}
