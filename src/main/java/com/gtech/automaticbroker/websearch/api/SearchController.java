package com.gtech.automaticbroker.websearch.api;

import com.gtech.automaticbroker.websearch.application.SearchService;
import com.gtech.automaticbroker.websearch.search.SearchResponse;
import java.util.Arrays;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SearchController {
    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping("/api/v1/search")
    public SearchResponse search(
            @RequestParam("q") String query,
            @RequestParam(value = "limit", required = false) Integer limit,
            @RequestParam(value = "requiredTitleAny", required = false) List<String> requiredTitleAny,
            @RequestParam(value = "requiredAny", required = false) List<String> requiredAny,
            @RequestParam(value = "requiredUrlAny", required = false) List<String> requiredUrlAny
    ) {
        return searchService.search(
                query,
                parseGroups(requiredTitleAny),
                parseGroups(requiredAny),
                parseGroups(requiredUrlAny),
                limit);
    }

    private List<List<String>> parseGroups(List<String> encodedGroups) {
        return encodedGroups == null
                ? List.of()
                : encodedGroups.stream()
                        .map(group -> Arrays.stream(group.split("\\|", -1))
                                .map(String::trim)
                                .toList())
                        .toList();
    }
}
