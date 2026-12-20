package com.myproject.core.services.impl;

import com.myproject.core.config.LeadFormConfig;
import com.myproject.core.models.LeadSubmissionRequest;
import com.myproject.core.models.LeadSubmissionResponse;
import com.myproject.core.services.LeadEmailService;
import com.myproject.core.services.LeadFormService;
import com.myproject.core.services.LeadRepositoryService;
import org.apache.commons.lang3.StringUtils;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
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

    @Reference
    private LeadRepositoryService leadRepositoryService;

    @Reference
    private LeadEmailService leadEmailService;

    private int maxMessageLength = 1500;
    private int rateWindowSeconds = 60;
    private int maxRequestsPerWindow = 5;
    private boolean enableHoneypot = true;
    private boolean enableDatabaseSave = true;
    private String dataSourceName = "myproject-leads-ds";
    private boolean enableEmailNotification = true;
    private String adminEmail = "";
    private String fromEmail = "";
    private boolean sendConfirmationEmail = false;

    @Activate
    @Modified
    protected void activate(LeadFormConfig config) {
        this.maxMessageLength = Math.max(100, config.maxMessageLength());
        this.rateWindowSeconds = Math.max(10, config.rateWindowSeconds());
        this.maxRequestsPerWindow = Math.max(1, config.maxRequestsPerWindow());
        this.enableHoneypot = config.enableHoneypot();
        this.enableDatabaseSave = config.enableDatabaseSave();
        this.dataSourceName = StringUtils.trimToEmpty(config.dataSourceName());
        this.enableEmailNotification = config.enableEmailNotification();
        this.adminEmail = StringUtils.trimToEmpty(config.adminEmail());
        this.fromEmail = StringUtils.trimToEmpty(config.fromEmail());
        this.sendConfirmationEmail = config.sendConfirmationEmail();
        this.requestLog.clear();
    }

    @Override
    public LeadSubmissionResponse processSubmission(LeadSubmissionRequest req, String clientIp,
                                                    Set<String> allowedTopics, String successMessage) {
        if (req == null) {
            return LeadSubmissionResponse.error(400, "Invalid request payload.");
        }

        if (enableHoneypot && StringUtils.isNotBlank(req.getWebsite())) {
            LOG.info("Honeypot triggered from IP {}; dropping submission.", clientIp);
            return LeadSubmissionResponse.ok(generateReferenceId(), successMessage);
        }

        String safeIp = StringUtils.defaultIfBlank(clientIp, "unknown");
        if (isRateLimited(safeIp)) {
            return LeadSubmissionResponse.error(429, "Too many submissions. Please wait a minute and try again.");
        }

        Map<String, String> errors = validate(req, allowedTopics);
        if (!errors.isEmpty()) {
            return LeadSubmissionResponse.validationError(errors);
        }

        String referenceId = generateReferenceId();

        if (enableDatabaseSave) {
            boolean saved = leadRepositoryService.saveLead(dataSourceName, referenceId, req, safeIp);
            if (!saved) {
                return LeadSubmissionResponse.error(500, "Unable to save your inquiry right now. Please try again later.");
            }
        }

        if (enableEmailNotification) {
            boolean emailSent = leadEmailService.sendLeadNotifications(
                    referenceId, req, adminEmail, fromEmail, sendConfirmationEmail);

            if (enableDatabaseSave) {
                leadRepositoryService.markEmailSent(dataSourceName, referenceId, emailSent);
            } else if (!emailSent) {
                return LeadSubmissionResponse.error(500, "Unable to send your inquiry right now. Please try again later.");
            }
        }

        LOG.info("Lead processed [ref={}]: dbSaved={}, emailAttempted={}",
                referenceId, enableDatabaseSave, enableEmailNotification);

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