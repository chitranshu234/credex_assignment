package com.meterline.tokentrim.report;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeadCaptureRepository extends JpaRepository<LeadCaptureEntity, UUID> {
}
