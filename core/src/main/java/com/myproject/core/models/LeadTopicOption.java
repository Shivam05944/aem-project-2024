package com.myproject.core.models;

import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.models.annotations.DefaultInjectionStrategy;
import org.apache.sling.models.annotations.Model;
import org.apache.sling.models.annotations.injectorspecific.ValueMapValue;

@Model(adaptables = Resource.class, defaultInjectionStrategy = DefaultInjectionStrategy.OPTIONAL)
public class LeadTopicOption {

    @ValueMapValue
    private String label;

    @ValueMapValue
    private String value;

    public String getLabel() {
        return label;
    }

    public String getResolvedValue() {
        if (StringUtils.isNotBlank(value)) {
            return value.trim();
        }
        return StringUtils.isNotBlank(label)
                ? label.trim().toLowerCase().replaceAll("[^a-z0-9]+", "-")
                : "";
    }
}