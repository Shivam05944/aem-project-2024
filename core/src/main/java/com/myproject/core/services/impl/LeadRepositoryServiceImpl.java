package com.myproject.core.services.impl;

import com.day.commons.datasource.poolservice.DataSourceNotFoundException;
import com.day.commons.datasource.poolservice.DataSourcePool;
import com.myproject.core.models.LeadSubmissionRequest;
import com.myproject.core.services.LeadRepositoryService;
import org.apache.commons.lang3.StringUtils;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

@Component(service = LeadRepositoryService.class)
public class LeadRepositoryServiceImpl implements LeadRepositoryService {

    private static final Logger LOG = LoggerFactory.getLogger(LeadRepositoryServiceImpl.class);

    private static final String INSERT_SQL =
            "INSERT INTO lead_submissions "
                    + "(reference_id, full_name, email, company, topic, message, consent, client_ip) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String UPDATE_EMAIL_STATUS_SQL =
            "UPDATE lead_submissions SET email_sent = ? WHERE reference_id = ?";

    @Reference
    private DataSourcePool dataSourcePool;

    @Override
    public boolean saveLead(String dataSourceName, String referenceId, LeadSubmissionRequest req, String clientIp) {
        if (StringUtils.isBlank(dataSourceName) || dataSourcePool == null) {
            LOG.error("JDBC DataSource '{}' is not configured or DataSourcePool is unavailable.", dataSourceName);
            return false;
        }

        try {
            DataSource dataSource = (DataSource) dataSourcePool.getDataSource(dataSourceName);
            if (dataSource == null) {
                LOG.error("DataSourcePool returned null for '{}'.", dataSourceName);
                return false;
            }

            try (Connection connection = dataSource.getConnection();
                 PreparedStatement ps = connection.prepareStatement(INSERT_SQL)) {

                ps.setString(1, referenceId);
                ps.setString(2, StringUtils.trimToEmpty(req.getFullName()));
                ps.setString(3, StringUtils.trimToEmpty(req.getEmail()));
                ps.setString(4, StringUtils.trimToNull(req.getCompany()));
                ps.setString(5, StringUtils.trimToNull(req.getTopic()));
                ps.setString(6, StringUtils.trimToEmpty(req.getMessage()));
                ps.setBoolean(7, req.isConsent());
                ps.setString(8, StringUtils.truncate(StringUtils.defaultIfBlank(clientIp, "unknown"), 64));

                return ps.executeUpdate() > 0;
            }
        } catch (DataSourceNotFoundException | SQLException e) {
            LOG.error("Failed to save lead [ref={}] to DataSource '{}': {}",
                    referenceId, dataSourceName, e.getMessage(), e);
            return false;
        }
    }

    @Override
    public void markEmailSent(String dataSourceName, String referenceId, boolean emailSent) {
        if (StringUtils.isBlank(dataSourceName) || dataSourcePool == null) {
            return;
        }

        try {
            DataSource dataSource = (DataSource) dataSourcePool.getDataSource(dataSourceName);
            if (dataSource == null) {
                return;
            }

            try (Connection connection = dataSource.getConnection();
                 PreparedStatement ps = connection.prepareStatement(UPDATE_EMAIL_STATUS_SQL)) {

                ps.setBoolean(1, emailSent);
                ps.setString(2, referenceId);
                ps.executeUpdate();
            }
        } catch (DataSourceNotFoundException | SQLException e) {
            LOG.warn("Could not update email_sent status for lead [ref={}]: {}", referenceId, e.getMessage());
        }
    }
}