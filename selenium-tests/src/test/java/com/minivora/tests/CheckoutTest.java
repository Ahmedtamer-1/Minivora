package com.minivora.tests;

import com.minivora.pages.CheckoutPage;
import com.minivora.pages.OrderConfirmationPage;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Requirement 4: checkout flow (guest checkout, cash on delivery). */
public class CheckoutTest extends ShopperBaseTest {

    @Test(description = "Placing an order with missing details shows errors and stays on checkout")
    public void checkoutWithMissingDetailsShowsErrors() {
        CheckoutPage checkout = addToCart("Clay mug").proceedToCheckout();

        // Name and phone are required; leave them empty.
        checkout.chooseGovernorate("cairo")
                .enterAddress("12 Tahrir Street, Downtown")
                .placeOrderExpectingErrors();

        Assert.assertFalse(checkout.errorFor("name").isEmpty(), "A name error should be shown");
        Assert.assertFalse(checkout.errorFor("phone").isEmpty(), "A phone error should be shown");
        Assert.assertTrue(checkout.currentUrl().endsWith("/checkout"), "Should stay on the checkout page");
    }

    @Test(description = "A guest can check out with cash on delivery")
    public void guestCheckoutWithCashOnDelivery() {
        CheckoutPage checkout = addToCart("Cotton tote").proceedToCheckout();

        OrderConfirmationPage confirmation = checkout
                .enterName("Test Shopper")
                .enterPhone("01012345678")
                .enterEmail("shopper@example.com")
                .chooseGovernorate("giza")
                .enterAddress("5 Pyramids Road, Haram")
                .choosePaymentMethod("cod")
                .placeOrder();

        Assert.assertTrue(confirmation.currentUrl().matches(".*/en/orders/\\d+/thank-you$"),
                "Should land on the thank-you page, not " + confirmation.currentUrl());
    }
}
