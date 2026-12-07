package com.gtech.automaticbroker.websearch.application;

import com.gtech.automaticbroker.websearch.config.SearchProperties;
import com.gtech.automaticbroker.websearch.search.SearchIndex;
import com.gtech.automaticbroker.websearch.search.SearchResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SearchService {
    private static final Logger LOGGER = LoggerFactory.getLogger(SearchService.class);
    private static final Set<String> TOPIC_STOP_WORDS = Set.of(
            "a", "al", "de", "del", "el", "en", "la", "las", "los", "para", "por", "sobre",
            "and", "for", "from", "in", "of", "on", "the", "to", "with"
    );

    private final SearchIndex index;
    private final SearchProperties properties;

    public SearchService(SearchIndex index, SearchProperties properties) {
        this.index = index;
        this.properties = properties;
    }

    public SearchResponse search(String query, Integer requestedLimit) {
        return search(query, java.util.List.of(), java.util.List.of(), requestedLimit);
    }

    public SearchResponse search(
            String query, java.util.List<java.util.List<String>> requiredAnyGroups, Integer requestedLimit) {
        return search(query, java.util.List.of(), requiredAnyGroups, requestedLimit);
    }

    public SearchResponse search(
            String query,
            java.util.List<java.util.List<String>> requiredTitleAnyGroups,
            java.util.List<java.util.List<String>> requiredAnyGroups,
            Integer requestedLimit) {
        return search(query, requiredTitleAnyGroups, requiredAnyGroups, java.util.List.of(), requestedLimit);
    }

    public SearchResponse search(
            String query,
            java.util.List<java.util.List<String>> requiredTitleAnyGroups,
            java.util.List<java.util.List<String>> requiredAnyGroups,
            java.util.List<java.util.List<String>> requiredUrlAnyGroups,
            Integer requestedLimit) {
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
        String normalizedQuery = query.trim();
        java.util.List<java.util.List<String>> normalizedTitleGroups = normalizeRequiredAnyGroups(
                requiredTitleAnyGroups, "requiredTitleAny");
        java.util.List<java.util.List<String>> normalizedGroups = normalizeRequiredAnyGroups(
                requiredAnyGroups, "requiredAny");
        java.util.List<java.util.List<String>> normalizedUrlGroups = normalizeRequiredAnyGroups(
                requiredUrlAnyGroups, "requiredUrlAny");
        SearchResponse response = new SearchResponse(index.search(
                normalizedQuery, normalizedTitleGroups, normalizedGroups, normalizedUrlGroups, limit));
        int resultCount = response.results().size();
        String siteLabel = resultCount == 1 ? "sitio encontrado" : "sitios encontrados";
        // TODO: Switch these temporary search diagnostics from INFO to DEBUG after observation.
        if (normalizedUrlGroups.isEmpty()) {
            LOGGER.info("Búsqueda completada: query='{}'; requiredTitleAnyGroups={}; requiredAnyGroups={}; {} {}; tema: {}",
                    singleLine(normalizedQuery), normalizedTitleGroups, normalizedGroups,
                    resultCount, siteLabel, summarizeTopic(normalizedQuery));
        } else {
            LOGGER.info("Búsqueda completada: query='{}'; requiredTitleAnyGroups={}; requiredAnyGroups={}; "
                            + "requiredUrlAnyGroups={}; {} {}; tema: {}",
                    singleLine(normalizedQuery), normalizedTitleGroups, normalizedGroups, normalizedUrlGroups,
                    resultCount, siteLabel, summarizeTopic(normalizedQuery));
        }
        for (var result : response.results()) {
            LOGGER.info("Resultado de búsqueda: site='{}'; reason='{}'",
                    singleLine(result.site()), singleLine(result.reason()));
        }
        return response;
    }

    private java.util.List<java.util.List<String>> normalizeRequiredAnyGroups(
            java.util.List<java.util.List<String>> groups, String parameterName) {
        if (groups == null || groups.isEmpty()) {
            return java.util.List.of();
        }
        if (groups.size() > 5) {
            throw new InvalidSearchRequestException("at most 5 " + parameterName + " groups are allowed");
        }
        java.util.List<java.util.List<String>> normalized = new java.util.ArrayList<>();
        for (java.util.List<String> group : groups) {
            if (group == null || group.isEmpty() || group.size() > 30) {
                throw new InvalidSearchRequestException(
                        "each " + parameterName + " group must contain 1 to 30 alternatives");
            }
            java.util.List<String> alternatives = new java.util.ArrayList<>();
            for (String phrase : group) {
                if (phrase == null || phrase.isBlank() || phrase.length() > 80) {
                    throw new InvalidSearchRequestException(
                            parameterName + " alternatives must be non-blank and at most 80 characters");
                }
                alternatives.add(phrase.trim());
            }
            normalized.add(java.util.List.copyOf(alternatives));
        }
        return java.util.List.copyOf(normalized);
    }

    private String singleLine(String value) {
        return value.replaceAll("\\p{Cntrl}", " ");
    }

    private String summarizeTopic(String query) {
        String topic = Arrays.stream(query.split("\\s+"))
                .map(word -> word.replaceAll("^[^\\p{L}\\p{N}]+|[^\\p{L}\\p{N}-]+$", ""))
                .filter(word -> !word.isBlank())
                .filter(word -> !TOPIC_STOP_WORDS.contains(word.toLowerCase(Locale.ROOT)))
                .limit(2)
                .map(word -> word.length() > 32 ? word.substring(0, 32) : word)
                .collect(Collectors.joining(" "));
        return topic.isBlank() ? "tema general" : topic;
    }

    public static class InvalidSearchRequestException extends RuntimeException {
        public InvalidSearchRequestException(String message) {
            super(message);
        }
    }
}
