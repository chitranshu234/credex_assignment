package com.meterline.tokentrim.report;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "lead_captures")
public class LeadCaptureEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "report_id")
    private UUID reportId;

    @Column(name = "email", nullable = false, length = 255)
    private String email;

    @Column(name = "company_name", length = 200)
    private String companyName;

    @Column(name = "role_title", length = 120)
    private String roleTitle;

    @Column(name = "spend_band", length = 64)
    private String spendBand;

    @Column(name = "alert_only", nullable = false)
    private boolean alertOnly;

    @Column(name = "email_sent", nullable = false)
    private boolean emailSent;

    @Column(name = "ip_hash", length = 64)
    private String ipHash;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected LeadCaptureEntity() {
    }

    public LeadCaptureEntity(
            UUID id,
            UUID reportId,
            String email,
            String companyName,
            String roleTitle,
            String spendBand,
            boolean alertOnly,
            boolean emailSent,
            String ipHash,
            Instant createdAt
    ) {
        this.id = id;
        this.reportId = reportId;
        this.email = email;
        this.companyName = companyName;
        this.roleTitle = roleTitle;
        this.spendBand = spendBand;
        this.alertOnly = alertOnly;
        this.emailSent = emailSent;
        this.ipHash = ipHash;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getReportId() {
        return reportId;
    }

    public String getEmail() {
        return email;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getRoleTitle() {
        return roleTitle;
    }

    public String getSpendBand() {
        return spendBand;
    }

    public boolean isAlertOnly() {
        return alertOnly;
    }

    public boolean isEmailSent() {
        return emailSent;
    }

    public void setEmailSent(boolean emailSent) {
        this.emailSent = emailSent;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
