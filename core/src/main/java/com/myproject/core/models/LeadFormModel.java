package com.myproject.core.models;

import com.adobe.cq.export.json.ComponentExporter;
import com.adobe.cq.export.json.ExporterConstants;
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
import java.util.List;

@Model(
        adaptables = SlingHttpServletRequest.class,
        adapters = { LeadFormModel.class, ComponentExporter.class },
        resourceType = LeadFormModel.RESOURCE_TYPE,
        defaultInjectionStrategy = DefaultInjectionStrategy.OPTIONAL
)
@Exporter(
        name = ExporterConstants.SLING_MODEL_EXPORTER_NAME,
        extensions = ExporterConstants.SLING_MODEL_EXTENSION
)
public class LeadFormModel implements ComponentExporter {

    public static final String RESOURCE_TYPE = "myproject/components/lead-form";

    @SlingObject
    private Resource currentResource;

    @ValueMapValue
    @Default(values = "Start a Conversation")
    private String heading;

    @ValueMapValue
    @Default(values = "Tell us about your project and our team will get back to you.")
    private String subtitle;

    @ValueMapValue
    @Default(values = "Send Inquiry")
    private String submitLabel;

    @ValueMapValue
    @Default(values = "Thanks! Your inquiry has been received.")
    private String successMessage;

    @ValueMapValue
    @Default(values = "I agree to be contacted regarding this inquiry.")
    private String consentLabel;

    @ChildResource(name = "topics")
    private List<LeadTopicOption> topics;

    private String componentId;

    @PostConstruct
    protected void init() {
        String path = currentResource != null ? currentResource.getPath() : "lead-form";
        this.componentId = "leadform-" + StringUtils.substring(DigestUtils.sha256Hex(path), 0, 10);
    }

    public String getId() { return componentId; }
    public String getHeading() { return heading; }
    public String getSubtitle() { return subtitle; }
    public String getSubmitLabel() { return submitLabel; }
    public String getSuccessMessage() { return successMessage; }
    public String getConsentLabel() { return consentLabel; }

    public List<LeadTopicOption> getTopics() {
        return topics != null ? Collections.unmodifiableList(topics) : Collections.emptyList();
    }

    public String getEndpointUrl() {
        return currentResource != null ? currentResource.getPath() + ".submit.json" : "";
    }

    @Override
    public String getExportedType() {
        return RESOURCE_TYPE;
    }
}