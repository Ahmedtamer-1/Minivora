# Minivora Selenium Tests

Automated end-to-end tests for the Minivora e-commerce platform, written with **Selenium WebDriver and Java**
(TestNG + Maven) using the **Page Object Model**.

## Overview

Each test opens a real Chrome browser, drives Minivora the way a person would, and checks the result with
assertions. Page classes know *where things are* on a page; test classes say *what should happen*.

| Requirement | Test class | Tests |
|---|---|---|
| Valid and invalid login | `LoginTest` | wrong password, unknown email, valid owner login |
| Product search and filter | `ProductSearchTest` | search by name, search with no match, two price ranges, sort by price |
| Add to cart and remove from cart | `CartTest` | add (header count + cart contents), remove two items until empty |
| Checkout flow | `CheckoutTest` | missing details show errors, guest checkout with cash on delivery |
| Verify order confirmation | `OrderConfirmationTest` | order number, customer name, items, total incl. shipping, COD instructions |
| Store sign-up (ported from `e2e/owner-create-store.spec.ts`) | `CreateStoreTest` | create store, reach dashboard, shopper sees "Opening soon" |

The full test report, with results, defects found and screenshots, is in
[`report/Minivora-Selenium-Test-Report.pdf`](report/Minivora-Selenium-Test-Report.pdf).

## Project structure

```
selenium-tests/
├── pom.xml                                  Dependencies (Selenium, TestNG) and the Maven test runner
└── src/test/
    ├── resources/testng.xml                 The suite: which test classes run
    └── java/com/minivora/
        ├── pages/                           Page Object Model (POM) classes
        │   ├── BasePage.java                Shared explicit-wait, typing and clicking helpers
        │   ├── LoginPage.java               "/login"
        │   ├── CreateStorePage.java         "/" — create account + store
        │   ├── DashboardPage.java           "/dashboard" — owner home
        │   ├── StorefrontPage.java          a store's public site, e.g. demo.localhost:8000
        │   ├── ShopPage.java                /en/shop and /en/search — search, filters, sort
        │   ├── ProductPage.java             /en/products/{id} — add to cart
        │   ├── CartPage.java                /en/cart — items, remove, checkout
        │   ├── CheckoutPage.java            /en/checkout — guest checkout form
        │   └── OrderConfirmationPage.java   /en/orders/{number}/thank-you
        ├── tests/                           Test classes
        │   ├── BaseTest.java                Setup (@BeforeMethod) and teardown (@AfterMethod)
        │   ├── ShopperBaseTest.java         Helper that fills the cart like a shopper
        │   ├── LoginTest.java
        │   ├── ProductSearchTest.java
        │   ├── CartTest.java
        │   ├── CheckoutTest.java
        │   ├── OrderConfirmationTest.java
        │   └── CreateStoreTest.java
        └── utils/                           Helpers
            ├── Config.java                  URLs, timeouts, test account (overridable with -D…)
            ├── DriverManager.java           Creates and closes Chrome
            ├── Log.java                     Step logging into the console and the HTML report
            └── Screenshots.java             PNG of the browser when a test fails
```

## How it meets the brief

- **Setup and teardown:** `BaseTest` opens a fresh Chrome before every test and closes it after, even if the test fails.
- **Assertions:** TestNG `Assert.assertTrue(...)` with a message that explains what went wrong.
- **Waits:** explicit waits (`WebDriverWait` + `ExpectedConditions`) in `BasePage`. The implicit wait is set to 0
  on purpose, because mixing implicit and explicit waits makes timing unpredictable.
- **Logging and reporting:** every step is written with `Log.info`, which shows in the console and in the HTML report.
  A failing test saves a screenshot to `target/screenshots/`.
- **WebDriverManager:** Selenium 4.6+ includes **Selenium Manager**, which downloads the right ChromeDriver
  automatically, so `DriverManager` needs no extra library.

## Setup

You need **Java 17+**, **Maven**, **Google Chrome**, and Minivora running locally.

1. Start Minivora with seeded data, from the repository root (see the main `README.md`):

   ```bash
   php artisan migrate --seed
   ```

   ```bash
   composer run dev
   ```

   The app must answer at http://localhost:8000, and the seeded store at http://demo.localhost:8000.

2. The tests sign in as the seeded owner `owner0@minivora.test` / `password`, and shop on the seeded,
   published store `demo` (8 products).

## How to run the tests

From the `selenium-tests` folder:

```bash
mvn test
```

Other options:

```bash
mvn test -Dheadless=true
```

```bash
mvn test -Dtest=LoginTest
```

```bash
mvn test -DbaseUrl=http://localhost:8000 -DtimeoutSeconds=15
```

## Reports

After a run, open:

- `target/surefire-reports/index.html` — TestNG HTML report, with each test's logged steps
- `target/surefire-reports/emailable-report.html` — one-page HTML summary
- `target/surefire-reports/testng-results.xml` — XML report
- `target/screenshots/` — screenshots of failed tests

## Notes

- **Wait a minute between runs.** Minivora rate-limits signed-out visitors: the store sign-up allows 10 requests a
  minute per IP, and the login attempts and live address checks count toward the same limit. Two runs back to back
  can make the sign-up test get "429 Too Many Requests".
- **Account lockout.** Five wrong passwords lock an account for 15 minutes. `LoginTest` runs the invalid logins first
  and the valid login last, and a successful login resets the counter.
- **Checkout total.** The checkout page's total and "Place order" button leave out shipping; the placed order adds the
  governorate's fee. `OrderConfirmationTest` checks total = subtotal + shipping (see defect D-1 in the report).
- **Clicks scroll first.** The storefront uses smooth scrolling, so `BasePage.click()` scrolls the element into view
  instantly with JavaScript before clicking; otherwise Chrome reports "element click intercepted".
