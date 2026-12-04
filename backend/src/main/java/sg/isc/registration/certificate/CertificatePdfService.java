package sg.isc.registration.certificate;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.openpdf.text.Chunk;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.BaseFont;
import org.openpdf.text.pdf.PdfContentByte;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;
import sg.isc.registration.common.IscProperties;
import sg.isc.registration.participant.SingaporeIdValidator;
import sg.isc.registration.registration.Registration;

@Service
public class CertificatePdfService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);
    private static final Color NAVY = new Color(0x0B, 0x2A, 0x4A);
    private static final Color GOLD = new Color(0xB8, 0x8A, 0x2E);
    private static final Color GREY = new Color(0x55, 0x5F, 0x6B);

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

    private final IscProperties props;

    public CertificatePdfService(IscProperties props) {
        this.props = props;
    }

    /** Snapshot of what is printed; built inside a transaction so lazy associations are loaded. */
    public record CertificateView(
            String certNo,
            String participantName,
            String maskedId,
            String courseCode,
            String courseName,
            LocalDate assessmentDate,
            LocalDate issueDate,
            LocalDate expiryDate) {

        public static CertificateView of(Certificate c) {
            Registration r = c.getRegistration();
            return new CertificateView(
                    c.getCertNo(),
                    r.getParticipant().getFullName(),
                    SingaporeIdValidator.mask(r.getParticipant().getIdNumber()),
                    r.getCourse().getCode(),
                    r.getCourse().getName(),
                    r.getExamSession() != null ? r.getExamSession().getExamDate() : c.getIssueDate(),
                    c.getIssueDate(),
                    c.getExpiryDate());
        }
    }

    public byte[] render(CertificateView v) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Rectangle page = PageSize.A4.rotate();
        Document doc = new Document(page, 60, 60, 55, 45);
        PdfWriter writer = PdfWriter.getInstance(doc, out);
        doc.addTitle("E-Certificate " + v.certNo());
        doc.addAuthor(props.centre().name());
        doc.open();
        drawBorder(writer.getDirectContentUnder(), page);

        doc.add(centered(props.centre().name().toUpperCase(Locale.ROOT), CENTRE_FONT, 0));
        doc.add(centered(props.centre().address(), SMALL_FONT, 2));
        doc.add(centered("E-CERTIFICATE", TITLE_FONT, 26));
        doc.add(centered("———  •  ———", RULE_FONT, 2));
        doc.add(centered("This is to certify that", BODY_FONT, 18));
        doc.add(centered(v.participantName(), NAME_FONT, 8));
        doc.add(centered("(ID: " + v.maskedId() + ")", SMALL_FONT, 2));
        doc.add(centered("has successfully completed and passed the", BODY_FONT, 16));
        doc.add(centered(v.courseName(), COURSE_FONT, 6));
        doc.add(centered(
                "conducted at the Integrated Simulation Centre on " + DATE.format(v.assessmentDate()), BODY_FONT, 6));

        PdfPTable meta = new PdfPTable(3);
        meta.setWidthPercentage(90);
        meta.setSpacingBefore(40);
        meta.addCell(metaCell("Certificate No.", v.certNo()));
        meta.addCell(metaCell("Date of Issue", DATE.format(v.issueDate())));
        meta.addCell(metaCell("Valid Until", v.expiryDate() == null ? "No expiry" : DATE.format(v.expiryDate())));
        doc.add(meta);

        doc.add(centered(
                "This is a computer-generated e-certificate issued by the ISC Registration Counter. "
                        + "No signature is required. Course code: " + v.courseCode() + ".",
                SMALL_FONT,
                30));
        doc.close();
        return out.toByteArray();
    }

    private static void drawBorder(PdfContentByte cb, Rectangle page) {
        cb.saveState();
        cb.setColorStroke(NAVY);
        cb.setLineWidth(4f);
        cb.rectangle(20, 20, page.getWidth() - 40, page.getHeight() - 40);
        cb.stroke();
        cb.setColorStroke(GOLD);
        cb.setLineWidth(1.2f);
        cb.rectangle(30, 30, page.getWidth() - 60, page.getHeight() - 60);
        cb.stroke();
        cb.restoreState();
    }

    private static PdfPCell metaCell(String label, String value) {
        Phrase p = new Phrase();
        p.add(new Chunk(label.toUpperCase(Locale.ROOT) + "\n", META_LABEL_FONT));
        p.add(new Chunk(value, META_VALUE_FONT));
        PdfPCell cell = new PdfPCell(p);
        cell.setBorder(Rectangle.TOP);
        cell.setBorderColor(GOLD);
        cell.setPaddingTop(8);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        return cell;
    }

    private static Paragraph centered(String text, Font f, float spacingBefore) {
        Paragraph p = new Paragraph(text, f);
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingBefore(spacingBefore);
        return p;
    }

    private static Font font(String baseFont, float size, Color color) {
        try {
            return new Font(BaseFont.createFont(baseFont, BaseFont.CP1252, BaseFont.NOT_EMBEDDED), size, Font.NORMAL,
                    color);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot load font " + baseFont, e);
        }
    }
}
