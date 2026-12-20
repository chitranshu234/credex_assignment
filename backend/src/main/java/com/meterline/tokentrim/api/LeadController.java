package com.meterline.tokentrim.api;

import com.meterline.tokentrim.lead.LeadCaptureRequest;
import com.meterline.tokentrim.lead.LeadCaptureResponse;
import com.meterline.tokentrim.lead.LeadService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/leads")
public class LeadController {

    private final LeadService leadService;

    public LeadController(LeadService leadService) {
        this.leadService = leadService;
    }

    @PostMapping
    public ResponseEntity<LeadCaptureResponse> captureLead(
            @Valid @RequestBody LeadCaptureRequest request,
            HttpServletRequest servletRequest
    ) {
        String ip = IntakeController.extractClientIp(servletRequest);
        LeadCaptureResponse created = leadService.captureLead(request, ip);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
