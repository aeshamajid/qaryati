
package com.qaryati.source;

import java.time.LocalDateTime;

public record SourceResponse(
        Long id,
        String title,
        String publisher,
        String sourceType,
        String url,
        String citationDetails,
        Integer publicationYear,
        LocalDateTime accessedAt
) {
}
