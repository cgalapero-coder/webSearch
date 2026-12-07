package com.gtech.automaticbroker.websearch.search;

import com.gtech.automaticbroker.websearch.config.SearchProperties;
import org.opensearch.OpenSearchStatusException;
import org.opensearch.action.search.SearchRequest;
import org.opensearch.action.search.SearchResponse;
import org.opensearch.client.RequestOptions;
import org.opensearch.client.RestHighLevelClient;
import org.opensearch.index.query.BoolQueryBuilder;
import org.opensearch.index.query.MultiMatchQueryBuilder;
import org.opensearch.index.query.QueryBuilder;
import org.opensearch.index.query.QueryBuilders;
import org.opensearch.rest.RestStatus;
import org.opensearch.search.SearchHit;
import org.opensearch.search.builder.SearchSourceBuilder;
import org.opensearch.search.fetch.subphase.highlight.HighlightBuilder;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Repository
public class OpenSearchIndex implements SearchIndex {
    private final RestHighLevelClient client;
    private final SearchProperties properties;

    public OpenSearchIndex(RestHighLevelClient client, SearchProperties properties) {
        this.client = client;
        this.properties = properties;
    }

    @Override
    public List<SearchResult> search(String query, int limit) {
        return search(query, List.of(), List.of(), limit);
    }

    @Override
    public List<SearchResult> search(String query, List<List<String>> requiredAnyGroups, int limit) {
        return search(query, List.of(), requiredAnyGroups, limit);
    }

    @Override
    public List<SearchResult> search(
            String query,
            List<List<String>> requiredTitleAnyGroups,
            List<List<String>> requiredAnyGroups,
            int limit) {
        return search(query, requiredTitleAnyGroups, requiredAnyGroups, List.of(), limit);
    }

    @Override
    public List<SearchResult> search(
            String query,
            List<List<String>> requiredTitleAnyGroups,
            List<List<String>> requiredAnyGroups,
            List<List<String>> requiredUrlAnyGroups,
            int limit) {
        SearchSourceBuilder source = new SearchSourceBuilder()
                .query(buildQuery(query, requiredTitleAnyGroups, requiredAnyGroups, requiredUrlAnyGroups))
                .size(limit)
                .highlighter(new HighlightBuilder()
                        .field("content")
                        .numOfFragments(1)
                        .fragmentSize(properties.excerptLength()));

        try {
            SearchResponse response = client.search(
                    new SearchRequest(properties.indexName()).source(source),
                    RequestOptions.DEFAULT
            );
            List<SearchResult> results = new ArrayList<>();
            for (SearchHit hit : response.getHits().getHits()) {
                SearchResult result = toResult(hit);
                if (result != null) {
                    results.add(result);
                }
            }
            return List.copyOf(results);
        } catch (OpenSearchStatusException exception) {
            if (exception.status() == RestStatus.NOT_FOUND) {
                return List.of();
            }
            throw new SearchException("The local search index could not complete the query", exception);
        } catch (IOException | RuntimeException exception) {
            throw new SearchException("The local search index could not complete the query", exception);
        }
    }

    private QueryBuilder buildQuery(
            String query,
            List<List<String>> requiredTitleAnyGroups,
            List<List<String>> requiredAnyGroups,
            List<List<String>> requiredUrlAnyGroups) {
        QueryBuilder rankedText = QueryBuilders.multiMatchQuery(query)
                .field("title", 4.0f)
                .field("content", 1.0f)
                .type(MultiMatchQueryBuilder.Type.BEST_FIELDS)
                .minimumShouldMatch("2");
        boolean hasTitleGroups = requiredTitleAnyGroups != null && !requiredTitleAnyGroups.isEmpty();
        boolean hasAnyGroups = requiredAnyGroups != null && !requiredAnyGroups.isEmpty();
        boolean hasUrlGroups = requiredUrlAnyGroups != null && !requiredUrlAnyGroups.isEmpty();
        if (!hasTitleGroups && !hasAnyGroups && !hasUrlGroups) {
            return rankedText;
        }

        BoolQueryBuilder allGroups = QueryBuilders.boolQuery();
        if (hasTitleGroups) {
            for (List<String> group : requiredTitleAnyGroups) {
                allGroups.must(phraseAlternatives(group, true));
            }
        }
        if (hasAnyGroups) {
            for (List<String> group : requiredAnyGroups) {
                allGroups.must(phraseAlternatives(group, false));
            }
        }
        if (hasUrlGroups) {
            for (List<String> group : requiredUrlAnyGroups) {
                allGroups.must(urlPhraseAlternatives(group));
            }
        }
        allGroups.should(rankedText);
        return allGroups;
    }

    private BoolQueryBuilder urlPhraseAlternatives(List<String> phrases) {
        BoolQueryBuilder alternatives = QueryBuilders.boolQuery();
        for (String phrase : phrases) {
            alternatives.should(QueryBuilders.matchPhraseQuery("url", phrase));
        }
        alternatives.minimumShouldMatch(1);
        return alternatives;
    }

    private BoolQueryBuilder phraseAlternatives(List<String> phrases, boolean titleOnly) {
        BoolQueryBuilder alternatives = QueryBuilders.boolQuery();
        for (String phrase : phrases) {
            alternatives.should(QueryBuilders.matchPhraseQuery("title", phrase).boost(6.0f));
            if (!titleOnly) {
                alternatives.should(QueryBuilders.matchPhraseQuery("content", phrase));
            }
        }
        alternatives.minimumShouldMatch(1);
        return alternatives;
    }

    private SearchResult toResult(SearchHit hit) {
        Map<String, Object> source = hit.getSourceAsMap();
        String url = stringValue(source.get("url"));
        if (url.isBlank()) {
            return null;
        }

        String title = stringValue(source.get("title"));
        String details = highlightedExcerpt(hit);
        if (details.isBlank()) {
            details = excerpt(stringValue(source.get("content")));
        }
        String reason = title.isBlank()
                ? "Coincidencia textual en el contenido indexado."
                : "Página indexada con el título: " + title;

        return new SearchResult(url, reason, details, List.of());
    }

    private String highlightedExcerpt(SearchHit hit) {
        var highlight = hit.getHighlightFields().get("content");
        if (highlight == null || highlight.getFragments().length == 0) {
            return "";
        }
        return excerpt(highlight.getFragments()[0].string().replaceAll("<[^>]*>", ""));
    }

    private String excerpt(String content) {
        String normalized = content.replaceAll("\\s+", " ").trim();
        if (normalized.length() <= properties.excerptLength()) {
            return normalized;
        }
        return normalized.substring(0, properties.excerptLength()).stripTrailing() + "…";
    }

    private String stringValue(Object value) {
        return value instanceof String text ? text : "";
    }
}
