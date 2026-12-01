package com.gtech.automaticbroker.websearch.search;

import com.gtech.automaticbroker.websearch.config.SearchProperties;
import org.junit.jupiter.api.Test;
import org.opensearch.OpenSearchStatusException;
import org.opensearch.action.search.SearchRequest;
import org.opensearch.client.RequestOptions;
import org.opensearch.client.RestHighLevelClient;
import org.opensearch.rest.RestStatus;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OpenSearchIndexTest {
    @Test
    void missingIndexReturnsNoResults() throws Exception {
        RestHighLevelClient client = mock(RestHighLevelClient.class);
        when(client.search(any(SearchRequest.class), eq(RequestOptions.DEFAULT)))
                .thenThrow(new OpenSearchStatusException("index missing", RestStatus.NOT_FOUND));
        OpenSearchIndex index = new OpenSearchIndex(client, new SearchProperties(
                URI.create("http://127.0.0.1:9200"),
                "nutch",
                5,
                20,
                300,
                500,
                1000,
                1000
        ));

        assertThat(index.search("query", 5)).isEmpty();
    }
}
