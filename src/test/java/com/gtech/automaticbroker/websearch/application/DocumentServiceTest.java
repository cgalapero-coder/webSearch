package com.gtech.automaticbroker.websearch.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gtech.automaticbroker.websearch.application.DocumentService.DocumentNotFoundException;
import com.gtech.automaticbroker.websearch.application.SearchService.InvalidSearchRequestException;
import com.gtech.automaticbroker.websearch.config.DocumentProperties;
import com.gtech.automaticbroker.websearch.search.IndexedDocument;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DocumentServiceTest {
    private static final Instant INDEXED = Instant.parse("2026-12-07T12:11:14.463Z");

    @Test
    void returnsTheWholeIndexedTextUpToTheConfiguredLength() {
        var service = service(10, Map.of("https://example.org/list",
                new IndexedDocument("https://example.org/list", "List", "0123456789ABCDEF", INDEXED)));

        var document = service.find("https://example.org/list");

        assertThat(document.content()).isEqualTo("0123456789");
        assertThat(document.contentLength()).isEqualTo(16);
        assertThat(document.truncated()).isTrue();
        assertThat(document.indexedAt()).isEqualTo(INDEXED);
        assertThat(document.title()).isEqualTo("List");
    }

    @Test
    void triesTheUrlWithAndWithoutTrailingSlash() {
        var service = service(100, Map.of("https://example.org/news/",
                new IndexedDocument("https://example.org/news/", "", "text", null)));

        var document = service.find("https://example.org/news");

        assertThat(document.url()).isEqualTo("https://example.org/news/");
        assertThat(document.title()).isNull();
        assertThat(document.truncated()).isFalse();
    }

    @Test
    void rejectsInvalidUrlsAndReportsMissingDocuments() {
        var service = service(100, Map.of());

        assertThatThrownBy(() -> service.find("ftp://example.org/file"))
                .isInstanceOf(InvalidSearchRequestException.class);
        assertThatThrownBy(() -> service.find("not a url")).isInstanceOf(InvalidSearchRequestException.class);
        assertThatThrownBy(() -> service.find(" ")).isInstanceOf(InvalidSearchRequestException.class);
        assertThatThrownBy(() -> service.find("https://example.org/missing?x=1"))
                .isInstanceOf(DocumentNotFoundException.class);
    }

    private static DocumentService service(int maxLength, Map<String, IndexedDocument> documents) {
        return new DocumentService(url -> Optional.ofNullable(documents.get(url)), new DocumentProperties(maxLength));
    }
}
