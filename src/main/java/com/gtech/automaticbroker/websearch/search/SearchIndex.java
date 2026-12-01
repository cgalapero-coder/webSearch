package com.gtech.automaticbroker.websearch.search;

import java.util.List;

public interface SearchIndex {
    List<SearchResult> search(String query, int limit);
}
