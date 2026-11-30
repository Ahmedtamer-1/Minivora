package com.minivora.pages;

import com.minivora.utils.Log;
import java.math.BigDecimal;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

/** Single-page guest checkout at /en/checkout. */
public class CheckoutPage extends BasePage {

    private static final By FORM = By.cssSelector("form[action$='/checkout']");
    private static final By NAME = By.id("checkout-name");
    private static final By PHONE = By.id("checkout-phone");
    private static final By EMAIL = By.id("checkout-email");
    private static final By GOVERNORATE = By.id("checkout-governorate");
    private static final By ADDRESS = By.id("checkout-address");
    private static final By PAYMENT_METHOD = By.id("checkout-payment-method");
    private static final By PLACE_ORDER = By.cssSelector("form[action$='/checkout'] button[type='submit']");
    // The total printed on the button: "Place order · 430.00 EGP".
    private static final By ORDER_TOTAL = By.cssSelector("form[action$='/checkout'] button[type='submit'] .tabular");
    private static final By SUBTOTAL = By.xpath("//dt[normalize-space()='Subtotal']/following-sibling::dd");

    public CheckoutPage(WebDriver driver) {
        super(driver);
    }

    public CheckoutPage waitUntilLoaded() {
        wait.until(ExpectedConditions.urlMatches("/checkout$"));
        visible(FORM);
        return this;
    }

    public CheckoutPage enterName(String name) {
        type(NAME, name);
        return this;
    }

    public CheckoutPage enterPhone(String phone) {
        type(PHONE, phone);
        return this;
    }

    public CheckoutPage enterEmail(String email) {
        type(EMAIL, email);
        return this;
    }

    /** Governorate by its value, e.g. "cairo" or "giza". */
    public CheckoutPage chooseGovernorate(String value) {
        new Select(visible(GOVERNORATE)).selectByValue(value);
        return this;
    }

    public CheckoutPage enterAddress(String address) {
        type(ADDRESS, address);
        return this;
    }

    /** Payment method by its value: "cod" (cash on delivery), "instapay", "fawry", ... */
    public CheckoutPage choosePaymentMethod(String value) {
        new Select(visible(PAYMENT_METHOD)).selectByValue(value);
        return this;
    }

    /** The total printed on the "Place order" button. Note: it does not include shipping. */
    public String orderTotal() {
        return visible(ORDER_TOTAL).getText().trim();
    }

    /** "Subtotal" in the order summary, e.g. "630.00 EGP". */
    public String subtotal() {
        return visible(SUBTOTAL).getText().trim();
    }

    /** The shipping fee of the chosen governorate, from its option text, e.g. "Cairo — 60.00 EGP". */
    public BigDecimal selectedShippingFee() {
        String option = new Select(visible(GOVERNORATE)).getFirstSelectedOption().getText();
        return ShopPage.parseEgp(option.substring(option.lastIndexOf('—') + 1));
    }

    /** Submits the form. On success the browser goes to the thank-you page. */
    public OrderConfirmationPage placeOrder() {
        submit();
        return new OrderConfirmationPage(driver).waitUntilLoaded();
    }

    /** Submits the form when it is expected to fail validation and come back with errors. */
    public CheckoutPage placeOrderExpectingErrors() {
        submit();
        return waitUntilLoaded();
    }

    /** The red message under a field, e.g. errorFor("phone"); empty if there is none. */
    public String errorFor(String field) {
        By error = By.id("checkout-" + field + "-error");
        return isShown(error) ? driver.findElement(error).getText().trim() : "";
    }

    private void submit() {
        WebElement oldPage = driver.findElement(By.tagName("html"));
        click(PLACE_ORDER);
        Log.info("Clicked 'Place order'");
        wait.until(ExpectedConditions.stalenessOf(oldPage));
    }
}
