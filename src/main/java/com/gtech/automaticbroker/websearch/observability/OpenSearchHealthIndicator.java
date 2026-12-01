package com.gtech.automaticbroker.websearch.observability;

import org.opensearch.client.RequestOptions;
import org.opensearch.client.RestHighLevelClient;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class OpenSearchHealthIndicator implements HealthIndicator {
    private final RestHighLevelClient client;

    public OpenSearchHealthIndicator(RestHighLevelClient client) {
        this.client = client;
    }

    @Override
    public Health health() {
        try {
            return client.ping(RequestOptions.DEFAULT)
                    ? Health.up().build()
                    : Health.down().build();
        } catch (IOException exception) {
            return Health.down().build();
        }
    }
}
