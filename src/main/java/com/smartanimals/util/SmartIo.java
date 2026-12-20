package com.smartanimals.util;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public final class SmartIo {

    private static final Logger LOGGER = LogManager.getLogger("SmartAnimals/SmartIo");

    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "smartanimals-io");
        thread.setDaemon(true);
        return thread;
    });

    private SmartIo() {
    }

    public static void submit(Runnable task) {
        WRITER.execute(() -> {
            try {
                task.run();
            } catch (Throwable t) {
                LOGGER.warn("Background config write failed", t);
            }
        });
    }

    public static void flush() {
        Future<?> marker = WRITER.submit(() -> {
        });
        try {
            marker.get(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            LOGGER.warn("Timed out waiting for pending config writes", e);
        }
    }
}
