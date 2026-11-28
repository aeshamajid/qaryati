
package com.qaryati.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.web.client.ResourceAccessException;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringJUnitConfig(RetryTest.Config.class)
class RetryTest {

    @Autowired
    private RetryProbe retryProbe;

    @Test
    void shouldRetryAfterResourceAccessException() {
        String result = retryProbe.callService();

        assertEquals("SUCCESS", result);
        assertEquals(2, retryProbe.getAttempts());
    }

    @Configuration
    @EnableResilientMethods
    static class Config {

        @Bean
        RetryProbe retryProbe() {
            return new RetryProbe();
        }
    }

    static class RetryProbe {

        private final AtomicInteger attempts = new AtomicInteger(0);

        @Retryable(
                includes = ResourceAccessException.class,
                maxRetries = 1,
                delay = 100
        )
        public String callService() {
            int attempt = attempts.incrementAndGet();

            if (attempt == 1) {
                throw new ResourceAccessException("Simulated connection failure");
            }

            return "SUCCESS";
        }

        public int getAttempts() {
            return attempts.get();
        }
    }
}
