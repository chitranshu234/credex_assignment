CREATE TABLE audit_reports (
    id UUID PRIMARY KEY,
    slug VARCHAR(32) NOT NULL UNIQUE,
    input_json TEXT NOT NULL,
    result_json TEXT NOT NULL,
    total_current_monthly_usd NUMERIC(14, 2) NOT NULL,
    total_optimized_monthly_usd NUMERIC(14, 2) NOT NULL,
    total_direct_monthly_savings_usd NUMERIC(14, 2) NOT NULL,
    total_annual_savings_usd NUMERIC(14, 2) NOT NULL,
    savings_tier VARCHAR(32) NOT NULL,
    line_count INTEGER NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_reports_slug ON audit_reports (slug);
CREATE INDEX idx_audit_reports_created_at ON audit_reports (created_at);

CREATE TABLE lead_captures (
    id UUID PRIMARY KEY,
    report_id UUID REFERENCES audit_reports (id) ON DELETE SET NULL,
    email VARCHAR(255) NOT NULL,
    company_name VARCHAR(200),
    role_title VARCHAR(120),
    spend_band VARCHAR(64),
    alert_only BOOLEAN NOT NULL DEFAULT FALSE,
    email_sent BOOLEAN NOT NULL DEFAULT FALSE,
    ip_hash VARCHAR(64),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_lead_captures_report_id ON lead_captures (report_id);
CREATE INDEX idx_lead_captures_created_at ON lead_captures (created_at);

CREATE TABLE daily_llm_usage (
    usage_date DATE PRIMARY KEY,
    spent_usd NUMERIC(10, 6) NOT NULL DEFAULT 0,
    request_count INTEGER NOT NULL DEFAULT 0,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
