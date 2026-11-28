package com.qaryati.content;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Checks that a village exists before reading or writing its content.
 * Uses a native SQL query so the content modules do not depend on the village module.
 * TODO: delegate to the village module once it is merged into main.
 */
@Component
public class VillageGuard {

    private final JdbcClient jdbc;

    public VillageGuard(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void requireExists(Long villageId) {
        Boolean exists = jdbc.sql("SELECT EXISTS (SELECT 1 FROM villages WHERE id = :id)")
                .param("id", villageId)
                .query(Boolean.class)
                .single();

        if (!Boolean.TRUE.equals(exists)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Village not found with id: " + villageId);
        }
    }
}