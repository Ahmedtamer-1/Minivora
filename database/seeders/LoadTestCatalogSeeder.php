<?php

namespace Database\Seeders;

use App\Core\Tenancy\CurrentStore;
use App\Modules\Catalog\Models\Product;
use App\Modules\Platform\Models\Store;
use Illuminate\Database\Seeder;
use RuntimeException;

/**
 * Catalog for performance runs: 200 live, bilingual products in each live demo store (SRS §2.4),
 * so k6 measures shop, search and product pages over a store-sized catalog instead of an empty one.
 * Names use the words tests/load/lib/config.js searches for (bag, leather, mug, فخار, أحذية, جلد).
 *
 *   php artisan db:seed --class=LoadTestCatalogSeeder
 */
class LoadTestCatalogSeeder extends Seeder
{
    public const PER_STORE = 200;

    /** @var list<array{0: string, 1: string}> English / Arabic product nouns */
    private const NOUNS = [
        ['Leather bag', 'شنطة جلد'], ['Leather wallet', 'محفظة جلد'], ['Leather shoes', 'أحذية جلد'],
        ['Clay mug', 'كوب فخار'], ['Clay pot', 'قدرة فخّار'], ['Cotton tote bag', 'شنطة قماش'],
        ['Silk scarf', 'إيشارب حرير'], ['Brass lamp', 'فانوس نحاس'], ['Linen shirt', 'قميص كتان'],
        ['Wool throw', 'بطانية صوف'],
    ];

    private const STYLES = [['Classic', 'كلاسيك'], ['Handmade', 'يدوي'], ['Nubian', 'نوبي'], ['Siwa', 'سيوي'], ['Desert', 'صحراوي']];

    public function run(): void
    {
        if (app()->isProduction()) {
            throw new RuntimeException('LoadTestCatalogSeeder must not run in production.');
        }

        foreach (Store::query()->whereNotNull('published_at')->get() as $store) {
            app(CurrentStore::class)->runAs($store, function () use ($store) {
                $have = Product::query()->count();
                for ($i = $have; $i < self::PER_STORE; $i++) {
                    [$en, $ar] = self::NOUNS[$i % count(self::NOUNS)];
                    [$sEn, $sAr] = self::STYLES[intdiv($i, count(self::NOUNS)) % count(self::STYLES)];
                    $n = $i + 1;
                    Product::factory()->live()->create([
                        'store_id' => $store->id,
                        'name' => "{$sEn} {$en} {$n}",
                        'name_ar' => "{$ar} {$sAr} {$n}",
                        'description' => "{$sEn} {$en}, made in Egypt. {$ar} صناعة مصرية.",
                        'price' => (150 + ($i * 37) % 2400) * 100,
                        'cost' => (60 + ($i * 13) % 900) * 100,
                        'stock' => 100000,
                    ]);
                }
            });
        }
    }
}
