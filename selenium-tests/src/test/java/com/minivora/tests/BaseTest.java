package com.minivora.tests;

import com.minivora.utils.DriverManager;
import com.minivora.utils.Log;
import com.minivora.utils.Screenshots;
import java.lang.reflect.Method;
import java.nio.file.Path;
import org.openqa.selenium.WebDriver;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

/** Every test class extends this: a fresh browser before each test, closed after it. */
public abstract class BaseTest {

    protected WebDriver driver;

    @BeforeMethod(alwaysRun = true)
    public void setUp(Method test) {
        Log.info("=== " + test.getName() + " ===");
        driver = DriverManager.createChrome();
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result) {
        if (result.getStatus() == ITestResult.FAILURE && driver != null) {
            Path file = Screenshots.save(driver, result.getName());
            Log.info("FAILED. Screenshot saved to " + file);
        }
        DriverManager.quit(driver);
        driver = null;
    }
}
