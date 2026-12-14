package sg.isc.registration.certificate;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.openpdf.text.Chunk;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.Image;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.BaseFont;
import org.openpdf.text.pdf.PdfContentByte;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;
import sg.isc.registration.common.IscProperties;

/** Draws the A4 landscape e-certificate. */
@Component
@RequiredArgsConstructor
public class CertificatePdfRenderer {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);
    private static final Color NAVY = new Color(0x0B, 0x2A, 0x4A);
    private static final Color GOLD = new Color(0xB8, 0x8A, 0x2E);
    private static final Color GREY = new Color(0x55, 0x5F, 0x6B);

    // Passport photo, 35 x 45 mm in points (1 mm = 72 / 25.4 pt), top right inside the gold border.
    private static final float POINTS_PER_MM = 72f / 25.4f;
    private static final float PHOTO_WIDTH = 35 * POINTS_PER_MM;
    private static final float PHOTO_HEIGHT = 45 * POINTS_PER_MM;
    private static final float PHOTO_INSET = 42;
    private static final float PHOTO_FRAME_WIDTH = 0.8f;

    // Built once: creating a BaseFont loads its metrics, so it is not done per certificate.
    private static final Font CENTRE_FONT = font(BaseFont.HELVETICA_BOLD, 13, NAVY);
    private static final Font SMALL_FONT = font(BaseFont.HELVETICA, 9, GREY);
    private static final Font TITLE_FONT = font(BaseFont.TIMES_BOLD, 34, NAVY);
    private static final Font RULE_FONT = font(BaseFont.HELVETICA, 12, GOLD);
    private static final Font BODY_FONT = font(BaseFont.TIMES_ROMAN, 14, GREY);
    private static final Font NAME_FONT = font(BaseFont.TIMES_BOLD, 26, Color.BLACK);
    private static final Font COURSE_FONT = font(BaseFont.TIMES_BOLD, 19, NAVY);
    private static final Font META_LABEL_FONT = font(BaseFont.HELVETICA, 8, GREY);
    private static final Font META_VALUE_FONT = font(BaseFont.HELVETICA_BOLD, 12, NAVY);

    private final IscProperties iscProperties;

    public byte[] render(CertificateView view) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Rectangle page = PageSize.A4.rotate();
        Document document = new Document(page, 60, 60, 55, 45);
        PdfWriter writer = PdfWriter.getInstance(document, out);
        document.addTitle("E-Certificate " + view.certNo());
        document.addAuthor(iscProperties.centre().name());
        document.open();
        drawBorder(writer.getDirectContentUnder(), page);
        if (view.photo() != null) {
            drawPhoto(writer.getDirectContent(), page, view.photo());
        }

        document.add(centered(iscProperties.centre().name().toUpperCase(Locale.ROOT), CENTRE_FONT, 0));
        document.add(centered(iscProperties.centre().address(), SMALL_FONT, 2));
        document.add(centered("E-CERTIFICATE", TITLE_FONT, 26));
        document.add(centered("———  •  ———", RULE_FONT, 2));
        document.add(centered("This is to certify that", BODY_FONT, 18));
        document.add(centered(view.participantName(), NAME_FONT, 8));
        document.add(centered("(ID: " + view.maskedId() + ")", SMALL_FONT, 2));
        document.add(centered("has successfully completed and passed the", BODY_FONT, 16));
        document.add(centered(view.courseName(), COURSE_FONT, 6));
        document.add(centered(
                "conducted at the Integrated Simulation Centre on " + DATE_FORMAT.format(view.assessmentDate()),
                BODY_FONT,
                6));

        PdfPTable meta = new PdfPTable(3);
        meta.setWidthPercentage(90);
        meta.setSpacingBefore(40);
        meta.addCell(metaCell("Certificate No.", view.certNo()));
        meta.addCell(metaCell("Date of Issue", DATE_FORMAT.format(view.issueDate())));
        meta.addCell(metaCell(
                "Valid Until", view.expiryDate() == null ? "No expiry" : DATE_FORMAT.format(view.expiryDate())));
        document.add(meta);

        document.add(centered(
                "This is a computer-generated e-certificate issued by the ISC Registration Counter. "
                        + "No signature is required. Course code: " + view.courseCode() + ".",
                SMALL_FONT,
                30));
        document.close();
        return out.toByteArray();
    }

    private static void drawBorder(PdfContentByte canvas, Rectangle page) {
        canvas.saveState();
        canvas.setColorStroke(NAVY);
        canvas.setLineWidth(4f);
        canvas.rectangle(20, 20, page.getWidth() - 40, page.getHeight() - 40);
        canvas.stroke();
        canvas.setColorStroke(GOLD);
        canvas.setLineWidth(1.2f);
        canvas.rectangle(30, 30, page.getWidth() - 60, page.getHeight() - 60);
        canvas.stroke();
        canvas.restoreState();
    }

    private static void drawPhoto(PdfContentByte canvas, Rectangle page, byte[] photo) {
        float x = page.getWidth() - PHOTO_INSET - PHOTO_WIDTH;
        float y = page.getHeight() - PHOTO_INSET - PHOTO_HEIGHT;
        try {
            Image image = Image.getInstance(photo);
            image.scaleAbsolute(PHOTO_WIDTH, PHOTO_HEIGHT);
            image.setAbsolutePosition(x, y);
            canvas.addImage(image);
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot draw passport photo", ex);
        }
        canvas.saveState();
        canvas.setColorStroke(GOLD);
        canvas.setLineWidth(PHOTO_FRAME_WIDTH);
        canvas.rectangle(x, y, PHOTO_WIDTH, PHOTO_HEIGHT);
        canvas.stroke();
        canvas.restoreState();
    }

    private static PdfPCell metaCell(String label, String value) {
        Phrase phrase = new Phrase();
        phrase.add(new Chunk(label.toUpperCase(Locale.ROOT) + "\n", META_LABEL_FONT));
        phrase.add(new Chunk(value, META_VALUE_FONT));
        PdfPCell cell = new PdfPCell(phrase);
        cell.setBorder(Rectangle.TOP);
        cell.setBorderColor(GOLD);
        cell.setPaddingTop(8);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        return cell;
    }

    private static Paragraph centered(String text, Font font, float spacingBefore) {
        Paragraph paragraph = new Paragraph(text, font);
        paragraph.setAlignment(Element.ALIGN_CENTER);
        paragraph.setSpacingBefore(spacingBefore);
        return paragraph;
    }

    private static Font font(String baseFont, float size, Color color) {
        try {
            return new Font(
                    BaseFont.createFont(baseFont, BaseFont.CP1252, BaseFont.NOT_EMBEDDED), size, Font.NORMAL, color);
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot load font " + baseFont, ex);
        }
    }
}
