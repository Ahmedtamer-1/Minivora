package com.minivora.utils;

import java.time.Duration;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

/**
 * Creates and closes browsers. Selenium Manager (built into Selenium 4.6+) finds Chrome and
 * downloads the matching ChromeDriver, so no extra WebDriverManager library is needed.
 */
public final class DriverManager {

    private DriverManager() {
    }

    public static WebDriver createChrome() {
        ChromeOptions options = new ChromeOptions();
        if (Config.headless()) {
            options.addArguments("--headless=new");
        }
        // Same size every run, so layouts (and screenshots) are predictable.
        options.addArguments("--window-size=1366,900");
        // Send store subdomains like demo.localhost to this computer, as the Playwright config did.
        options.addArguments("--host-resolver-rules=MAP *.localhost 127.0.0.1");

        // Optional: a specific Chrome binary, e.g. -Dchrome.binary=/path/to/chrome
        String binary = System.getProperty("chrome.binary");
        if (binary != null && !binary.isBlank()) {
            options.setBinary(binary);
        }
        // Needed only when Chrome runs as root inside Docker/Linux containers.
        if (Boolean.getBoolean("noSandbox")) {
            options.addArguments("--no-sandbox", "--disable-dev-shm-usage");
        }

        WebDriver driver = new ChromeDriver(options);
        // Implicit wait stays at 0: the page objects use explicit waits instead. Mixing the two
        // makes waits unpredictable (Selenium's own documentation warns against it).
        driver.manage().timeouts().implicitlyWait(Duration.ZERO);
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
        Log.info("Started Chrome" + (Config.headless() ? " (headless)" : ""));
        return driver;
    }

    public static void quit(WebDriver driver) {
        if (driver != null) {
            driver.quit();
            Log.info("Closed Chrome");
        }
    }
}
