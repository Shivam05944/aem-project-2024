package com.myproject.core.models;

import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.models.annotations.Default;
import org.apache.sling.models.annotations.DefaultInjectionStrategy;
import org.apache.sling.models.annotations.Model;
import org.apache.sling.models.annotations.injectorspecific.SlingObject;
import org.apache.sling.models.annotations.injectorspecific.ValueMapValue;

@Model(adaptables = SlingHttpServletRequest.class, defaultInjectionStrategy = DefaultInjectionStrategy.OPTIONAL)
public class SiteSearchModel {

    @SlingObject
    private Resource currentResource;

    @ValueMapValue
    @Default(values = "Search this site...")
    private String placeholder;

    @ValueMapValue
    @Default(intValues = 6)
    private int resultsPerPage;

    public String getPlaceholder() { return placeholder; }
    public int getResultsPerPage() { return resultsPerPage; }
    public String getEndpointUrl() {
        return currentResource != null ? currentResource.getPath() + ".search.json" : "";
    }
}