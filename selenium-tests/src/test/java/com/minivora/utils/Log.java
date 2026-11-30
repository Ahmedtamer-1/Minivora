package com.minivora.utils;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import org.testng.Reporter;

/** Writes a step to the console and to the TestNG HTML report, so you can see what each test did. */
public final class Log {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private Log() {
    }

    public static void info(String message) {
        Reporter.log("[" + LocalTime.now().format(TIME) + "] " + message, true);
    }
}
