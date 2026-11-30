package com.minivora.tests;

import com.minivora.pages.ShopPage;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** Requirement 2: product search and filter, on the seeded "demo" store. */
public class ProductSearchTest extends BaseTest {

    @Test(description = "Searching by name finds the matching product")
    public void searchFindsMatchingProduct() {
        ShopPage shop = new ShopPage(driver).openSearch().searchFor("mug");

        List<String> names = shop.productNames();
        Assert.assertFalse(names.isEmpty(), "Search for 'mug' should find something");
        Assert.assertTrue(names.contains("Clay mug"), "Results should include 'Clay mug': " + names);
        for (String name : names) {
            Assert.assertTrue(name.toLowerCase().contains("mug"), "Unrelated product in results: " + name);
        }
        Assert.assertEquals(shop.resultCount(), names.size(), "The product counter should match the cards shown");
    }

    @Test(description = "Searching for something that does not exist shows 'No products match.'")
    public void searchWithNoMatchShowsEmptyMessage() {
        ShopPage shop = new ShopPage(driver).openSearch().searchFor("zzz-no-such-product");

        Assert.assertTrue(shop.isNoResultsMessageShown(), "Expected the 'No products match.' message");
        Assert.assertEquals(shop.resultCount(), 0);
    }

    @DataProvider(name = "priceRanges")
    public Object[][] priceRanges() {
        // {min EGP, max EGP}; null means "leave the field empty".
        return new Object[][] {
            {null, 300},
            {200, 700},
        };
    }

    @Test(dataProvider = "priceRanges", description = "The price filter shows only products inside the range")
    public void priceFilterShowsOnlyProductsInRange(Integer min, Integer max) {
        ShopPage shop = new ShopPage(driver).openShop();
        int allProducts = shop.resultCount();

        if (min != null) {
            shop.setMinPrice(min);
        }
        shop.setMaxPrice(max).applyFilters();

        List<BigDecimal> prices = shop.productPrices();
        Assert.assertFalse(prices.isEmpty(), "Some products should be in the range " + min + "–" + max);
        Assert.assertTrue(prices.size() < allProducts, "The filter should hide some of the " + allProducts + " products");
        for (BigDecimal price : prices) {
            if (min != null) {
                Assert.assertTrue(price.compareTo(BigDecimal.valueOf(min)) >= 0, price + " EGP is below the minimum " + min);
            }
            Assert.assertTrue(price.compareTo(BigDecimal.valueOf(max)) <= 0, price + " EGP is above the maximum " + max);
        }
    }

    @Test(description = "Sorting by 'Price: low to high' orders products from cheapest to most expensive")
    public void sortByPriceLowToHigh() {
        ShopPage shop = new ShopPage(driver).openShop().sortBy("Price: low to high");

        List<BigDecimal> prices = shop.productPrices();
        List<BigDecimal> sorted = new ArrayList<>(prices);
        Collections.sort(sorted);
        Assert.assertTrue(prices.size() > 1, "Need at least two products to check the order");
        Assert.assertEquals(prices, sorted, "Prices should be in ascending order");
    }
}
