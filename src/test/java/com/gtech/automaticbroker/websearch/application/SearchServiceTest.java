package com.gtech.automaticbroker.websearch.application;

import com.gtech.automaticbroker.websearch.config.SearchProperties;
import com.gtech.automaticbroker.websearch.search.SearchIndex;
import com.gtech.automaticbroker.websearch.search.SearchResult;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SearchServiceTest {
    private final AtomicInteger lastLimit = new AtomicInteger();
    private final SearchIndex index = (query, limit) -> {
        lastLimit.set(limit);
        return List.of(new SearchResult(
                "https://example.org/page",
                "Página indexada con el título: Example",
                "texto encontrado",
                List.of()
        ));
    };
    private final SearchService service = new SearchService(index, new SearchProperties(
            URI.create("http://127.0.0.1:9200"),
            "nutch",
            5,
            20,
            300,
            500,
            1000,
            1000
    ));

    @Test
    void trimsQueryAndUsesDefaultLimit() {
        var response = service.search("  tasas de interés  ", null);

        assertThat(lastLimit).hasValue(5);
        assertThat(response.results()).hasSize(1);
        assertThat(response.results().getFirst().site()).isEqualTo("https://example.org/page");
        assertThat(response.results().getFirst().risks()).isEmpty();
    }

    @Test
    void acceptsConfiguredLimitWithinRange() {
        service.search("mercado", 12);

        assertThat(lastLimit).hasValue(12);
    }

    @Test
    void rejectsBlankQuery() {
        assertThatThrownBy(() -> service.search("  ", null))
                .isInstanceOf(SearchService.InvalidSearchRequestException.class)
                .hasMessage("q must not be blank");
    }

    @Test
    void rejectsLimitAboveMaximum() {
        assertThatThrownBy(() -> service.search("mercado", 21))
                .isInstanceOf(SearchService.InvalidSearchRequestException.class)
                .hasMessage("limit must be between 1 and 20");
    }
}
