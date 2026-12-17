package com.gtech.automaticbroker.websearch.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.gtech.automaticbroker.websearch.config.SearchProperties;
import java.io.IOException;
import java.net.URI;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.opensearch.OpenSearchStatusException;
import org.opensearch.action.get.GetRequest;
import org.opensearch.action.get.GetResponse;
import org.opensearch.client.RequestOptions;
import org.opensearch.client.RestHighLevelClient;
import org.opensearch.rest.RestStatus;

class OpenSearchIndexDocumentTest {
    private final RestHighLevelClient client = mock(RestHighLevelClient.class);
    private final OpenSearchIndex index = new OpenSearchIndex(client, new SearchProperties(
            URI.create("http://127.0.0.1:9200"), "nutch", 5, 20, 300, 500, 1000, 1000));

    @Test
    void readsTheDocumentStoredUnderTheUrl() throws Exception {
        GetResponse response = mock(GetResponse.class);
        when(response.isExists()).thenReturn(true);
        when(response.getSourceAsMap()).thenReturn(Map.of("url", "https://example.org/a", "title", "A",
                "content", "text", "tstamp", "2026-12-07T12:11:14.463Z"));
        when(client.get(any(GetRequest.class), eq(RequestOptions.DEFAULT))).thenReturn(response);

        var document = index.findByUrl("https://example.org/a").orElseThrow();

        assertThat(document.content()).isEqualTo("text");
        assertThat(document.indexedAt()).isEqualTo(Instant.parse("2026-12-07T12:11:14.463Z"));
    }

    @Test
    void missingDocumentsOrIndexAreEmptyAndOtherFailuresAreErrors() throws Exception {
        GetResponse missing = mock(GetResponse.class);
        when(client.get(any(GetRequest.class), eq(RequestOptions.DEFAULT))).thenReturn(missing)
                .thenThrow(new OpenSearchStatusException("no index", RestStatus.NOT_FOUND))
                .thenThrow(new IOException("down"));

        assertThat(index.findByUrl("https://example.org/a")).isEmpty();
        assertThat(index.findByUrl("https://example.org/a")).isEmpty();
        assertThatThrownBy(() -> index.findByUrl("https://example.org/a")).isInstanceOf(SearchException.class);
    }
}
