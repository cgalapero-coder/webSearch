package com.gtech.automaticbroker.websearch.api;

import com.gtech.automaticbroker.websearch.application.SearchService;
import com.gtech.automaticbroker.websearch.search.SearchResponse;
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
            @RequestParam(value = "limit", required = false) Integer limit
    ) {
        return searchService.search(query, limit);
    }
}
