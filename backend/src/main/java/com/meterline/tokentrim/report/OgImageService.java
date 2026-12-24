package com.meterline.tokentrim.report;

import com.meterline.tokentrim.engine.AuditSummaryResult;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Service;

/**
 * Generates dynamic 1200x630 PNG Open Graph social preview cards for shared reports.
 * Intentionally omits private company/email info and showcases verified savings numbers.
 */
@Service
public class OgImageService {

    private static final int WIDTH = 1200;
    private static final int HEIGHT = 630;

    static {
        System.setProperty("java.awt.headless", "true");
    }

    public byte[] renderReportCardPng(PublicReportResponse report) {
        AuditSummaryResult s = report.summary();
        BufferedImage img = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();

        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // Deep emerald-slate background gradient
            GradientPaint bg = new GradientPaint(0, 0, new Color(10, 18, 22), WIDTH, HEIGHT, new Color(14, 42, 40));
            g.setPaint(bg);
            g.fillRect(0, 0, WIDTH, HEIGHT);

            // Subtle border card
            g.setColor(new Color(22, 34, 38));
            g.fill(new RoundRectangle2D.Double(42, 42, WIDTH - 84, HEIGHT - 84, 28, 28));
            g.setColor(new Color(45, 130, 110, 120));
            g.draw(new RoundRectangle2D.Double(42, 42, WIDTH - 84, HEIGHT - 84, 28, 28));

            // Header badge (width measured dynamically so font metrics never clip)
            String badgeText = "OVERSPEC BY METERLINE";
            Font badgeFont = new Font(Font.SANS_SERIF, Font.BOLD, 20);
            g.setFont(badgeFont);
            int badgeWidth = g.getFontMetrics().stringWidth(badgeText) + 44;
            g.setColor(new Color(16, 185, 129, 36));
            g.fill(new RoundRectangle2D.Double(86, 84, badgeWidth, 44, 22, 22));
            g.setColor(new Color(110, 231, 183));
            g.drawString(badgeText, 108, 113);

            // Subtitle
            g.setColor(new Color(148, 163, 184));
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 22));
            g.drawString("LLM Cost Optimization Audit  •  " + s.lineResults().size() + " workload line(s)", 86, 175);

            // Hero Savings Number (fit safely inside 1020px card content width)
            String monthlySave = formatUsd(s.totalDirectMonthlySavingsUsd());
            String annualSave = formatUsd(s.totalDirectAnnualSavingsUsd());
            String heroText = "Save " + monthlySave + "/mo";
            g.setColor(new Color(52, 211, 153));
            g.setFont(fitBoldFont(g, heroText, 88, 52, 1020));
            g.drawString(heroText, 86, 285);

            String summaryLine = annualSave + " / year (" + s.directSavingsPct() + "% reduction) via model + caching + batch";
            g.setColor(new Color(226, 232, 240));
            g.setFont(fitBoldFont(g, summaryLine, 32, 20, 1020));
            g.drawString(summaryLine, 86, 345);

            // Two comparison pills
            drawMetricBox(g, 86, 395, 480, 140, "CURRENT MONTHLY SPEND", formatUsd(s.totalCurrentMonthlyCostUsd()) + "/mo", new Color(248, 113, 113));
            drawMetricBox(g, 594, 395, 520, 140, "OPTIMIZED MONTHLY SPEND", formatUsd(s.totalOptimizedMonthlyCostUsd()) + "/mo", new Color(52, 211, 153));

            // Footer
            g.setColor(new Color(148, 163, 184));
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 18));
            g.drawString("Public report /r/" + report.slug() + "  •  Deterministic pricing from official provider rate cards", 86, 566);

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "png", out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to render OG PNG image", ex);
        } finally {
            g.dispose();
        }
    }

    private void drawMetricBox(Graphics2D g, int x, int y, int w, int h, String label, String value, Color accent) {
        g.setColor(new Color(15, 23, 28));
        g.fill(new RoundRectangle2D.Double(x, y, w, h, 20, 20));
        g.setColor(new Color(51, 65, 85));
        g.draw(new RoundRectangle2D.Double(x, y, w, h, 20, 20));

        g.setColor(new Color(148, 163, 184));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        g.drawString(label, x + 28, y + 44);

        g.setColor(accent);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 46));
        g.drawString(value, x + 28, y + 106);
    }

    private static Font fitBoldFont(Graphics2D g, String text, int maxSize, int minSize, int maxWidth) {
        for (int size = maxSize; size >= minSize; size -= 2) {
            Font candidate = new Font(Font.SANS_SERIF, Font.BOLD, size);
            if (g.getFontMetrics(candidate).stringWidth(text) <= maxWidth) {
                return candidate;
            }
        }
        return new Font(Font.SANS_SERIF, Font.BOLD, minSize);
    }

    private static String formatUsd(BigDecimal amount) {
        NumberFormat fmt = NumberFormat.getCurrencyInstance(Locale.US);
        fmt.setMaximumFractionDigits(amount.scale() > 0 && amount.remainder(BigDecimal.ONE).compareTo(BigDecimal.ZERO) != 0 ? 2 : 0);
        return fmt.format(amount);
    }
}
