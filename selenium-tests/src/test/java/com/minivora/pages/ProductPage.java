package com.minivora.pages;

import com.minivora.utils.Config;
import com.minivora.utils.Log;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** One product's page, e.g. /en/products/5, with the "Add to cart" button. */
public class ProductPage extends BasePage {

    private static final By TITLE = By.cssSelector("h1.mv-h2");
    private static final By PRICE = By.cssSelector("[data-price]");
    private static final By ADD_TO_CART = By.cssSelector("form[data-product-form] button[type='submit']");
    // The little number on the cart icon in the header.
    private static final By CART_COUNT = By.cssSelector("[data-cart-count]");

    public ProductPage(WebDriver driver) {
        super(driver);
    }

    public ProductPage waitUntilLoaded() {
        visible(ADD_TO_CART);
        return this;
    }

    public String name() {
        return visible(TITLE).getText().trim();
    }

    public String price() {
        return visible(PRICE).getText().trim();
    }

    /**
     * Clicks "Add to cart". The page does not reload: JavaScript sends the request and then
     * updates the header count, so the test waits for that number to change.
     */
    public ProductPage addToCart() {
        int before = cartCount();
        click(ADD_TO_CART);
        wait.until(d -> cartCount() > before);
        Log.info("Added '" + name() + "' to the cart (cart count " + cartCount() + ")");
        return this;
    }

    /** The header's cart count. Read from textContent because the badge is hidden while it is 0. */
    public int cartCount() {
        String text = driver.findElement(CART_COUNT).getAttribute("textContent").trim();
        return text.isEmpty() ? 0 : Integer.parseInt(text);
    }

    public CartPage goToCart() {
        driver.get(Config.storeUrl(Config.storeSubdomain()) + "/en/cart");
        return new CartPage(driver).waitUntilLoaded();
    }
}
