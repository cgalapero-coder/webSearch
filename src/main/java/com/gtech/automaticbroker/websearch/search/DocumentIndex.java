package com.gtech.automaticbroker.websearch.search;

import java.util.Optional;

public interface DocumentIndex {
    /** The document indexed under exactly this URL; empty when the URL or the index does not exist. */
    Optional<IndexedDocument> findByUrl(String url);
}
