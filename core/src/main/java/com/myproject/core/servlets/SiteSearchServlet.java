package com.myproject.core.servlets;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.myproject.core.models.SearchResponse;
import com.myproject.core.services.SiteSearchService;
import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.resource.ValueMap;
import org.apache.sling.api.servlets.HttpConstants;
import org.apache.sling.api.servlets.SlingSafeMethodsServlet;
import org.apache.sling.servlets.annotations.SlingServletResourceTypes;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import javax.servlet.Servlet;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component(service = Servlet.class)
@SlingServletResourceTypes(
        resourceTypes = "myproject/components/site-search",
        methods = HttpConstants.METHOD_GET,
        selectors = "search",
        extensions = "json"
)
public class SiteSearchServlet extends SlingSafeMethodsServlet {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String DEFAULT_ROOT = "/content/myproject";

    @Reference
    private SiteSearchService siteSearchService;

    @Override
    protected void doGet(SlingHttpServletRequest request, SlingHttpServletResponse response) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        String query = request.getParameter("q");
        if (StringUtils.isBlank(query) || query.trim().length() < 2) {
            response.setStatus(SlingHttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("{\"error\":\"Query parameter 'q' must be at least 2 characters.\"}");
            return;
        }

        ValueMap props = request.getResource().getValueMap();
        String searchRoot = props.get("searchRoot", DEFAULT_ROOT);
        int defaultLimit = props.get("resultsPerPage", 6);

        int offset = parseIntOrDefault(request.getParameter("offset"), 0);
        int limit = parseIntOrDefault(request.getParameter("limit"), defaultLimit);

        SearchResponse searchResponse = siteSearchService.searchPages(
                request.getResourceResolver(), searchRoot, query, offset, limit);

        response.setStatus(SlingHttpServletResponse.SC_OK);
        OBJECT_MAPPER.writeValue(response.getWriter(), searchResponse);
    }

    private int parseIntOrDefault(String value, int defaultValue) {
        try {
            return StringUtils.isNotBlank(value) ? Integer.parseInt(value) : defaultValue;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}