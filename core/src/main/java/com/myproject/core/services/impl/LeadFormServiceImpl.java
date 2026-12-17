package com.myproject.core.services.impl;

import com.myproject.core.config.LeadFormConfig;
import com.myproject.core.models.LeadSubmissionRequest;
import com.myproject.core.models.LeadSubmissionResponse;
import com.myproject.core.services.LeadFormService;
import org.apache.commons.lang3.StringUtils;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.metatype.annotations.Designate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Component(service = LeadFormService.class, immediate = true)
@Designate(ocd = LeadFormConfig.class)
public class LeadFormServiceImpl implements LeadFormService {

    private static final Logger LOG = LoggerFactory.getLogger(LeadFormServiceImpl.class);
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final Map<String, Deque<Long>> requestLog = new ConcurrentHashMap<>();

    private int maxMessageLength = 1500;
    private int rateWindowSeconds = 60;
    private int maxRequestsPerWindow = 5;
    private boolean enableHoneypot = true;

    @Activate
    @Modified
    protected void activate(LeadFormConfig config) {
        this.maxMessageLength = Math.max(100, config.maxMessageLength());
        this.rateWindowSeconds = Math.max(10, config.rateWindowSeconds());
        this.maxRequestsPerWindow = Math.max(1, config.maxRequestsPerWindow());
        this.enableHoneypot = config.enableHoneypot();
        this.requestLog.clear();
    }

    @Override
    public LeadSubmissionResponse processSubmission(LeadSubmissionRequest req, String clientIp,
                                                    Set<String> allowedTopics, String successMessage) {
        if (req == null) {
            return LeadSubmissionResponse.error(400, "Invalid request payload.");
        }

        // Silently succeed for bots that fill the hidden honeypot field
        if (enableHoneypot && StringUtils.isNotBlank(req.getWebsite())) {
            LOG.info("Honeypot triggered from IP {}; dropping submission.", clientIp);
            return LeadSubmissionResponse.ok(generateReferenceId(), successMessage);
        }

        // In-memory limiter suits single-node / demo setups; use CDN/WAF or shared store across clusters
        if (isRateLimited(StringUtils.defaultIfBlank(clientIp, "unknown"))) {
            return LeadSubmissionResponse.error(429, "Too many submissions. Please wait a minute and try again.");
        }

        Map<String, String> errors = validate(req, allowedTopics);
        if (!errors.isEmpty()) {
            return LeadSubmissionResponse.validationError(errors);
        }

        String referenceId = generateReferenceId();
        // Production hook: forward to CRM webhook, queue, or MessageGatewayService email gateway
        LOG.info("Lead accepted [ref={}]: topic='{}', companyPresent={}, emailDomain='{}'",
                referenceId,
                StringUtils.defaultIfBlank(req.getTopic(), "general"),
                StringUtils.isNotBlank(req.getCompany()),
                StringUtils.substringAfter(req.getEmail().trim(), "@"));

        return LeadSubmissionResponse.ok(referenceId, successMessage);
    }

    private Map<String, String> validate(LeadSubmissionRequest req, Set<String> allowedTopics) {
        Map<String, String> errors = new LinkedHashMap<>();

        String fullName = StringUtils.trimToEmpty(req.getFullName());
        if (fullName.length() < 2 || fullName.length() > 100) {
            errors.put("fullName", "Enter your full name (2–100 characters).");
        }

        String email = StringUtils.trimToEmpty(req.getEmail());
        if (email.isEmpty() || email.length() > 150 || !EMAIL_PATTERN.matcher(email).matches()) {
            errors.put("email", "Enter a valid email address.");
        }

        if (StringUtils.length(StringUtils.trimToEmpty(req.getCompany())) > 100) {
            errors.put("company", "Company name cannot exceed 100 characters.");
        }

        String topic = StringUtils.trimToEmpty(req.getTopic());
        if (!topic.isEmpty() && allowedTopics != null && !allowedTopics.isEmpty() && !allowedTopics.contains(topic)) {
            errors.put("topic", "Select a valid inquiry topic.");
        }

        String message = StringUtils.trimToEmpty(req.getMessage());
        if (message.length() < 10 || message.length() > maxMessageLength) {
            errors.put("message", "Message must be between 10 and " + maxMessageLength + " characters.");
        }

        if (!req.isConsent()) {
            errors.put("consent", "Please confirm consent before submitting.");
        }

        return errors;
    }

    private boolean isRateLimited(String clientIp) {
        Deque<Long> timestamps = requestLog.computeIfAbsent(clientIp, k -> new ArrayDeque<>());
        long now = System.currentTimeMillis();
        long cutoff = now - (rateWindowSeconds * 1000L);

        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst() < cutoff) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxRequestsPerWindow) {
                return true;
            }
            timestamps.addLast(now);
            return false;
        }
    }

    private String generateReferenceId() {
        return "REF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }
}