package com.gtech.automaticbroker.websearch.application;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.gtech.automaticbroker.websearch.config.SearchProperties;
import com.gtech.automaticbroker.websearch.search.SearchIndex;
import com.gtech.automaticbroker.websearch.search.SearchResult;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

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

    @Test
    void logsQueryAndResultDetailsWithoutExcerpts() {
        Logger logger = (Logger) LoggerFactory.getLogger(SearchService.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try {
            service.search("ETFs de Europa", null);

            assertThat(appender.list)
                    .extracting(ILoggingEvent::getFormattedMessage)
                    .containsExactly(
                            "Búsqueda completada: query='ETFs de Europa'; requiredTitleAnyGroups=[]; requiredAnyGroups=[]; 1 sitio encontrado; tema: ETFs Europa",
                            "Resultado de búsqueda: site='https://example.org/page'; "
                                    + "reason='Página indexada con el título: Example'"
                    )
                    .doesNotContain("texto encontrado");
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }

    @Test
    void logsZeroResultsForEmptySearchResults() {
        SearchIndex emptyIndex = (query, limit) -> List.of();
        SearchService emptySearchService = new SearchService(emptyIndex, new SearchProperties(
                URI.create("http://127.0.0.1:9200"),
                "nutch",
                5,
                20,
                300,
                500,
                1000,
                1000
        ));
        Logger logger = (Logger) LoggerFactory.getLogger(SearchService.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try {
            emptySearchService.search("mercado", null);

            assertThat(appender.list)
                    .singleElement()
                    .extracting(ILoggingEvent::getFormattedMessage)
                    .asString()
                    .isEqualTo("Búsqueda completada: query='mercado'; requiredTitleAnyGroups=[]; requiredAnyGroups=[]; "
                            + "0 sitios encontrados; tema: mercado");
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }
}
