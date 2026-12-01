
package com.qaryati.integration;

import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

class NominatimRateLimiterTest {

    @Test
    void shouldSpaceConcurrentRequestsByAtLeastOneSecond() throws Exception {

        NominatimRateLimiter limiter = new NominatimRateLimiter();

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            long start = System.nanoTime();

            Future<?> first = executor.submit(limiter::acquire);
            Future<?> second = executor.submit(limiter::acquire);

            first.get();
            second.get();

            long elapsed = TimeUnit.NANOSECONDS.toMillis(
                    System.nanoTime() - start
            );

            assertTrue(
                    elapsed >= 950,
                    "Requests should be separated by at least one second"
            );

        } finally {
            executor.shutdownNow();
        }
    }
}
