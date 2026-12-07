package com.gtech.automaticbroker.websearch.search;

import com.gtech.automaticbroker.websearch.config.SearchProperties;
import org.junit.jupiter.api.Test;
import org.opensearch.OpenSearchStatusException;
import org.opensearch.action.search.SearchRequest;
import org.opensearch.client.RequestOptions;
import org.opensearch.client.RestHighLevelClient;
import org.opensearch.rest.RestStatus;

import java.io.IOException;
import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentCaptor.forClass;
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

    @Test
    void multiMatchFieldsSerializeBoostsSeparately() throws Exception {
        RestHighLevelClient client = mock(RestHighLevelClient.class);
        when(client.search(any(SearchRequest.class), eq(RequestOptions.DEFAULT)))
                .thenThrow(new IOException("stop after capturing request"));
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

        assertThatThrownBy(() -> index.search("query", 5))
                .isInstanceOf(SearchException.class);

        var requestCaptor = forClass(SearchRequest.class);
        org.mockito.Mockito.verify(client).search(requestCaptor.capture(), eq(RequestOptions.DEFAULT));
        String request = requestCaptor.getValue().source().toString();
        assertThat(request)
                .contains("\"title^4.0\"")
                .contains("\"content\"")
                .doesNotContain("title^2^1.0");
    }
}
