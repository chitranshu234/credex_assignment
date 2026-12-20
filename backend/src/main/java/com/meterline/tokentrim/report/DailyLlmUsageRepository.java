package com.meterline.tokentrim.report;

import java.time.LocalDate;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DailyLlmUsageRepository extends JpaRepository<DailyLlmUsageEntity, LocalDate> {
}
