package com.gtech.automaticbroker.websearch.api;

import com.gtech.automaticbroker.websearch.application.DocumentService;
import com.gtech.automaticbroker.websearch.application.DocumentService.DocumentResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DocumentController {
    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping("/api/v1/documents")
    public DocumentResponse document(@RequestParam("url") String url) {
        return documentService.find(url);
    }
}
