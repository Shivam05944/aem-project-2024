package com.myproject.core.services;

import com.myproject.core.models.LeadSubmissionRequest;
import com.myproject.core.models.LeadSubmissionResponse;

import java.util.Set;

public interface LeadFormService {
    LeadSubmissionResponse processSubmission(LeadSubmissionRequest request, String clientIp,
                                             Set<String> allowedTopics, String successMessage);
}