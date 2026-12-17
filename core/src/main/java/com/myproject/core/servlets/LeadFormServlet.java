package com.myproject.core.servlets;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.myproject.core.models.LeadFormModel;
import com.myproject.core.models.LeadSubmissionRequest;
import com.myproject.core.models.LeadSubmissionResponse;
import com.myproject.core.services.LeadFormService;
import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ValueMap;
import org.apache.sling.api.servlets.HttpConstants;
import org.apache.sling.api.servlets.SlingAllMethodsServlet;
import org.apache.sling.servlets.annotations.SlingServletResourceTypes;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import javax.servlet.Servlet;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

@Component(service = Servlet.class)
@SlingServletResourceTypes(
        resourceTypes = LeadFormModel.RESOURCE_TYPE,
        methods = HttpConstants.METHOD_POST,
        selectors = "submit",
        extensions = "json"
)
public class LeadFormServlet extends SlingAllMethodsServlet {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String DEFAULT_SUCCESS = "Thanks! Your inquiry has been received.";

    @Reference
    private LeadFormService leadFormService;

    @Override
    protected void doPost(SlingHttpServletRequest request, SlingHttpServletResponse response) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        LeadSubmissionRequest payload;
        try {
            payload = OBJECT_MAPPER.readValue(request.getInputStream(), LeadSubmissionRequest.class);
        } catch (IOException e) {
            LeadSubmissionResponse err = LeadSubmissionResponse.error(400, "Malformed JSON request body.");
            response.setStatus(err.getHttpStatus());
            OBJECT_MAPPER.writeValue(response.getWriter(), err);
            return;
        }

        Resource componentResource = request.getResource();
        String successMsg = componentResource.getValueMap().get("successMessage", DEFAULT_SUCCESS);
        Set<String> allowedTopics = readAllowedTopics(componentResource);

        String clientIp = extractClientIp(request);
        LeadSubmissionResponse result = leadFormService.processSubmission(payload, clientIp, allowedTopics, successMsg);

        response.setStatus(result.getHttpStatus());
        OBJECT_MAPPER.writeValue(response.getWriter(), result);
    }

    private Set<String> readAllowedTopics(Resource componentResource) {
        Resource topicsNode = componentResource.getChild("topics");
        if (topicsNode == null) {
            return Collections.emptySet();
        }
        Set<String> allowed = new HashSet<>();
        for (Resource child : topicsNode.getChildren()) {
            ValueMap vm = child.getValueMap();
            String value = vm.get("value", String.class);
            String label = vm.get("label", String.class);
            if (StringUtils.isNotBlank(value)) {
                allowed.add(value.trim());
            } else if (StringUtils.isNotBlank(label)) {
                allowed.add(label.trim().toLowerCase().replaceAll("[^a-z0-9]+", "-"));
            }
        }
        return allowed;
    }

    private String extractClientIp(SlingHttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.isNotBlank(forwarded)) {
            return StringUtils.trim(forwarded.split(",")[0]);
        }
        return request.getRemoteAddr();
    }
}