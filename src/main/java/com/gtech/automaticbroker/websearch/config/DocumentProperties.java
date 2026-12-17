package com.gtech.automaticbroker.websearch.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Limits of {@code GET /api/v1/documents}: the content returned for one indexed URL is cut at {@code maxLength}. */
@Validated
@ConfigurationProperties("websearch.document")
public record DocumentProperties(@Min(1) int maxLength) {
}
