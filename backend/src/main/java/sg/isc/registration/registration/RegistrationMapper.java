package sg.isc.registration.registration;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import sg.isc.registration.certificate.Certificate;
import sg.isc.registration.certificate.CertificateRepository;
import sg.isc.registration.participant.Participant;
import sg.isc.registration.session.ExamSession;

/** Maps registrations to DTOs, batch-loading certificates. Call inside a transaction. */
@Component
public class RegistrationMapper {

    private final CertificateRepository certificates;

    public RegistrationMapper(CertificateRepository certificates) {
        this.certificates = certificates;
    }

    public List<RegistrationDto> toDtos(List<Registration> regs) {
        List<Long> passedIds = regs.stream()
                .filter(r -> r.getStatus() == Registration.Status.PASSED)
                .map(Registration::getId)
                .toList();
        Map<Long, Certificate> certs = passedIds.isEmpty()
                ? Map.of()
                : certificates.findByRegistrationIdIn(passedIds).stream()
                        .collect(Collectors.toMap(c -> c.getRegistration().getId(), Function.identity()));
        return regs.stream().map(r -> toDto(r, certs.get(r.getId()))).toList();
    }

    public RegistrationDto toDto(Registration r) {
        return toDtos(List.of(r)).getFirst();
    }

    private static RegistrationDto toDto(Registration r, Certificate cert) {
        Participant p = r.getParticipant();
        ExamSession s = r.getExamSession();
        return new RegistrationDto(
                r.getId(),
                p.getId(),
                p.getFullName(),
                p.getResidency(),
                p.getIdNumber(),
                p.getNationality(),
                p.getEmail(),
                p.getMobile(),
                p.getCompany(),
                r.getCourse().getId(),
                r.getCourse().getCode(),
                r.getCourse().getName(),
                r.getStatus(),
                r.getAttemptNo(),
                r.getRemarks(),
                r.getResult(),
                r.getAssessorRemarks(),
                r.getRegisteredAt(),
                r.getResultRecordedAt(),
                s == null ? null : s.getId(),
                s == null ? null : s.getExamDate(),
                cert == null ? null : cert.getId(),
                cert == null ? null : cert.getCertNo());
    }
}
