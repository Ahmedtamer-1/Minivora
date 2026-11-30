<?php

// The shopper must not be able to set what they pay. FR-PAY-01, FR-PAY-05, NFR-SEC-14
//
// These tests post the same checkout a real shopper would, plus fields a shopper (or a bot) can add
// to the request body. The store's own shipping rate and COD fee must win.

use App\Modules\Catalog\Models\Product;
use App\Modules\Orders\Models\Order;
use App\Modules\Platform\Models\Store;

function placeCheckout(string $subdomain, array $extra = []): Illuminate\Testing\TestResponse
{
    $store = Store::factory()->create(['subdomain' => $subdomain, 'published_at' => now()]);
    $product = Product::factory()->live()->create(['store_id' => $store->id, 'name' => 'Clay mug', 'price' => 25000, 'stock' => 10]);

    test()->withCredentials()->withCookie(config('session.cookie'), str_repeat('c', 40));
    test()->postJson(storeUrl($subdomain, '/cart/items'), ['product_id' => $product->id, 'quantity' => 1])->assertCreated();

    return test()->postJson(storeUrl($subdomain, '/checkout'), array_merge([
        'name' => 'Ahmed Mohamed',
        'phone' => '01012345678',
        'governorate' => 'aswan',
        'address' => '12 Corniche St',
        'payment_method' => 'cod',
    ], $extra));
}

function placedOrder(string $subdomain): Order
{
    $store = Store::query()->where('subdomain', $subdomain)->firstOrFail();

    return Order::query()->withoutGlobalScopes()->where('store_id', $store->id)->firstOrFail();
}

test('FR-PAY-01 a shopper cannot waive shipping by posting free_shipping_threshold', function () {
    placeCheckout('honest')->assertCreated();
    $honestShipping = placedOrder('honest')->shipping_fee;
    expect($honestShipping)->toBeGreaterThan(0);

    placeCheckout('sneaky', ['free_shipping_threshold' => 1])->assertCreated();

    expect(placedOrder('sneaky')->shipping_fee)->toBe($honestShipping);
});

test('FR-PAY-05 the COD fee comes from the store, not from the shopper request', function () {
    placeCheckout('honest-cod')->assertCreated();
    $expected = placedOrder('honest-cod')->total;

    placeCheckout('padded-cod', ['cod_fee' => 500000])->assertCreated();

    expect(placedOrder('padded-cod')->total)->toBe($expected);
});

test('FR-PAY-01 an unknown governorate is not shipped for free', function () {
    $response = placeCheckout('nowhere', ['governorate' => 'mars']);

    if ($response->status() === 422) {
        $response->assertJsonValidationErrors('governorate');

        return;
    }

    $response->assertCreated();
    expect(placedOrder('nowhere')->shipping_fee)->toBeGreaterThan(0);
});
