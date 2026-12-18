package com.gtech.automaticbroker.websearch.search;

import java.time.Instant;

/** The text Nutch indexed for one URL; {@code indexedAt} is Nutch's fetch timestamp, null when unknown. */
public record IndexedDocument(String url, String title, String content, Instant indexedAt) {
}
