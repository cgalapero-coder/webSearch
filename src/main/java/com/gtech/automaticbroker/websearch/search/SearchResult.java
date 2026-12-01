package com.gtech.automaticbroker.websearch.search;

import java.util.List;

public record SearchResult(
        String site,
        String reason,
        String details,
        List<String> risks
) {
}
