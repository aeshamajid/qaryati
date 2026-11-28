
package com.qaryati.integration;

import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class NominatimRateLimiter {

    private static final long REQUEST_INTERVAL =
            TimeUnit.SECONDS.toNanos(1);

    private long nextAllowedTime = 0;

    public synchronized void acquire() {

        long now = System.nanoTime();

        long waitTime = nextAllowedTime - now;

        if (waitTime > 0) {
            try {
                TimeUnit.NANOSECONDS.sleep(waitTime);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(
                        "Interrupted while waiting for Nominatim rate limit",
                        e
                );
            }
        }

        nextAllowedTime = System.nanoTime() + REQUEST_INTERVAL;
    }
}
