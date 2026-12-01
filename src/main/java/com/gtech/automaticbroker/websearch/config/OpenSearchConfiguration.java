package com.gtech.automaticbroker.websearch.config;

import org.apache.http.HttpHost;
import org.apache.http.client.config.RequestConfig;
import org.opensearch.client.RestClient;
import org.opensearch.client.RestHighLevelClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenSearchConfiguration {
    @Bean(destroyMethod = "close")
    public RestHighLevelClient restHighLevelClient(SearchProperties properties) {
        return new RestHighLevelClient(
                RestClient.builder(HttpHost.create(properties.opensearchUrl().toString()))
                        .setRequestConfigCallback(request -> request
                                .setConnectTimeout(properties.connectTimeoutMs())
                                .setSocketTimeout(properties.socketTimeoutMs()))
        );
    }
}
