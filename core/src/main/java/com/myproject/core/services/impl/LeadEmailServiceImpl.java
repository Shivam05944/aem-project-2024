package com.myproject.core.services.impl;

import com.day.cq.mailer.MessageGateway;
import com.day.cq.mailer.MessageGatewayService;
import com.myproject.core.models.LeadSubmissionRequest;
import com.myproject.core.services.LeadEmailService;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.mail.EmailException;
import org.apache.commons.mail.HtmlEmail;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;

@Component(service = LeadEmailService.class)
public class LeadEmailServiceImpl implements LeadEmailService {

    private static final Logger LOG = LoggerFactory.getLogger(LeadEmailServiceImpl.class);

    @Reference
    private MessageGatewayService messageGatewayService;

    @Override
    public boolean sendLeadNotifications(String referenceId, LeadSubmissionRequest req,
                                         String adminEmail, String fromEmail, boolean sendConfirmation) {
        if (messageGatewayService == null) {
            LOG.error("MessageGatewayService is unavailable; cannot send email for [ref={}].", referenceId);
            return false;
        }

        MessageGateway<HtmlEmail> gateway = messageGatewayService.getGateway(HtmlEmail.class);
        if (gateway == null) {
            LOG.error("Day CQ Mail Service is not configured; cannot send email for [ref={}].", referenceId);
            return false;
        }

        boolean adminSent = false;
        if (StringUtils.isNotBlank(adminEmail)) {
            adminSent = sendAdminAlert(gateway, referenceId, req, adminEmail.trim(), fromEmail);
        } else {
            LOG.warn("Admin Recipient Email is blank in Lead Form Configuration; skipping admin alert [ref={}].", referenceId);
        }

        boolean confirmationSent = false;
        if (sendConfirmation && StringUtils.isNotBlank(req.getEmail())) {
            confirmationSent = sendUserConfirmation(gateway, referenceId, req, fromEmail);
        }

        return adminSent || (StringUtils.isBlank(adminEmail) && confirmationSent);
    }

    private boolean sendAdminAlert(MessageGateway<HtmlEmail> gateway, String referenceId,
                                   LeadSubmissionRequest req, String adminEmail, String fromEmail) {
        try {
            HtmlEmail email = new HtmlEmail();
            email.setCharset(StandardCharsets.UTF_8.name());
            if (StringUtils.isNotBlank(fromEmail)) {
                email.setFrom(fromEmail.trim());
            }
            email.addTo(adminEmail);

            String replyTo = sanitizeHeader(req.getEmail());
            if (StringUtils.isNotBlank(replyTo)) {
                email.addReplyTo(replyTo);
            }

            String safeTopic = StringUtils.defaultIfBlank(sanitizeHeader(req.getTopic()), "General");
            email.setSubject("New Lead Inquiry [" + referenceId + "] - " + safeTopic);

            String safeName = escapeHtml(req.getFullName());
            String safeEmail = escapeHtml(req.getEmail());
            String safeCompany = escapeHtml(StringUtils.defaultIfBlank(req.getCompany(), "-"));
            String safeTopicHtml = escapeHtml(safeTopic);
            String safeMessageHtml = escapeHtml(req.getMessage()).replace("\n", "<br/>");

            String htmlBody = "<div style=\"font-family:Arial,sans-serif;color:#111827;line-height:1.5;\">"
                    + "<h2>New Lead Submission</h2>"
                    + "<p><strong>Reference:</strong> " + escapeHtml(referenceId) + "</p>"
                    + "<p><strong>Name:</strong> " + safeName + "</p>"
                    + "<p><strong>Email:</strong> " + safeEmail + "</p>"
                    + "<p><strong>Company:</strong> " + safeCompany + "</p>"
                    + "<p><strong>Topic:</strong> " + safeTopicHtml + "</p>"
                    + "<hr/><p><strong>Message:</strong><br/>" + safeMessageHtml + "</p>"
                    + "</div>";

            String textBody = "New Lead Submission\n"
                    + "Reference: " + referenceId + "\n"
                    + "Name: " + StringUtils.trimToEmpty(req.getFullName()) + "\n"
                    + "Email: " + StringUtils.trimToEmpty(req.getEmail()) + "\n"
                    + "Company: " + StringUtils.defaultIfBlank(StringUtils.trimToEmpty(req.getCompany()), "-") + "\n"
                    + "Topic: " + safeTopic + "\n\n"
                    + "Message:\n" + StringUtils.trimToEmpty(req.getMessage());

            email.setHtmlMsg(htmlBody);
            email.setTextMsg(textBody);

            gateway.send(email);
            return true;
        } catch (EmailException | RuntimeException e) {
            LOG.error("Failed to send admin lead alert [ref={}]: {}", referenceId, e.getMessage(), e);
            return false;
        }
    }

    private boolean sendUserConfirmation(MessageGateway<HtmlEmail> gateway, String referenceId,
                                         LeadSubmissionRequest req, String fromEmail) {
        try {
            HtmlEmail email = new HtmlEmail();
            email.setCharset(StandardCharsets.UTF_8.name());
            if (StringUtils.isNotBlank(fromEmail)) {
                email.setFrom(fromEmail.trim());
            }
            email.addTo(sanitizeHeader(req.getEmail()));
            email.setSubject("We received your inquiry [" + referenceId + "]");

            String safeName = escapeHtml(req.getFullName());
            String htmlBody = "<div style=\"font-family:Arial,sans-serif;color:#111827;line-height:1.5;\">"
                    + "<p>Hi " + safeName + ",</p>"
                    + "<p>Thank you for reaching out. We have received your inquiry and our team will get back to you soon.</p>"
                    + "<p><strong>Reference ID:</strong> " + escapeHtml(referenceId) + "</p>"
                    + "</div>";

            String textBody = "Hi " + StringUtils.trimToEmpty(req.getFullName()) + ",\n\n"
                    + "Thank you for reaching out. We have received your inquiry and our team will get back to you soon.\n"
                    + "Reference ID: " + referenceId;

            email.setHtmlMsg(htmlBody);
            email.setTextMsg(textBody);

            gateway.send(email);
            return true;
        } catch (EmailException | RuntimeException e) {
            LOG.warn("Failed to send user confirmation email [ref={}]: {}", referenceId, e.getMessage());
            return false;
        }
    }

    private String sanitizeHeader(String value) {
        return StringUtils.trimToEmpty(value).replaceAll("[\\r\\n]+", " ");
    }

    private String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}