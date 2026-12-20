package com.meterline.tokentrim.api;

import com.meterline.tokentrim.engine.AuditRequest;
import com.meterline.tokentrim.engine.AuditSummaryResult;
import com.meterline.tokentrim.engine.CostEngineService;
import com.meterline.tokentrim.report.PublicReportResponse;
import com.meterline.tokentrim.report.ReportService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class AuditController {

    private final CostEngineService costEngine;
    private final ReportService reportService;

    public AuditController(CostEngineService costEngine, ReportService reportService) {
        this.costEngine = costEngine;
        this.reportService = reportService;
    }

    @PostMapping("/audit/calculate")
    public AuditSummaryResult calculate(@Valid @RequestBody AuditRequest request) {
        return costEngine.evaluate(request);
    }

    @PostMapping("/reports")
    public ResponseEntity<PublicReportResponse> createReport(@Valid @RequestBody AuditRequest request) {
        PublicReportResponse created = reportService.createReport(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/reports/{slug}")
    public PublicReportResponse getReport(@PathVariable String slug) {
        return reportService.getPublicReport(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found"));
    }
}
