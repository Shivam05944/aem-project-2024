package com.myproject.core.models;

import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.models.annotations.Default;
import org.apache.sling.models.annotations.DefaultInjectionStrategy;
import org.apache.sling.models.annotations.Model;
import org.apache.sling.models.annotations.injectorspecific.ValueMapValue;

@Model(adaptables = Resource.class, defaultInjectionStrategy = DefaultInjectionStrategy.OPTIONAL)
public class PortfolioItem {

    @ValueMapValue
    private String title;

    @ValueMapValue
    private String category;

    @ValueMapValue
    private String summary;

    @ValueMapValue
    private String imagePath;

    @ValueMapValue
    private String imageAlt;

    @ValueMapValue
    @Default(values = "View Case Study")
    private String ctaLabel;

    @ValueMapValue
    private String ctaLink;

    public String getTitle() {
        return title;
    }

    public String getCategory() {
        return category;
    }

    public String getCategoryKey() {
        return StringUtils.isNotBlank(category)
                ? category.trim().toLowerCase().replaceAll("[^a-z0-9]+", "-")
                : "uncategorized";
    }

    public String getSummary() {
        return summary;
    }

    public String getImagePath() {
        return imagePath;
    }

    public String getImageAlt() {
        return StringUtils.defaultIfBlank(imageAlt, title);
    }

    public String getCtaLabel() {
        return ctaLabel;
    }

    public String getResolvedCtaLink() {
        if (StringUtils.isBlank(ctaLink)) {
            return null;
        }
        if (ctaLink.startsWith("/content/") && !ctaLink.endsWith(".html")) {
            return ctaLink + ".html";
        }
        return ctaLink;
    }

    public boolean isExternalLink() {
        return StringUtils.startsWithAny(ctaLink, "http://", "https://");
    }
}