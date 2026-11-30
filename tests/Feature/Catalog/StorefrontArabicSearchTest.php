<?php

// FR-CAT-05: the shopper-facing search page must forgive alef / ta-marbuta / alef-maqsura spelling.
// SearchService::normalizeArabic() is unit-tested on its own; this checks the page shoppers use.

use App\Modules\Catalog\Models\Product;
use App\Modules\Platform\Models\Store;

beforeEach(function () {
    $store = Store::factory()->create(['subdomain' => 'nile', 'published_at' => now(), 'default_locale' => 'ar']);
    Product::factory()->live()->create(['store_id' => $store->id, 'name' => 'Leather shoes', 'name_ar' => 'أحذية جلد', 'price' => 90000, 'stock' => 5]);
    Product::factory()->live()->create(['store_id' => $store->id, 'name' => 'Clay pot', 'name_ar' => 'فخّار صعيدي', 'price' => 30000, 'stock' => 5]);
});

test('FR-CAT-05 storefront search matches the exact Arabic spelling', function () {
    $this->get(storeUrl('nile', '/ar/search?q='.urlencode('أحذية')))->assertOk()->assertSee('أحذية جلد');
});

test('FR-CAT-05 storefront search ignores hamza on alef', function () {
    $this->get(storeUrl('nile', '/ar/search?q='.urlencode('احذية')))->assertOk()->assertSee('أحذية جلد');
});

test('FR-CAT-05 storefront search treats ta marbuta and ha as the same', function () {
    $this->get(storeUrl('nile', '/ar/search?q='.urlencode('احذيه')))->assertOk()->assertSee('أحذية جلد');
});

test('FR-CAT-05 storefront search ignores tashkeel', function () {
    $this->get(storeUrl('nile', '/ar/search?q='.urlencode('فخار')))->assertOk()->assertSee('فخّار صعيدي');
});
