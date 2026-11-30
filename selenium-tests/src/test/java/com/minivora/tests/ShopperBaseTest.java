package com.minivora.tests;

import com.minivora.pages.CartPage;
import com.minivora.pages.ProductPage;
import com.minivora.pages.ShopPage;

/** For tests that shop on the demo store: a helper to fill the cart the way a shopper would. */
public abstract class ShopperBaseTest extends BaseTest {

    /** Opens the shop, adds each product once, and ends on the cart page. */
    protected CartPage addToCart(String... productNames) {
        ProductPage product = null;
        for (String name : productNames) {
            product = new ShopPage(driver).openShop().openProduct(name).addToCart();
        }
        return product == null ? new CartPage(driver).open() : product.goToCart();
    }
}
