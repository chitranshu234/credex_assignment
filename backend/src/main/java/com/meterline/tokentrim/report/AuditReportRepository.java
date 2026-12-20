package com.meterline.tokentrim.report;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditReportRepository extends JpaRepository<AuditReportEntity, UUID> {
    Optional<AuditReportEntity> findBySlug(String slug);
}
