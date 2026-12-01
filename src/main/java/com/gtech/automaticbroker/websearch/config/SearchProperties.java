package com.gtech.automaticbroker.websearch.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;

@Validated
@ConfigurationProperties("websearch")
public record SearchProperties(
        @NotNull URI opensearchUrl,
        @NotBlank String indexName,
        @Min(1) int defaultLimit,
        @Min(1) int maxLimit,
        @Min(1) int maxQueryLength,
        @Min(1) int excerptLength,
        @Min(1) int connectTimeoutMs,
        @Min(1) int socketTimeoutMs
) {
    public SearchProperties {
        if (defaultLimit > maxLimit) {
            throw new IllegalArgumentException("websearch.default-limit must not exceed websearch.max-limit");
        }
        if (opensearchUrl != null
                && (!("http".equalsIgnoreCase(opensearchUrl.getScheme())
                || "https".equalsIgnoreCase(opensearchUrl.getScheme()))
                || opensearchUrl.getHost() == null)) {
            throw new IllegalArgumentException("WEBSEARCH_OPENSEARCH_URL must be an absolute HTTP(S) URL");
        }
    }
}
