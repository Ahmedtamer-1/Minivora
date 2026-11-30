package com.minivora.pages;

import com.minivora.utils.Config;
import com.minivora.utils.Log;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** The owner sign-in page at /login. */
public class LoginPage extends BasePage {

    private static final By EMAIL = By.id("email");
    private static final By PASSWORD = By.id("password");
    private static final By SUBMIT = By.xpath("//button[@type='submit' and normalize-space()='Sign in']");
    // Form errors are rendered as <p id="email-error" role="alert"> under the field.
    private static final By EMAIL_ERROR = By.id("email-error");

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public LoginPage open() {
        driver.get(Config.baseUrl() + "/locale/en");
        driver.get(Config.baseUrl() + "/login");
        visible(EMAIL);
        Log.info("Opened the login page");
        return this;
    }

    public LoginPage loginAs(String email, String password) {
        type(EMAIL, email);
        type(PASSWORD, password);
        click(SUBMIT);
        Log.info("Submitted login for " + email);
        return this;
    }

    public boolean errorShows(String text) {
        return showsText(EMAIL_ERROR, text);
    }
}
