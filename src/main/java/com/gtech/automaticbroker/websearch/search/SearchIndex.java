package com.gtech.automaticbroker.websearch.search;

import java.util.List;

public interface SearchIndex {
    List<SearchResult> search(String query, int limit);

    default List<SearchResult> search(String query, List<List<String>> requiredAnyGroups, int limit) {
        return search(query, List.of(), requiredAnyGroups, limit);
    }

    default List<SearchResult> search(
            String query,
            List<List<String>> requiredTitleAnyGroups,
            List<List<String>> requiredAnyGroups,
            int limit) {
        return search(query, requiredTitleAnyGroups, requiredAnyGroups, List.of(), limit);
    }

    default List<SearchResult> search(
            String query,
            List<List<String>> requiredTitleAnyGroups,
            List<List<String>> requiredAnyGroups,
            List<List<String>> requiredUrlAnyGroups,
            int limit) {
        if ((requiredTitleAnyGroups != null && !requiredTitleAnyGroups.isEmpty())
                || (requiredAnyGroups != null && !requiredAnyGroups.isEmpty())
                || (requiredUrlAnyGroups != null && !requiredUrlAnyGroups.isEmpty())) {
            throw new UnsupportedOperationException("This search index does not support required term groups");
        }
        return search(query, limit);
    }
}
