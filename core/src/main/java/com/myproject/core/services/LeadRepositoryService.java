package com.myproject.core.services;

import com.myproject.core.models.LeadSubmissionRequest;

public interface LeadRepositoryService {
    boolean saveLead(String dataSourceName, String referenceId, LeadSubmissionRequest request, String clientIp);
    void markEmailSent(String dataSourceName, String referenceId, boolean emailSent);
}