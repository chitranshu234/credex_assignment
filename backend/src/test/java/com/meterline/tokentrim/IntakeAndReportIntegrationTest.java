package com.meterline.tokentrim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.meterline.tokentrim.catalog.QualityRequirement;
import com.meterline.tokentrim.catalog.TaskType;
import com.meterline.tokentrim.engine.AuditRequest;
import com.meterline.tokentrim.engine.WorkloadLineInput;
import com.meterline.tokentrim.intake.IntakeParseResponse;
import com.meterline.tokentrim.intake.PlainEnglishIntakeService;
import com.meterline.tokentrim.security.DailySpendTrackerService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IntakeAndReportIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PlainEnglishIntakeService intakeService;

    @Autowired
    private DailySpendTrackerService spendTracker;

    @Test
    void aiDisabledTriggersGracefulManualFallback() {
        IntakeParseResponse resp = intakeService.parse(
                "40k support chats a month on GPT-4 with long system prompt",
                "127.0.0.1"
        );
        assertFalse(resp.aiUsed());
        assertTrue(resp.fallbackUsed());
        assertTrue(resp.lines().isEmpty());
        assertTrue(resp.statusMessage().toLowerCase().contains("manually"));
    }

    @Test
    void dailySpendCapHardStopsBeforeExceedingFiveDollars() {
        int successfulReserves = 0;
        for (int i = 0; i < 300; i++) {
            if (spendTracker.tryReserveRequestSlot()) {
                successfulReserves++;
            } else {
                break;
            }
        }
        // $4.50 cap / $0.02 reserve = 225 calls max, strictly below $5/day
        assertEquals(225, successfulReserves);
        assertFalse(spendTracker.tryReserveRequestSlot());
    }

    @Test
    void publicShareReportStripsLeadEmailAndCompanyAndRendersOgPng() throws Exception {
        AuditRequest auditReq = new AuditRequest(List.of(
                new WorkloadLineInput(
                        "Support Copilot",
                        "gpt-6.3-astra",
                        40_000,
                        3_000,
                        600,
                        TaskType.CHAT,
                        QualityRequirement.GOOD_ENOUGH,
                        60,
                        0
                )
        ));

        MvcResult createRes = mockMvc.perform(post("/api/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(auditReq)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createRes.getResponse().getContentAsString());
        String slug = createdJson.get("slug").asText();
        assertNotNull(slug);

        String leadPayload = """
                {
                  "reportSlug": "%s",
                  "email": "secret-founder@acme.io",
                  "companyName": "Secret Acme Corp",
                  "roleTitle": "CTO",
                  "spendBand": "$2k-$10k/mo",
                  "alertOnly": false
                }
                """.formatted(slug);

        mockMvc.perform(post("/api/leads")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(leadPayload))
                .andExpect(status().isCreated());

        MvcResult publicGet = mockMvc.perform(get("/api/reports/" + slug))
                .andExpect(status().isOk())
                .andReturn();

        String publicBody = publicGet.getResponse().getContentAsString();
        assertFalse(publicBody.contains("secret-founder@acme.io"), "Public report must never expose email");
        assertFalse(publicBody.contains("Secret Acme Corp"), "Public report must never expose company name");

        MvcResult ogResult = mockMvc.perform(get("/og/" + slug + ".png"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andReturn();

        byte[] pngBytes = ogResult.getResponse().getContentAsByteArray();
        assertTrue(pngBytes.length > 1000, "Rendered PNG should be non-empty");
        assertEquals((byte) 0x89, pngBytes[0]);
        assertEquals((byte) 0x50, pngBytes[1]);
        assertEquals((byte) 0x4E, pngBytes[2]);
        assertEquals((byte) 0x47, pngBytes[3]);

        MvcResult shareHtmlResult = mockMvc.perform(get("/r/" + slug))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andReturn();
        String shareHtml = shareHtmlResult.getResponse().getContentAsString();
        assertTrue(shareHtml.contains("property=\"og:image\""), "Share page must include og:image meta tag");
        assertTrue(shareHtml.contains("/og/" + slug + ".png"), "og:image must target rendered PNG endpoint");
        assertTrue(shareHtml.contains("name=\"twitter:card\""), "Share page must include Twitter card meta tag");
    }
}
