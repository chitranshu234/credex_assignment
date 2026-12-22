package com.meterline.tokentrim.report;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

/**
 * Serves dynamic Open Graph PNG images at /og/{slug}.png and injects dynamic
 * OG + Twitter/X meta tags when serving /r/{slug} directly from the packaged app.
 */
@RestController
public class SharePageController {

    private static final Pattern TITLE_TAG = Pattern.compile("<title>.*?</title>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern HEAD_CLOSE_TAG = Pattern.compile("</head>", Pattern.CASE_INSENSITIVE);

    private final ReportService reportService;
    private final OgImageService ogImageService;

    public SharePageController(ReportService reportService, OgImageService ogImageService) {
        this.reportService = reportService;
        this.ogImageService = ogImageService;
    }

    @GetMapping(value = "/og/{slug}.png", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> getOgImage(@PathVariable String slug) {
        Optional<PublicReportResponse> reportOpt = reportService.getPublicReport(slug);
        if (reportOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        byte[] png = ogImageService.renderReportCardPng(reportOpt.get());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePublic())
                .contentType(MediaType.IMAGE_PNG)
                .body(png);
    }

    @GetMapping(value = {"/r/{slug}", "/r/{slug}/"}, produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> getShareHtml(@PathVariable String slug) throws IOException {
        Optional<PublicReportResponse> reportOpt = reportService.getPublicReport(slug);
        String baseHtml = loadStaticIndexHtml();

        if (reportOpt.isEmpty()) {
            if (baseHtml != null) {
                return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(baseHtml);
            }
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .contentType(MediaType.TEXT_HTML)
                    .body("<html><body><h1>Report not found</h1></body></html>");
        }

        PublicReportResponse r = reportOpt.get();
        String monthlySave = NumberFormat.getCurrencyInstance(Locale.US).format(r.summary().totalDirectMonthlySavingsUsd());
        String annualSave = NumberFormat.getCurrencyInstance(Locale.US).format(r.summary().totalDirectAnnualSavingsUsd());
        String title = HtmlUtils.htmlEscape("Save " + monthlySave + "/mo (" + annualSave + "/yr) — TokenTrim LLM Audit");
        String description = HtmlUtils.htmlEscape("Cut monthly LLM spend from "
                + NumberFormat.getCurrencyInstance(Locale.US).format(r.summary().totalCurrentMonthlyCostUsd())
                + " to " + NumberFormat.getCurrencyInstance(Locale.US).format(r.summary().totalOptimizedMonthlyCostUsd())
                + " across " + r.summary().lineResults().size() + " workload line(s).");
        String ogUrl = HtmlUtils.htmlEscape(r.shareUrl());
        String ogImage = HtmlUtils.htmlEscape(r.ogImageUrl());

        String metaTags = """
                <meta property="og:type" content="website" />
                <meta property="og:title" content="%s" />
                <meta property="og:description" content="%s" />
                <meta property="og:url" content="%s" />
                <meta property="og:image" content="%s" />
                <meta property="og:image:width" content="1200" />
                <meta property="og:image:height" content="630" />
                <meta name="twitter:card" content="summary_large_image" />
                <meta name="twitter:title" content="%s" />
                <meta name="twitter:description" content="%s" />
                <meta name="twitter:image" content="%s" />
                """.formatted(title, description, ogUrl, ogImage, title, description, ogImage);

        if (baseHtml != null) {
            String replacedTitle = TITLE_TAG.matcher(baseHtml)
                    .replaceFirst(Matcher.quoteReplacement("<title>" + title + "</title>"));
            String enriched = HEAD_CLOSE_TAG.matcher(replacedTitle)
                    .replaceFirst(Matcher.quoteReplacement(metaTags + "\n</head>"));
            return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(enriched);
        }

        String standalone = """
                <!doctype html>
                <html lang="en">
                <head>
                  <meta charset="utf-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1" />
                  <title>%s</title>
                  %s
                </head>
                <body>
                  <main>
                    <h1>%s</h1>
                    <p>%s</p>
                  </main>
                </body>
                </html>
                """.formatted(title, metaTags, title, description);
        return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(standalone);
    }

    private String loadStaticIndexHtml() throws IOException {
        ClassPathResource resource = new ClassPathResource("static/index.html");
        if (!resource.exists()) {
            return null;
        }
        return new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    }
}
