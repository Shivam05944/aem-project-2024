package com.myproject.core.models;

import java.util.Collections;
import java.util.List;

public class SearchResponse {

    private final List<SearchResultItem> results;
    private final long totalMatches;
    private final int offset;
    private final int limit;
    private final boolean hasMore;

    public SearchResponse(List<SearchResultItem> results, long totalMatches, int offset, int limit, boolean hasMore) {
        this.results = results != null ? Collections.unmodifiableList(results) : Collections.emptyList();
        this.totalMatches = totalMatches;
        this.offset = offset;
        this.limit = limit;
        this.hasMore = hasMore;
    }

    public List<SearchResultItem> getResults() { return results; }
    public long getTotalMatches() { return totalMatches; }
    public int getOffset() { return offset; }
    public int getLimit() { return limit; }
    public boolean isHasMore() { return hasMore; }
}