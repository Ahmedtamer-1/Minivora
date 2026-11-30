package com.minivora.tests;

import com.minivora.pages.CheckoutPage;
import com.minivora.pages.OrderConfirmationPage;
import com.minivora.pages.ShopPage;
import com.minivora.utils.Log;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Requirement 5: verify the order confirmation page shows the right order. */
public class OrderConfirmationTest extends ShopperBaseTest {

    @Test(description = "The confirmation page shows the order number, items, total and payment instructions")
    public void confirmationShowsOrderDetails() {
        CheckoutPage checkout = addToCart("Clay mug", "Leather wallet").proceedToCheckout();
        BigDecimal subtotal = ShopPage.parseEgp(checkout.subtotal());

        checkout.enterName("Mona Hassan")
                .enterPhone("01112345678")
                .chooseGovernorate("cairo")
                .enterAddress("20 Nile Corniche, Maadi")
                .choosePaymentMethod("cod");
        BigDecimal shipping = checkout.selectedShippingFee();
        // Order total = products + the chosen governorate's shipping fee.
        String expectedTotal = String.format(Locale.US, "%,.2f EGP", subtotal.add(shipping));
        Log.info("Expected total: " + subtotal + " + " + shipping + " shipping = " + expectedTotal);

        OrderConfirmationPage confirmation = checkout.placeOrder();

        Assert.assertTrue(confirmation.isConfirmedLabelShown(), "Expected the 'Order Confirmed' label");
        Assert.assertEquals(confirmation.heading(), "Thank you for your order, Mona Hassan");
        Assert.assertEquals(confirmation.orderNumber(), "#" + confirmation.orderNumberInUrl(),
                "The order number on the page should match the one in the address");

        List<String> items = confirmation.itemNames();
        Assert.assertTrue(items.contains("Clay mug") && items.contains("Leather wallet"),
                "Both products should be listed: " + items);

        Assert.assertEquals(confirmation.total(), expectedTotal, "Total should be the subtotal plus shipping");
        Assert.assertTrue(confirmation.cashOnDeliveryInstructions().contains(expectedTotal),
                "Cash-on-delivery instructions should state the amount to pay");
    }
}
