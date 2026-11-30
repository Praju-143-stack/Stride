package com.virtualrun.platform.certificate;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.virtualrun.platform.submission.RunFormatUtil;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;

/**
 * Generates downloadable A4 landscape PDF completion certificates using OpenPDF.
 */
@Service
public class CertificatePdfService {

    private static final Color NAVY = new Color(10, 22, 40);
    private static final Color ELECTRIC_BLUE = new Color(0, 119, 255);
    private static final Color SLATE = new Color(71, 85, 105);
    private static final Color PANEL_BG = new Color(241, 245, 249);

    public byte[] renderCertificatePdf(Certificate cert) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Rectangle pageSize = PageSize.A4.rotate();
            Document document = new Document(pageSize, 54, 54, 54, 54);
            PdfWriter writer = PdfWriter.getInstance(document, out);
            document.open();

            drawBorders(writer.getDirectContent(), pageSize);

            Font brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, ELECTRIC_BLUE);
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 30, NAVY);
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 13, SLATE);
            Font runnerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 26, ELECTRIC_BLUE);
            Font eventFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 17, NAVY);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, SLATE);
            Font valueFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, NAVY);
            Font footerFont = FontFactory.getFont(FontFactory.COURIER_BOLD, 10, SLATE);

            Paragraph brand = new Paragraph("STRIDEPULSE · VIRTUAL RUN MANAGEMENT PLATFORM", brandFont);
            brand.setAlignment(Element.ALIGN_CENTER);
            brand.setSpacingBefore(22f);
            brand.setSpacingAfter(8f);
            document.add(brand);

            Paragraph title = new Paragraph("Certificate of Completion", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(18f);
            document.add(title);

            Paragraph certifies = new Paragraph("THIS PROUDLY CERTIFIES THAT", subtitleFont);
            certifies.setAlignment(Element.ALIGN_CENTER);
            certifies.setSpacingAfter(10f);
            document.add(certifies);

            Paragraph runner = new Paragraph(cert.getParticipant().getFullName(), runnerFont);
            runner.setAlignment(Element.ALIGN_CENTER);
            runner.setSpacingAfter(12f);
            document.add(runner);

            Paragraph completedText = new Paragraph(
                    "has officially completed and verified the virtual running event",
                    subtitleFont
            );
            completedText.setAlignment(Element.ALIGN_CENTER);
            completedText.setSpacingAfter(6f);
            document.add(completedText);

            String eventLabel = cert.getEvent().getEventName()
                    + " (" + cert.getSubmission().getCategory() + ")";
            Paragraph eventPara = new Paragraph(eventLabel, eventFont);
            eventPara.setAlignment(Element.ALIGN_CENTER);
            eventPara.setSpacingAfter(26f);
            document.add(eventPara);

            PdfPTable metrics = new PdfPTable(3);
            metrics.setWidthPercentage(82f);
            metrics.setSpacingAfter(28f);

            String distanceText = cert.getSubmission().getDistance().setScale(2, RoundingMode.HALF_UP) + " km";
            String durationText = RunFormatUtil.formatDuration(cert.getSubmission().getDurationSeconds());
            String completionDateText = cert.getSubmission().getRunningDate().toString();

            metrics.addCell(metricCell("COMPLETED DISTANCE", distanceText, labelFont, valueFont));
            metrics.addCell(metricCell("OFFICIAL DURATION", durationText, labelFont, valueFont));
            metrics.addCell(metricCell("COMPLETION DATE", completionDateText, labelFont, valueFont));
            document.add(metrics);

            Paragraph verification = new Paragraph(
                    "Certificate ID: " + cert.getCertificateNumber()
                            + "   |   Issued: " + cert.getIssueDate()
                            + "   |   Status: VERIFIED",
                    footerFont
            );
            verification.setAlignment(Element.ALIGN_CENTER);
            document.add(verification);

            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate PDF certificate.", ex);
        }
    }

    private void drawBorders(PdfContentByte canvas, Rectangle pageSize) {
        float w = pageSize.getWidth();
        float h = pageSize.getHeight();

        canvas.saveState();
        canvas.setColorStroke(NAVY);
        canvas.setLineWidth(5f);
        canvas.rectangle(24, 24, w - 48, h - 48);
        canvas.stroke();

        canvas.setColorStroke(ELECTRIC_BLUE);
        canvas.setLineWidth(1.5f);
        canvas.rectangle(34, 34, w - 68, h - 68);
        canvas.stroke();
        canvas.restoreState();
    }

    private PdfPCell metricCell(String label, String value, Font labelFont, Font valueFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(PANEL_BG);
        cell.setBorderColor(Color.WHITE);
        cell.setBorderWidth(4f);
        cell.setPadding(12f);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);

        Paragraph p1 = new Paragraph(new Phrase(label, labelFont));
        p1.setAlignment(Element.ALIGN_CENTER);
        p1.setSpacingAfter(4f);

        Paragraph p2 = new Paragraph(new Phrase(value, valueFont));
        p2.setAlignment(Element.ALIGN_CENTER);

        cell.addElement(p1);
        cell.addElement(p2);
        return cell;
    }
}
