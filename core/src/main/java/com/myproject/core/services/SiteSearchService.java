package com.myproject.core.services;

import com.myproject.core.models.SearchResponse;
import org.apache.sling.api.resource.ResourceResolver;

public interface SiteSearchService {
    SearchResponse searchPages(ResourceResolver resolver, String searchRoot, String queryText, int offset, int limit);
}
