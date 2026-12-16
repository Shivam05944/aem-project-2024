package com.myproject.core.services.impl;

import com.day.cq.search.PredicateGroup;
import com.day.cq.search.Query;
import com.day.cq.search.QueryBuilder;
import com.day.cq.search.result.Hit;
import com.day.cq.search.result.SearchResult;
import com.day.cq.wcm.api.Page;
import com.myproject.core.models.SearchResponse;
import com.myproject.core.models.SearchResultItem;
import com.myproject.core.services.SiteSearchService;
import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ResourceResolver;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.jcr.RepositoryException;
import javax.jcr.Session;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component(service = SiteSearchService.class)
public class SiteSearchServiceImpl implements SiteSearchService {

    private static final Logger LOG = LoggerFactory.getLogger(SiteSearchServiceImpl.class);

    @Reference
    private QueryBuilder queryBuilder;

    @Override
    public SearchResponse searchPages(ResourceResolver resolver, String searchRoot, String queryText, int offset, int limit) {
        if (resolver == null || StringUtils.isBlank(searchRoot) || StringUtils.isBlank(queryText)) {
            return new SearchResponse(Collections.emptyList(), 0, offset, limit, false);
        }

        Session session = resolver.adaptTo(Session.class);
        if (session == null) {
            return new SearchResponse(Collections.emptyList(), 0, offset, limit, false);
        }

        int safeLimit = Math.max(1, Math.min(limit, 50));
        int safeOffset = Math.max(0, offset);

        Map<String, String> predicateMap = new HashMap<>();
        predicateMap.put("path", searchRoot);
        predicateMap.put("type", "cq:Page");
        predicateMap.put("fulltext", queryText.trim());
        predicateMap.put("orderby", "@jcr:score");
        predicateMap.put("orderby.sort", "desc");
        predicateMap.put("p.offset", String.valueOf(safeOffset));
        predicateMap.put("p.limit", String.valueOf(safeLimit));
        // Prevents Oak from counting every node in huge repositories
        predicateMap.put("p.guessTotal", "true");

        Query query = queryBuilder.createQuery(PredicateGroup.create(predicateMap), session);
        SearchResult result = query.getResult();

        List<SearchResultItem> items = new ArrayList<>();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");

        for (Hit hit : result.getHits()) {
            try {
                Resource pageResource = hit.getResource();
                Page page = pageResource.adaptTo(Page.class);
                if (page != null) {
                    String title = StringUtils.defaultIfBlank(page.getTitle(), page.getName());
                    String desc = StringUtils.defaultString(page.getDescription());
                    String url = resolver.map(page.getPath()) + ".html";
                    Calendar lastMod = page.getLastModified();
                    String formattedDate = lastMod != null ? dateFormat.format(lastMod.getTime()) : "";

                    items.add(new SearchResultItem(title, desc, url, formattedDate));
                }
            } catch (RepositoryException e) {
                LOG.warn("Skipping search hit due to repository error: {}", e.getMessage());
            }
        }

        return new SearchResponse(items, result.getTotalMatches(), safeOffset, safeLimit, result.hasMore());
    }
}