package com.gtech.automaticbroker.websearch.api;

import com.gtech.automaticbroker.websearch.application.DocumentService.DocumentNotFoundException;

import com.gtech.automaticbroker.websearch.application.SearchService.InvalidSearchRequestException;
import com.gtech.automaticbroker.websearch.search.SearchException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(InvalidSearchRequestException.class)
    public ResponseEntity<ApiError> invalidRequest(InvalidSearchRequestException exception) {
        return ResponseEntity.badRequest().body(new ApiError(
                "INVALID_SEARCH_REQUEST", exception.getMessage(), Instant.now()));
    }

    @ExceptionHandler(DocumentNotFoundException.class)
    public ResponseEntity<ApiError> documentNotFound(DocumentNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(
                "DOCUMENT_NOT_FOUND", exception.getMessage(), Instant.now()));
    }

    @ExceptionHandler(SearchException.class)
    public ResponseEntity<ApiError> searchUnavailable(SearchException exception) {
        log.error("Search index query failed", exception);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(new ApiError(
                "SEARCH_INDEX_UNAVAILABLE",
                "The local search index is temporarily unavailable.",
                Instant.now()));
    }

    public record ApiError(String code, String message, Instant occurredAt) {
    }
}
