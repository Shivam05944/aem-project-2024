package com.myproject.core.config;

import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

@ObjectClassDefinition(
        name = "My Project - Lead Form Configuration",
        description = "Runtime validation and rate-limiting settings for the Enterprise Lead Form."
)
public @interface LeadFormConfig {

    @AttributeDefinition(name = "Max Message Length", description = "Maximum allowed characters in the message field")
    int maxMessageLength() default 1500;

    @AttributeDefinition(name = "Rate Limit Window (seconds)", description = "Sliding window size per client IP")
    int rateWindowSeconds() default 60;

    @AttributeDefinition(name = "Max Requests Per Window", description = "Allowed submissions per IP within the window")
    int maxRequestsPerWindow() default 5;

    @AttributeDefinition(name = "Enable Honeypot", description = "Silently drop submissions that fill the hidden website field")
    boolean enableHoneypot() default true;
}