package sg.isc.registration.certificate;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import sg.isc.registration.common.BusinessException;

@RestController
@RequestMapping("/api/certificates")
public class CertificateController {

    private final CertificateRepository certificates;
    private final CertificatePdfService pdf;

    public CertificateController(CertificateRepository certificates, CertificatePdfService pdf) {
        this.certificates = certificates;
        this.pdf = pdf;
    }

    @GetMapping("/{id}/pdf")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> download(@PathVariable Long id) {
        Certificate c = certificates.findForPdf(id).orElseThrow(() -> BusinessException.notFound("Certificate", id));
        byte[] bytes = pdf.render(CertificatePdfService.CertificateView.of(c));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(c.getCertNo() + ".pdf")
                        .build()
                        .toString())
                .body(bytes);
    }
}
