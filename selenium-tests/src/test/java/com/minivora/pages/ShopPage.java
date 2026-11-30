package com.minivora.pages;

import com.minivora.utils.Config;
import com.minivora.utils.Log;
import java.math.BigDecimal;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

/** A store's product listing: /en/shop (filters, sort) and /en/search (search box). */
public class ShopPage extends BasePage {

    // The header has its own hidden search form too, so these stay inside the page heading.
    private static final By SEARCH_BOX = By.cssSelector(".mv-page-head form[role='search'] input[name='q']");
    private static final By SEARCH_BUTTON = By.cssSelector(".mv-page-head form[role='search'] button");
    private static final By MIN_PRICE = By.cssSelector("form.mv-filters input[name='min']");
    private static final By MAX_PRICE = By.cssSelector("form.mv-filters input[name='max']");
    private static final By IN_STOCK_ONLY = By.cssSelector("form.mv-filters input[name='availability']");
    private static final By APPLY_FILTERS = By.cssSelector("form.mv-filters button");
    private static final By SORT = By.id("sort");
    private static final By PRODUCT_CARDS = By.cssSelector(".mv-grid a.mv-card");
    private static final By CARD_TITLE = By.cssSelector(".mv-card__title");
    // The first price in a card; a sale card also has the old price in <s>.
    private static final By CARD_PRICE = By.cssSelector(".mv-card__price > span");
    private static final By RESULT_COUNT = By.cssSelector(".mv-toolbar > span");
    private static final By NO_RESULTS = By.xpath("//p[contains(@class,'mv-empty') and normalize-space()='No products match.']");

    public ShopPage(WebDriver driver) {
        super(driver);
    }

    public ShopPage openShop() {
        driver.get(Config.storeUrl(Config.storeSubdomain()) + "/en/shop");
        visible(RESULT_COUNT);
        Log.info("Opened the shop: " + currentUrl());
        return this;
    }

    public ShopPage openSearch() {
        driver.get(Config.storeUrl(Config.storeSubdomain()) + "/en/search");
        visible(SEARCH_BOX);
        Log.info("Opened the search page");
        return this;
    }

    public ShopPage searchFor(String term) {
        type(SEARCH_BOX, term);
        submitAndWaitForReload(SEARCH_BUTTON);
        Log.info("Searched for '" + term + "'");
        return this;
    }

    public ShopPage setMinPrice(int egp) {
        type(MIN_PRICE, String.valueOf(egp));
        return this;
    }

    public ShopPage setMaxPrice(int egp) {
        type(MAX_PRICE, String.valueOf(egp));
        return this;
    }

    public ShopPage tickInStockOnly() {
        WebElement box = visible(IN_STOCK_ONLY);
        if (!box.isSelected()) {
            box.click();
        }
        return this;
    }

    public ShopPage applyFilters() {
        submitAndWaitForReload(APPLY_FILTERS);
        Log.info("Applied filters: " + currentUrl());
        return this;
    }

    /** Picks a sort option by its visible text; the page reloads by itself when it changes. */
    public ShopPage sortBy(String optionText) {
        WebElement oldSelect = visible(SORT);
        new Select(oldSelect).selectByVisibleText(optionText);
        wait.until(ExpectedConditions.stalenessOf(oldSelect));
        visible(RESULT_COUNT);
        Log.info("Sorted by '" + optionText + "': " + currentUrl());
        return this;
    }

    public List<String> productNames() {
        return driver.findElements(PRODUCT_CARDS).stream()
                .map(card -> card.findElement(CARD_TITLE).getText().trim())
                .toList();
    }

    /** Card prices as numbers, e.g. "1,250.00 EGP" becomes 1250.00. */
    public List<BigDecimal> productPrices() {
        return driver.findElements(PRODUCT_CARDS).stream()
                .map(card -> parseEgp(card.findElement(CARD_PRICE).getText()))
                .toList();
    }

    /** The "N products" counter above the grid. */
    public int resultCount() {
        return Integer.parseInt(visible(RESULT_COUNT).getText().replaceAll("\\D+", ""));
    }

    public boolean isNoResultsMessageShown() {
        return isShown(NO_RESULTS);
    }

    /** Clicks the product card with this exact name. */
    public ProductPage openProduct(String name) {
        By card = By.xpath("//a[contains(@class,'mv-card')][.//h3[normalize-space()='" + name + "']]");
        click(card);
        Log.info("Opened product '" + name + "'");
        return new ProductPage(driver).waitUntilLoaded();
    }

    /** Clicks a button that submits a normal (non-JavaScript) form, then waits for the new page. */
    private void submitAndWaitForReload(By button) {
        WebElement oldPage = driver.findElement(By.tagName("html"));
        click(button);
        wait.until(ExpectedConditions.stalenessOf(oldPage));
        visible(RESULT_COUNT);
    }

    public static BigDecimal parseEgp(String text) {
        return new BigDecimal(text.replaceAll("[^0-9.]", ""));
    }
}
