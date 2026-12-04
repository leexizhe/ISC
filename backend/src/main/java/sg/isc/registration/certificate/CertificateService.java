package sg.isc.registration.certificate;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import sg.isc.registration.course.Course;
import sg.isc.registration.registration.Registration;

@Service
public class CertificateService {

    private final CertificateRepository certificates;

    public CertificateService(CertificateRepository certificates) {
        this.certificates = certificates;
    }

    /**
     * Issues certificates numbered ISC-&lt;course&gt;-&lt;year&gt;-&lt;seq&gt; (e.g. ISC-PFSC-2026-00012) for every
     * registration that does not have one yet.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void issueAll(List<Registration> passed, LocalDate issueDate) {
        if (passed.isEmpty()) {
            return;
        }
        Set<Long> alreadyIssued = certificates
                .findByRegistrationIdIn(passed.stream().map(Registration::getId).toList())
                .stream()
                .map(c -> c.getRegistration().getId())
                .collect(Collectors.toSet());
        // Last sequence number used per prefix; the DB is counted once per prefix, then incremented locally.
        Map<String, Long> lastSeq = new HashMap<>();
        for (Registration r : passed) {
            if (alreadyIssued.contains(r.getId())) {
                continue;
            }
            Course course = r.getCourse();
            String prefix = "ISC-" + course.getCode() + "-" + issueDate.getYear() + "-";
            long seq = lastSeq.compute(
                    prefix, (p, last) -> (last == null ? certificates.countByCertNoStartingWith(p) : last) + 1);
            Certificate c = new Certificate();
            c.setRegistration(r);
            c.setCertNo(prefix + String.format("%05d", seq));
            c.setIssueDate(issueDate);
            c.setExpiryDate(
                    course.getCertValidityYears() > 0 ? issueDate.plusYears(course.getCertValidityYears()) : null);
            certificates.save(c);
        }
    }
}
