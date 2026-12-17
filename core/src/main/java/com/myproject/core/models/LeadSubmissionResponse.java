package com.myproject.core.models;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Collections;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class LeadSubmissionResponse {

    private final boolean success;
    private final String referenceId;
    private final String message;
    private final Map<String, String> fieldErrors;
    private final int httpStatus;

    private LeadSubmissionResponse(boolean success, String referenceId, String message,
                                   Map<String, String> fieldErrors, int httpStatus) {
        this.success = success;
        this.referenceId = referenceId;
        this.message = message;
        this.fieldErrors = fieldErrors != null ? Collections.unmodifiableMap(fieldErrors) : null;
        this.httpStatus = httpStatus;
    }

    public static LeadSubmissionResponse ok(String referenceId, String message) {
        return new LeadSubmissionResponse(true, referenceId, message, null, 200);
    }

    public static LeadSubmissionResponse validationError(Map<String, String> fieldErrors) {
        return new LeadSubmissionResponse(false, null, "Please fix the highlighted fields.", fieldErrors, 400);
    }

    public static LeadSubmissionResponse error(int status, String message) {
        return new LeadSubmissionResponse(false, null, message, null, status);
    }

    public boolean isSuccess() { return success; }
    public String getReferenceId() { return referenceId; }
    public String getMessage() { return message; }
    public Map<String, String> getFieldErrors() { return fieldErrors; }
    public int getHttpStatus() { return httpStatus; }
}