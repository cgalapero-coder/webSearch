package com.gtech.automaticbroker.websearch.search;

import java.util.List;

public record SearchResponse(List<SearchResult> results) {
    public SearchResponse {
        results = List.copyOf(results);
    }
}
