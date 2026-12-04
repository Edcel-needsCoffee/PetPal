package com.petpal.model;

import java.util.List;

/** One immutable slice of a search result. */
public record Page<T>(List<T> items, long totalCount, int offset, int pageSize) {
    public Page {
        items = List.copyOf(items);
    }
}
