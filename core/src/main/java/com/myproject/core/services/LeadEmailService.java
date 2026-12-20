package com.myproject.core.services;

import com.myproject.core.models.LeadSubmissionRequest;

public interface LeadEmailService {
    boolean sendLeadNotifications(String referenceId, LeadSubmissionRequest request,
                                  String adminEmail, String fromEmail, boolean sendConfirmation);
}