package com.meterline.tokentrim.lead;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.meterline.tokentrim.config.AppProperties;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.NumberFormat;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

@Service
public class ResendEmailService implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(ResendEmailService.class);

    private final AppProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public ResendEmailService(AppProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Override
    public boolean sendReportLink(
            String toEmail,
            String shareUrl,
            BigDecimal monthlySavingsUsd,
            BigDecimal annualSavingsUsd,
            boolean alertOnly
    ) {
        AppProperties.EmailConfig cfg = properties.email();
        if (cfg == null || cfg.resendApiKey() == null || cfg.resendApiKey().isBlank()) {
            log.info("RESEND_API_KEY not set — skipping live email send for {} (report URL: {})", toEmail, shareUrl);
            return false;
        }

        String monthly = NumberFormat.getCurrencyInstance(Locale.US).format(monthlySavingsUsd);
        String annual = NumberFormat.getCurrencyInstance(Locale.US).format(annualSavingsUsd);
        String subject = alertOnly
                ? "Your TokenTrim stack baseline + price-drop alerts are active"
                : "Your TokenTrim LLM Audit: Save " + monthly + "/mo (" + annual + "/yr)";

        String safeUrl = HtmlUtils.htmlEscape(shareUrl);
        String html = """
                <div style="font-family:system-ui,-apple-system,sans-serif;max-width:560px;margin:0 auto;padding:24px;color:#0f172a;">
                  <p style="font-size:12px;font-weight:700;letter-spacing:0.08em;color:#059669;text-transform:uppercase;">TokenTrim by Meterline</p>
                  <h1 style="font-size:24px;margin:8px 0 12px;">%s</h1>
                  <p style="font-size:15px;line-height:1.6;color:#334155;">%s</p>
                  <p style="margin:24px 0;">
                    <a href="%s" style="display:inline-block;background:#059669;color:#ffffff;padding:12px 20px;border-radius:8px;text-decoration:none;font-weight:600;">
                      Open Your Report
                    </a>
                  </p>
                  <p style="font-size:13px;color:#64748b;">Shareable public link (your email and company name are stripped from public views): <a href="%s">%s</a></p>
                </div>
                """.formatted(
                HtmlUtils.htmlEscape(subject),
                alertOnly
                        ? "We saved your baseline report and enrolled your model stack in pricing-drop notifications."
                        : "Here is your saved LLM cost breakdown. Want an extra flat 20% off list rates plus automated model routing? Reply to book a 15-minute Meterline walkthrough.",
                safeUrl,
                safeUrl,
                safeUrl
        );

        try {
            Map<String, Object> payload = Map.of(
                    "from", cfg.fromAddress(),
                    "to", List.of(toEmail),
                    "subject", subject,
                    "html", html
            );
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.resend.com/emails"))
                    .timeout(Duration.ofSeconds(8))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + cfg.resendApiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                return true;
            }
            log.warn("Resend API returned HTTP {}: {}", resp.statusCode(), resp.body());
            return false;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("Resend email interrupted", ex);
            return false;
        } catch (IOException ex) {
            log.warn("Resend email failed: {}", ex.getMessage());
            return false;
        }
    }
}
