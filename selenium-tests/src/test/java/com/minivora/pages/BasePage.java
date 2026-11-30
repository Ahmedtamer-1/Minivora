package com.minivora.pages;

import com.minivora.utils.Config;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.Platform;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Shared helpers for every page object. Every helper waits explicitly for the element first,
 * which is what Playwright did for you automatically.
 */
public abstract class BasePage {

    protected final WebDriver driver;
    protected final WebDriverWait wait;

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Config.timeout());
    }

    /** Waits until the element is on the page and visible, then returns it. */
    protected WebElement visible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    /** Waits until the element can be clicked (visible and enabled), then clicks it. */
    protected void click(By locator) {
        WebElement element = wait.until(ExpectedConditions.elementToBeClickable(locator));
        scrollIntoView(element);
        element.click();
    }

    /**
     * Scrolls the element to the middle of the screen, instantly. The storefront sets
     * "scroll-behavior: smooth", so Selenium's own scroll is still animating when it clicks and
     * the click lands on the wrong spot ("element click intercepted").
     */
    protected void scrollIntoView(WebElement element) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block: 'center', behavior: 'instant'});", element);
    }

    /**
     * Replaces a field's text. WebElement.clear() does not tell React the value changed, so the
     * field is emptied with select-all + Delete, the way a person would do it.
     */
    protected void type(By locator, String text) {
        WebElement field = visible(locator);
        Keys selectAllKey = Platform.getCurrent().is(Platform.MAC) ? Keys.COMMAND : Keys.CONTROL;
        field.sendKeys(Keys.chord(selectAllKey, "a"), Keys.DELETE);
        field.sendKeys(text);
    }

    /** True once the element contains the text; false if it never does within the timeout. */
    protected boolean showsText(By locator, String text) {
        try {
            return wait.until(ExpectedConditions.textToBePresentInElementLocated(locator, text));
        } catch (TimeoutException e) {
            return false;
        }
    }

    /** True once the element is visible; false if it never appears within the timeout. */
    protected boolean isShown(By locator) {
        try {
            visible(locator);
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    public String currentUrl() {
        return driver.getCurrentUrl();
    }
}
