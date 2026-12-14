package sg.isc.registration.certificate;

import static sg.isc.registration.common.ErrorCode.CERTIFICATE_NOT_FOUND;
import static sg.isc.registration.common.ErrorCode.PARTICIPANT_NOT_FOUND;
import static sg.isc.registration.common.ErrorCode.REGISTRATION_NOT_FOUND;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import sg.isc.registration.common.ConcurrentUpdateException;
import sg.isc.registration.course.Course;
import sg.isc.registration.course.CourseService;
import sg.isc.registration.participant.Participant;
import sg.isc.registration.participant.ParticipantPhotoService;
import sg.isc.registration.participant.ParticipantRepository;
import sg.isc.registration.registration.Registration;
import sg.isc.registration.registration.RegistrationRepository;
import sg.isc.registration.session.ExamSession;
import sg.isc.registration.session.ExamSessionRepository;

/** Issues e-certificates numbered ISC-&lt;course&gt;-&lt;year&gt;-&lt;seq&gt;, e.g. ISC-PFSC-2026-00012. */
@Slf4j
@Service
@RequiredArgsConstructor
public class CertificateService {

    private static final String CERT_NO_PREFIX = "ISC-";
    private static final String CERT_NO_SEQUENCE_FORMAT = "%05d";

    private final CertificateRepository certificateRepository;
    private final RegistrationRepository registrationRepository;
    private final ParticipantRepository participantRepository;
    private final ParticipantPhotoService participantPhotoService;
    private final ExamSessionRepository examSessionRepository;
    private final CourseService courseService;
    private final CertificatePdfRenderer certificatePdfRenderer;

    /** Issues a certificate for each registration that has none yet. Runs inside the caller's release transaction. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void issueAll(Course course, List<Long> registrationIds, LocalDate issueDate) {
        if (registrationIds.isEmpty()) {
            return;
        }
        Set<Long> alreadyIssued = certificateRepository.findByRegistrationIdIn(registrationIds).stream()
                .map(Certificate::getRegistrationId)
                .collect(Collectors.toSet());
        String prefix = CERT_NO_PREFIX + course.getCode() + "-" + issueDate.getYear() + "-";
        // Counted once, then numbered locally. A concurrent release of the same course can take the same numbers; the
        // unique index on cert_no then rejects ours, and the release transaction is retried with a fresh count.
        long sequence = certificateRepository.countByCertNoStartingWith(prefix);
        for (Long registrationId : registrationIds) {
            if (alreadyIssued.contains(registrationId)) {
                continue;
            }
            sequence++;
            try {
                certificateRepository.save(buildCertificate(registrationId, course, prefix, sequence, issueDate));
            } catch (DataIntegrityViolationException ex) {
                log.warn("Certificate number clash prefix={} sequence={}", prefix, sequence);
                throw new ConcurrentUpdateException(
                        "Certificate number " + prefix + sequence + " was taken concurrently");
            }
        }
        log.info(
                "Certificates issued courseId={} count={}",
                course.getId(),
                registrationIds.size() - alreadyIssued.size());
    }

    @Transactional(readOnly = true)
    public CertificatePdf pdf(Long certificateId) {
        return render(certificateRepository
                .findById(certificateId)
                .orElseThrow(() ->
                        new CertificateException("Certificate not found: " + certificateId, CERTIFICATE_NOT_FOUND)));
    }

    private CertificatePdf render(Certificate certificate) {
        Registration registration = registrationRepository
                .findById(certificate.getRegistrationId())
                .orElseThrow(() -> new CertificateException(
                        "Registration not found: " + certificate.getRegistrationId(), REGISTRATION_NOT_FOUND));
        Participant participant = participantRepository
                .findById(registration.getParticipantId())
                .orElseThrow(() -> new CertificateException(
                        "Participant not found: " + registration.getParticipantId(), PARTICIPANT_NOT_FOUND));
        Course course = courseService.getCourse(registration.getCourseId());
        ExamSession examSession = registration.getExamSessionId() == null
                ? null
                : examSessionRepository
                        .findById(registration.getExamSessionId())
                        .orElse(null);
        CertificateView view = CertificateView.from(
                certificate,
                participant,
                course,
                examSession,
                participantPhotoService.findPhoto(participant.getId()).orElse(null));
        return new CertificatePdf(certificate.getCertNo() + ".pdf", certificatePdfRenderer.render(view));
    }

    private static Certificate buildCertificate(
            Long registrationId, Course course, String prefix, long sequence, LocalDate issueDate) {
        Certificate certificate = new Certificate();
        certificate.setRegistrationId(registrationId);
        certificate.setCertNo(prefix + CERT_NO_SEQUENCE_FORMAT.formatted(sequence));
        certificate.setIssueDate(issueDate);
        certificate.setExpiryDate(
                course.hasCertificateExpiry() ? issueDate.plusYears(course.getCertValidityYears()) : null);
        return certificate;
    }
}
