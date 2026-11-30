// Playwright: shopper browses, adds to cart, checks out (COD), and sees the confirmation.
// V-02, FR-CAT-01, FR-CRT-01, FR-PAY-01, FR-NTF-01. Needs the seeded "demo" store (8 live products).
import { expect, test } from '@playwright/test';

const STORE = (process.env.E2E_STORE_URL ?? 'http://demo.localhost:8000').replace(/\/+$/, '');

test('V-02 shopper browses the shop, adds a product, and places a COD order', async ({ page }) => {
    await page.goto(`${STORE}/en/shop`);

    // The shop must list real products, not an empty "No products" page.
    const productLinks = page.locator('a[href^="/en/products/"]');
    await expect(productLinks.first()).toBeVisible();
    expect(await productLinks.count()).toBeGreaterThan(0);

    await productLinks.first().click();
    await expect(page).toHaveURL(/\/en\/products\//);
    const productName = (await page.getByRole('heading', { level: 1 }).innerText()).trim();
    expect(productName.length).toBeGreaterThan(0);

    const added = page.waitForResponse((r) => r.url().endsWith('/cart/items') && r.request().method() === 'POST');
    await page.locator('form[data-product-form] button[type="submit"]').click();
    expect((await added).status()).toBe(201);

    await page.goto(`${STORE}/en/checkout`);
    await expect(page.getByText(productName).first()).toBeVisible();

    await page.locator('#checkout-name').fill('E2E Shopper');
    await page.locator('#checkout-phone').fill('01012345678');
    await page.locator('#checkout-governorate').selectOption('cairo');
    await page.locator('#checkout-address').fill('12 Tahrir St, Downtown');
    await page.locator('#checkout-payment-method').selectOption('cod');
    await page.locator('form[action="/checkout"] button[type="submit"]').click();

    await page.waitForURL(/\/en\/orders\/\d+\/thank-you/);
    const orderNumber = page.url().match(/orders\/(\d+)\//)![1];
    await expect(page.getByText(orderNumber).first()).toBeVisible();
    await expect(page.getByText(productName).first()).toBeVisible();

    // The cart is emptied after the order.
    const cart = await page.evaluate(async () => (await fetch('/cart', { headers: { Accept: 'application/json' } })).text());
    expect(cart).not.toContain(productName);
});
