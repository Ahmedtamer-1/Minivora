package com.minivora.utils;

import java.net.URI;
import java.time.Duration;

/**
 * Settings for a test run. Each one can be changed on the command line, for example
 * {@code mvn test -DbaseUrl=http://localhost:8000 -Dheadless=true}.
 */
public final class Config {

    private Config() {
    }

    /** Where the Minivora platform runs (sign-up, login, owner dashboard). */
    public static String baseUrl() {
        return System.getProperty("baseUrl", "http://localhost:8000").replaceAll("/+$", "");
    }

    /** A store's own address, e.g. "demo" becomes http://demo.localhost:8000. */
    public static String storeUrl(String subdomain) {
        URI base = URI.create(baseUrl());
        String port = base.getPort() == -1 ? "" : ":" + base.getPort();
        return base.getScheme() + "://" + subdomain + "." + base.getHost() + port;
    }

    /** Run Chrome without a window (useful on CI servers). */
    public static boolean headless() {
        return Boolean.parseBoolean(System.getProperty("headless", "false"));
    }

    /** How long explicit waits keep trying before the test fails. */
    public static Duration timeout() {
        return Duration.ofSeconds(Long.parseLong(System.getProperty("timeoutSeconds", "10")));
    }

    /** The seeded, published store the shopper tests buy from. */
    public static String storeSubdomain() {
        return System.getProperty("store", "demo");
    }

    /** Seeded owner account created by {@code php artisan migrate --seed}. */
    public static String ownerEmail() {
        return System.getProperty("ownerEmail", "owner0@minivora.test");
    }

    public static String ownerPassword() {
        return System.getProperty("ownerPassword", "password");
    }
}
