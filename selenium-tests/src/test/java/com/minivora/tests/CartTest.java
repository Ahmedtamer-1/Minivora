package com.minivora.tests;

import com.minivora.pages.CartPage;
import com.minivora.pages.ProductPage;
import com.minivora.pages.ShopPage;
import java.util.List;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Requirement 3: add to cart and remove from cart. */
public class CartTest extends ShopperBaseTest {

    @Test(description = "Adding a product updates the cart count and puts it in the cart")
    public void addProductToCart() {
        ProductPage product = new ShopPage(driver).openShop().openProduct("Clay mug");
        Assert.assertEquals(product.cartCount(), 0, "A new shopper's cart should start empty");
        String price = product.price();

        product.addToCart();
        Assert.assertEquals(product.cartCount(), 1, "The header cart count should go up to 1");

        CartPage cart = product.goToCart();
        Assert.assertEquals(cart.itemNames(), List.of("Clay mug"));
        Assert.assertEquals(cart.quantityOf("Clay mug"), 1);
        Assert.assertEquals(cart.subtotal(), price, "Subtotal should equal the product's price");
    }

    @Test(description = "Removing products takes them out of the cart, and an empty cart says so")
    public void removeProductsFromCart() {
        CartPage cart = addToCart("Clay mug", "Cotton tote");
        Assert.assertEquals(cart.itemNames().size(), 2, "Both products should be in the cart: " + cart.itemNames());

        cart.remove("Clay mug");
        Assert.assertEquals(cart.itemNames(), List.of("Cotton tote"), "Only the tote should be left");

        cart.remove("Cotton tote");
        Assert.assertTrue(cart.itemNames().isEmpty(), "The cart should have no items");
        Assert.assertTrue(cart.isEmptyMessageShown(), "Expected 'Your cart is empty.'");
    }
}
