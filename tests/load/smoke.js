import http from 'k6/http';
import { check, sleep } from 'k6';
import {
    appBaseUrl,
    storeBaseUrl,
    assertNoPublicCache,
    jsonHeaders,
    productLinks,
    isLiveStorefront,
    xsrfFromJar,
    CONFIG,
} from './lib/config.js';

/**
 * Minivora Smoke Test (TC-PERF-001)
 * Purpose: 1-VU sanity check that the core shopper journey works end to end before heavier runs.
 * Every step checks content, not just the status code: a 200 "No products" page or an
 * unpublished store's 200 "Opening soon" page fails. One COD order is placed per iteration.
 * Seed first: php artisan migrate:fresh --seed && php artisan db:seed --class=LoadTestCatalogSeeder
 *
 * Usage:
 *   k6 run tests/load/smoke.js
 *   STOREFRONT_MODE=path k6 run tests/load/smoke.js
 */
export const options = {
    // A few full passes, not a timed loop: each pass places a real order, and one IP may place
    // only 20 orders a minute (throttle:20,1).
    vus: 1,
    iterations: Number(__ENV.SMOKE_ITERATIONS || 5),
    thresholds: {
        http_req_failed: ['rate==0'],
        http_req_duration: ['p(95)<1000'],
        checks: ['rate==1.0'],
    },
};

export default function () {
    const store = storeBaseUrl(CONFIG.defaultStore);
    const app = appBaseUrl();
    const locale = CONFIG.defaultLocale;

    // 1. Platform landing & subdomain availability (FR-ONB-02)
    const landing = http.get(`${app}/`, { tags: { endpoint: 'landing' } });
    check(landing, { 'landing returns 200': (r) => r.status === 200 });

    const free = http.get(`${app}/api/v1/subdomains/check?name=smoke-check-${__ITER}`, {
        headers: { Accept: 'application/json' },
        tags: { endpoint: 'api_subdomain_check' },
    });
    check(free, { 'unused address is available': (r) => r.status === 200 && r.json('available') === true });
    const taken = http.get(`${app}/api/v1/subdomains/check?name=${CONFIG.defaultStore}`, {
        headers: { Accept: 'application/json' },
        tags: { endpoint: 'api_subdomain_check' },
    });
    check(taken, { 'existing store address is taken': (r) => r.status === 200 && r.json('available') === false });

    // 2. Storefront home, shop, product, search
    const home = http.get(`${store}/${locale}`, { tags: { endpoint: 'storefront_home' } });
    check(home, { 'storefront home is the live store': (r) => isLiveStorefront(r) });

    const shop = http.get(`${store}/${locale}/shop?sort=newest`, { tags: { endpoint: 'storefront_shop' } });
    const products = productLinks(shop);
    check(shop, { 'shop lists products': (r) => r.status === 200 && products.length > 0 });

    const pdp = products.length ? http.get(`${store}${products[0]}`, { tags: { endpoint: 'storefront_product' } }) : null;
    check(pdp, { 'product page has add-to-cart': (r) => !!r && r.status === 200 && /data-product-form/.test(r.body) });

    const search = http.get(`${store}/${locale}/search?q=mug`, { tags: { endpoint: 'storefront_search' } });
    check(search, { 'search "mug" finds products': (r) => r.status === 200 && productLinks(r).length > 0 });

    // 3. SEO endpoints (FR-SEO-05, FR-SEO-06)
    const sitemap = http.get(`${store}/sitemap.xml`, { tags: { endpoint: 'seo_sitemap' } });
    check(sitemap, { 'sitemap.xml lists products': (r) => r.status === 200 && /\/products\//.test(r.body) });

    const robots = http.get(`${store}/robots.txt`, { tags: { endpoint: 'seo_robots' } });
    check(robots, { 'robots.txt has a sitemap line': (r) => r.status === 200 && /Sitemap:/i.test(r.body) });

    // 4. Add to cart, cart & checkout (NFR-SEC-17 no-cache), place a COD order
    const productId = products.length ? Number(products[0].split('/').pop()) : 0;
    const add = http.post(`${store}/cart/items`, JSON.stringify({ product_id: productId, quantity: 1 }), {
        headers: jsonHeaders(xsrfFromJar(store)),
        tags: { endpoint: 'cart_add' },
    });
    check(add, { 'add to cart 201': (r) => r.status === 201 });

    const cart = http.get(`${store}/cart`, { headers: { Accept: 'application/json' }, tags: { endpoint: 'cart_show' } });
    check(cart, { 'cart holds the item': (r) => r.status === 200 && r.body.includes(`"product_id":${productId}`) });
    assertNoPublicCache(cart, 'cart');

    const checkout = http.get(`${store}/${locale}/checkout`, { tags: { endpoint: 'checkout_show' } });
    check(checkout, { 'checkout form shown': (r) => r.status === 200 && r.body.includes('id="checkout-phone"') });
    assertNoPublicCache(checkout, 'checkout');

    const order = http.post(
        `${store}/checkout`,
        JSON.stringify({ name: 'Smoke Shopper', phone: '01012345678', governorate: 'cairo', address: '1 Smoke St', payment_method: 'cod' }),
        { headers: jsonHeaders(xsrfFromJar(store)), tags: { endpoint: 'checkout_place' } }
    );
    check(order, {
        'COD order placed': (r) => r.status === 201 && r.json('order.number') > 0,
        'order total adds up': (r) =>
            r.status === 201 && r.json('order.total') === r.json('order.subtotal') + r.json('order.shipping_fee') - (r.json('order.discount') || 0),
    });

    sleep(3);
}
