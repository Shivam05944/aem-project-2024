package com.myproject.core.models.impl;

import com.adobe.cq.export.json.ComponentExporter;
import com.adobe.cq.export.json.ExporterConstants;
import com.myproject.core.models.PortfolioGrid;
import com.myproject.core.models.PortfolioItem;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.models.annotations.Default;
import org.apache.sling.models.annotations.DefaultInjectionStrategy;
import org.apache.sling.models.annotations.Exporter;
import org.apache.sling.models.annotations.Model;
import org.apache.sling.models.annotations.injectorspecific.ChildResource;
import org.apache.sling.models.annotations.injectorspecific.SlingObject;
import org.apache.sling.models.annotations.injectorspecific.ValueMapValue;

import javax.annotation.PostConstruct;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Model(
        adaptables = SlingHttpServletRequest.class,
        adapters = { PortfolioGrid.class, ComponentExporter.class },
        resourceType = PortfolioGridImpl.RESOURCE_TYPE,
        defaultInjectionStrategy = DefaultInjectionStrategy.OPTIONAL
)
@Exporter(
        name = ExporterConstants.SLING_MODEL_EXPORTER_NAME,
        extensions = ExporterConstants.SLING_MODEL_EXTENSION
)
public class PortfolioGridImpl implements PortfolioGrid {

    public static final String RESOURCE_TYPE = "myproject/components/portfolio-grid";

    @SlingObject
    private Resource currentResource;

    @ValueMapValue
    private String sectionTitle;

    @ValueMapValue
    private String sectionSubtitle;

    @ValueMapValue
    @Default(booleanValues = true)
    private boolean enableFilter;

    @ValueMapValue
    @Default(values = "All Projects")
    private String allFilterLabel;

    @ChildResource(name = "items")
    private List<PortfolioItem> items;

    private Map<String, String> categories;
    private String componentId;

    @PostConstruct
    protected void init() {
        String path = currentResource != null ? currentResource.getPath() : "portfolio";
        this.componentId = "portfolio-" + StringUtils.substring(DigestUtils.sha256Hex(path), 0, 10);

        Map<String, String> distinctCategories = new LinkedHashMap<>();
        if (items != null) {
            for (PortfolioItem item : items) {
                if (StringUtils.isNotBlank(item.getCategory())) {
                    distinctCategories.putIfAbsent(item.getCategoryKey(), item.getCategory().trim());
                }
            }
        }
        this.categories = Collections.unmodifiableMap(distinctCategories);
    }

    @Override
    public String getId() {
        return componentId;
    }

    @Override
    public String getSectionTitle() {
        return sectionTitle;
    }

    @Override
    public String getSectionSubtitle() {
        return sectionSubtitle;
    }

    @Override
    public boolean isEnableFilter() {
        return enableFilter && !categories.isEmpty();
    }

    @Override
    public String getAllFilterLabel() {
        return allFilterLabel;
    }

    @Override
    public List<PortfolioItem> getItems() {
        return items != null ? Collections.unmodifiableList(items) : Collections.emptyList();
    }

    @Override
    public Map<String, String> getCategories() {
        return categories;
    }

    @Override
    public boolean isEmpty() {
        return StringUtils.isBlank(sectionTitle) && getItems().isEmpty();
    }

    @Override
    public String getExportedType() {
        return RESOURCE_TYPE;
    }
}