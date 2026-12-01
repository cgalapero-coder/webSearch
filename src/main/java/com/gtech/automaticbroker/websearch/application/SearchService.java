package com.gtech.automaticbroker.websearch.application;

import com.gtech.automaticbroker.websearch.config.SearchProperties;
import com.gtech.automaticbroker.websearch.search.SearchIndex;
import com.gtech.automaticbroker.websearch.search.SearchResponse;
import org.springframework.stereotype.Service;

@Service
public class SearchService {
    private final SearchIndex index;
    private final SearchProperties properties;

    public SearchService(SearchIndex index, SearchProperties properties) {
        this.index = index;
        this.properties = properties;
    }

    public SearchResponse search(String query, Integer requestedLimit) {
        if (query == null || query.isBlank()) {
            throw new InvalidSearchRequestException("q must not be blank");
        }
        if (query.length() > properties.maxQueryLength()) {
            throw new InvalidSearchRequestException(
                    "q exceeds the maximum length of " + properties.maxQueryLength());
        }
        int limit = requestedLimit == null ? properties.defaultLimit() : requestedLimit;
        if (limit < 1 || limit > properties.maxLimit()) {
            throw new InvalidSearchRequestException(
                    "limit must be between 1 and " + properties.maxLimit());
        }
        return new SearchResponse(index.search(query.trim(), limit));
    }

    public static class InvalidSearchRequestException extends RuntimeException {
        public InvalidSearchRequestException(String message) {
            super(message);
        }
    }
}
