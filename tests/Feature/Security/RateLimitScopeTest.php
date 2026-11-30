<?php

// Rate limits must protect each route without one route's traffic blocking another.
// Laravel's plain throttle:N,1 keys guests by route-domain + IP only, so every throttled route on the
// same domain pattern shares one counter. These tests show what that does to real people.

use App\Modules\Catalog\Models\Product;
use App\Modules\Platform\Models\Store;

test('FR-ONB-02 FR-ONB-03 typing a store address does not use up the create-store limit', function () {
    // The signup form checks availability 300 ms after each pause in typing. A slow typist who edits
    // the address once or twice easily sends a dozen checks (route allows 60/min).
    foreach (range(1, 12) as $i) {
        $this->getJson('http://minivora.test/api/v1/subdomains/check?name=cairo-clay'.$i)->assertOk();
    }

    $response = $this->post('http://minivora.test/create-store', [
        'store_name' => 'Cairo Clay', 'subdomain' => 'cairo-clay', 'email' => 'owner@example.com', 'password' => 'secret-pass-1',
    ]);

    expect($response->status())->not->toBe(429);
});

test('FR-PAY-01 shoppers on one store do not block checkout on another store behind the same IP', function () {
    // Mobile carriers put many shoppers behind one public IP (CGNAT). Shopper A fills a cart on one store;
    // shopper B, a stranger on a different store, then tries to pay.
    $a = Store::factory()->create(['subdomain' => 'alpha', 'published_at' => now()]);
    $b = Store::factory()->create(['subdomain' => 'beta', 'published_at' => now()]);
    $pa = Product::factory()->live()->create(['store_id' => $a->id, 'price' => 10000, 'stock' => 500]);
    $pb = Product::factory()->live()->create(['store_id' => $b->id, 'price' => 10000, 'stock' => 500]);

    $this->withCredentials()->withCookie(config('session.cookie'), str_repeat('a', 40));
    foreach (range(1, 20) as $i) {
        $this->postJson(storeUrl('alpha', '/cart/items'), ['product_id' => $pa->id, 'quantity' => 1])->assertCreated();
    }

    $this->flushSession();
    $this->withCookie(config('session.cookie'), str_repeat('b', 40));
    $this->postJson(storeUrl('beta', '/cart/items'), ['product_id' => $pb->id, 'quantity' => 1]);
    $checkout = $this->postJson(storeUrl('beta', '/checkout'), [
        'name' => 'Shopper B', 'phone' => '01112345678', 'governorate' => 'cairo', 'address' => '5 Nile St', 'payment_method' => 'cod',
    ]);

    expect($checkout->status())->not->toBe(429);
    $checkout->assertCreated();
});
