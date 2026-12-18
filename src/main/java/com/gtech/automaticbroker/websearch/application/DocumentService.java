package com.gtech.automaticbroker.websearch.application;

import com.gtech.automaticbroker.websearch.application.SearchService.InvalidSearchRequestException;
import com.gtech.automaticbroker.websearch.config.DocumentProperties;
import com.gtech.automaticbroker.websearch.search.DocumentIndex;
import com.gtech.automaticbroker.websearch.search.IndexedDocument;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Returns the full indexed text of one URL, so callers can read more than a search excerpt. */
@Service
public class DocumentService {
    static final int MAX_URL_LENGTH = 2048;

    private final DocumentIndex index;
    private final DocumentProperties properties;

    public DocumentService(DocumentIndex index, DocumentProperties properties) {
        this.index = index;
        this.properties = properties;
    }

    public DocumentResponse find(String url) {
        String requested = validated(url);
        IndexedDocument document = index.findByUrl(requested)
                .or(() -> alternative(requested).flatMap(index::findByUrl))
                .orElseThrow(DocumentNotFoundException::new);
        String content = document.content() == null ? "" : document.content();
        boolean truncated = content.length() > properties.maxLength();
        return new DocumentResponse(document.url(), blankToNull(document.title()),
                truncated ? content.substring(0, properties.maxLength()) : content, content.length(), truncated,
                document.indexedAt());
    }

    private static String validated(String url) {
        if (url == null || url.isBlank() || url.length() > MAX_URL_LENGTH) {
            throw new InvalidSearchRequestException("url must be an absolute HTTP(S) URL of at most "
                    + MAX_URL_LENGTH + " characters");
        }
        try {
            URI uri = new URI(url.trim());
            String scheme = uri.getScheme();
            if (!("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) || uri.getHost() == null) {
                throw new InvalidSearchRequestException("url must be an absolute HTTP(S) URL");
            }
        } catch (URISyntaxException exception) {
            throw new InvalidSearchRequestException("url must be an absolute HTTP(S) URL");
        }
        return url.trim();
    }

    /** Nutch may have indexed the URL with or without its trailing slash. */
    private static Optional<String> alternative(String url) {
        if (url.contains("?") || url.contains("#")) return Optional.empty();
        return Optional.of(url.endsWith("/") ? url.substring(0, url.length() - 1) : url + "/");
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    /** {@code contentLength} is the length of the indexed text before any truncation. */
    public record DocumentResponse(String url, String title, String content, int contentLength, boolean truncated,
                                   Instant indexedAt) {
    }

    public static class DocumentNotFoundException extends RuntimeException {
        public DocumentNotFoundException() {
            super("The URL is not in the local search index");
        }
    }
}
