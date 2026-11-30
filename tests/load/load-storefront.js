import http from 'k6/http';
import { check, group, sleep } from 'k6';
import { Trend, Rate, Counter } from 'k6/metrics';
import {
    storeBaseUrl,
    pickStore,
    extractCsrfToken,
    jsonHeaders,
    assertNoPublicCache,
    SEARCH_QUERIES,
    CONFIG,
    productLinks,
    isLiveStorefront,
    xsrfFromJar,
    GOVERNORATES,
} from './lib/config.js';

/**
 * Minivora Official Load Test — SRS v1.8 V-10 / NFR-PER-01 (TC-PERF-002)
 *
 * Requirement (NFR-PER-01):
 *   "Storefront pages shall return their first byte within 800 ms at the 95th percentile
 *    with 50 concurrent shoppers, using page caching at the server and the CDN."
 *
 * Profile:
 *   - 1m ramp-up  : 0 -> 50 VUs
 *   - 3m steady   : 50 concurrent virtual shoppers
 *   - 1m ramp-down: 50 -> 0 VUs
 *   Total duration: 5 minutes (matches SRS V-10)
 *
 * Every page is checked for content, not just status: listings must show products, searches
 * must return results, add-to-cart and COD checkout must create a real order with a total that
 * adds up. Seed a store-sized catalog first:
 *   php artisan db:seed --class=LoadTestCatalogSeeder
 *
 * Usage (one source IP per shopper, as in real traffic):
 *   k6 run --local-ips 127.0.0.2-127.0.0.250 tests/load/load-storefront.js
 *   k6 run --out json=load-results.json tests/load/load-storefront.js
 */
const storefrontTtfb = new Trend('minivora_storefront_ttfb_ms', true);
const searchLatency = new Trend('minivora_search_duration_ms', true);
const serverErrors = new Rate('minivora_5xx_rate');
const checkoutLatency = new Trend('minivora_checkout_ms', true);
const addToCartLatency = new Trend('minivora_add_to_cart_ms', true);
const rateLimited = new Counter('minivora_429_total');
const ordersPlaced = new Counter('minivora_orders_placed');
const searchEmpty = new Rate('minivora_search_empty_rate');

export const options = {
    stages: [
        { duration: __ENV.RAMP_UP || '1m', target: Number(__ENV.TARGET_VUS || 50) },
        { duration: __ENV.STEADY || '3m', target: Number(__ENV.TARGET_VUS || 50) },
        { duration: __ENV.RAMP_DOWN || '1m', target: 0 },
    ],
    thresholds: {
        // SRS NFR-PER-01: Storefront TTFB p95 <= 800 ms
        'http_req_waiting{group:::01_Storefront_Browse}': ['p(95)<800'],
        minivora_storefront_ttfb_ms: ['p(95)<800'],
        // SRS NFR-PER-05: Search suggestions <= 500 ms (p95 budget)
        minivora_search_duration_ms: ['p(95)<500'],
        // Overall reliability under 50 VUs
        minivora_5xx_rate: ['rate<0.01'],
        http_req_failed: ['rate<0.01'],
        checks: ['rate>0.99'],
        // Every seeded query has matching products, so an empty result page is a failed search.
        minivora_search_empty_rate: ['rate<0.01'],
        // Each VU is its own shopper (run with --local-ips), so a 429 is a real refusal.
        minivora_429_total: ['count<1'],
    },
};

function track(res) {
    serverErrors.add(res.status >= 500);
    if (res.status === 429) rateLimited.add(1);
    return res;
}

export default function () {
    const storeSlug = pickStore(__VU);
    const store = storeBaseUrl(storeSlug);
    const locale = storeSlug === 'nile-crafts' ? 'ar' : CONFIG.defaultLocale;
    let products = [];

    // 1. Browse: home, shop listing, one product page.
    group('01_Storefront_Browse', () => {
        const homeRes = track(http.get(`${store}/${locale}`, { tags: { page: 'home', store: storeSlug } }));
        storefrontTtfb.add(homeRes.timings.waiting);
        check(homeRes, { 'home is the live storefront': (r) => isLiveStorefront(r) });

        sleep(Math.random() * 1.5 + 0.5);

        const shopRes = track(http.get(`${store}/${locale}/shop?sort=newest&page=1`, { tags: { page: 'shop', store: storeSlug } }));
        storefrontTtfb.add(shopRes.timings.waiting);
        products = productLinks(shopRes);
        check(shopRes, { 'shop lists a full page of products': (r) => r.status === 200 && products.length >= 12 });

        sleep(Math.random() * 1.5 + 0.5);

        if (products.length > 0) {
            const path = products[Math.floor(Math.random() * products.length)];
            const pdp = track(http.get(`${store}${path}`, { tags: { page: 'product', store: storeSlug } }));
            storefrontTtfb.add(pdp.timings.waiting);
            check(pdp, { 'product page has an add-to-cart form': (r) => r.status === 200 && /data-product-form/.test(r.body) });
            sleep(Math.random() * 1.5 + 0.5);
        }
    });

    // 2. Bilingual search (FR-CAT-05 / NFR-PER-05): every query must find products.
    group('02_Storefront_Search', () => {
        const sample = SEARCH_QUERIES[Math.floor(Math.random() * SEARCH_QUERIES.length)];
        const searchRes = track(http.get(`${store}/${sample.locale}/search?q=${encodeURIComponent(sample.q)}`, {
            tags: { page: 'search', locale: sample.locale, query: sample.q },
        }));
        searchLatency.add(searchRes.timings.duration);
        const found = productLinks(searchRes).length;
        searchEmpty.add(found === 0, { query: sample.q });
        check(searchRes, { [`search "${sample.q}" finds products`]: (r) => r.status === 200 && found > 0 });
        sleep(Math.random() * 1.0 + 0.5);
    });

    // 3. 30% add to cart and open checkout; a third of those place a COD order (~10% conversion).
    if (Math.random() < 0.3 && products.length > 0) {
        group('03_Cart_And_Checkout', () => {
            const productId = Number(products[Math.floor(Math.random() * products.length)].split('/').pop());
            const add = track(http.post(`${store}/cart/items`, JSON.stringify({ product_id: productId, quantity: 1 + (__ITER % 2) }), {
                headers: jsonHeaders(xsrfFromJar(store)),
                tags: { page: 'add_to_cart' },
            }));
            addToCartLatency.add(add.timings.duration);
            check(add, { 'add to cart 201': (r) => r.status === 201 });

            const cartRes = track(http.get(`${store}/cart`, { headers: { Accept: 'application/json' }, tags: { page: 'cart_json' } }));
            check(cartRes, { 'cart holds the item': (r) => r.status === 200 && r.body.includes(`"product_id":${productId}`) });
            assertNoPublicCache(cartRes, 'load_cart');

            const checkoutRes = track(http.get(`${store}/${locale}/checkout`, { tags: { page: 'checkout' } }));
            check(checkoutRes, { 'checkout form shown': (r) => r.status === 200 && r.body.includes('id="checkout-phone"') });
            assertNoPublicCache(checkoutRes, 'load_checkout');

            sleep(Math.random() * 2 + 1);

            const phone = `010${String(10000000 + ((__VU * 100000 + __ITER) % 89999999))}`;
            if (Math.random() < 0.33) {
                const order = track(http.post(
                    `${store}/checkout`,
                    JSON.stringify({
                        name: `Shopper ${__VU}`,
                        phone,
                        governorate: GOVERNORATES[__ITER % GOVERNORATES.length],
                        address: `${__VU} Load Test St`,
                        payment_method: 'cod',
                    }),
                    { headers: jsonHeaders(xsrfFromJar(store)), tags: { page: 'place_order' } }
                ));
                checkoutLatency.add(order.timings.duration);
                let o = null;
                try {
                    o = order.json('order');
                } catch (_) {
                    o = null;
                }
                const ok = check(order, {
                    'COD order placed 201': (r) => r.status === 201 && o && o.number > 0,
                    'order total = subtotal + shipping - discount': () =>
                        !!o && o.total === o.subtotal + o.shipping_fee - (o.discount || 0) && o.shipping_fee > 0,
                });
                if (ok) ordersPlaced.add(1);
            } else {
                // Abandoned checkout: the lead is captured (FR-PAY-08).
                const leadRes = track(http.post(
                    `${store}/checkout/lead`,
                    JSON.stringify({ phone, name: `Shopper ${__VU}`, governorate: 'cairo' }),
                    { headers: jsonHeaders(xsrfFromJar(store)), tags: { page: 'checkout_lead' } }
                ));
                check(leadRes, { 'lead captured 201': (r) => r.status === 201 });
            }
        });
    }

    // 4. Periodic SEO crawler traffic (5% of iterations)
    if (Math.random() < 0.05) {
        group('04_SEO_Feeds', () => {
            const sitemapRes = track(http.get(`${store}/sitemap.xml`, { tags: { page: 'sitemap' } }));
            check(sitemapRes, { 'sitemap lists products': (r) => r.status === 200 && /\/products\//.test(r.body) });
        });
    }

    sleep(Math.random() * 2 + 1);
}
