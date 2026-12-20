package com.myproject.core.config;

import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

@ObjectClassDefinition(
        name = "My Project - Lead Form Configuration",
        description = "Runtime validation, rate limiting, database, and email settings for the Enterprise Lead Form."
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

    @AttributeDefinition(name = "Enable Database Save", description = "Persist valid submissions into the configured JDBC DataSource")
    boolean enableDatabaseSave() default true;

    @AttributeDefinition(name = "JDBC DataSource Name", description = "Must match 'Datasource Name' in Day Commons JDBC Connections Pool")
    String dataSourceName() default "myproject-leads-ds";

    @AttributeDefinition(name = "Enable Email Notification", description = "Send email via Day CQ Mail Service on valid submission")
    boolean enableEmailNotification() default true;

    @AttributeDefinition(name = "Admin Recipient Email", description = "Email address that receives new lead alerts")
    String adminEmail() default "";

    @AttributeDefinition(name = "From Email", description = "Sender email address (leave blank to use Day CQ Mail Service default)")
    String fromEmail() default "";

    @AttributeDefinition(name = "Send Confirmation Email to User", description = "Also send an acknowledgement email to the submitter")
    boolean sendConfirmationEmail() default false;
}