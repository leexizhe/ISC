package sg.isc.registration.participant;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import sg.isc.registration.common.BusinessException;
import sg.isc.registration.participant.ParticipantDtos.ParticipantInput;

@Service
public class ParticipantService {

    private final ParticipantRepository participants;

    public ParticipantService(ParticipantRepository participants) {
        this.participants = participants;
    }

    /**
     * Finds the participant by identity document (creating one if new) and refreshes their particulars. The input must
     * already have passed {@link ValidParticipant}.
     */
    @Transactional
    public Participant upsert(ParticipantInput in) {
        String idKey = idKeyOf(in);
        Participant p = participants.findByIdKey(idKey).orElseGet(Participant::new);
        p.setIdKey(idKey);
        p.setResidency(in.residency());
        p.setFullName(in.fullName().trim().toUpperCase());
        p.setDateOfBirth(in.dateOfBirth());
        p.setEmail(in.email().trim().toLowerCase());
        p.setMobile(in.mobile().trim());
        p.setCompany(blankToNull(in.company()));
        p.setCocGrade(blankToNull(in.cocGrade()));
        p.setCocNumber(blankToNull(in.cocNumber()));
        if (in.residency() == Participant.Residency.LOCAL) {
            p.setNric(SingaporeIdValidator.normalise(in.nric()));
            p.setCitizenship(in.citizenship());
            p.setPassportNo(null);
            p.setNationality("SINGAPORE");
            p.setPassportExpiry(null);
            p.setFin(null);
        } else {
            p.setNric(null);
            p.setCitizenship(null);
            p.setPassportNo(in.passportNo().trim().toUpperCase());
            p.setNationality(in.nationality().trim().toUpperCase());
            p.setPassportExpiry(in.passportExpiry());
            p.setFin(StringUtils.hasText(in.fin()) ? SingaporeIdValidator.normalise(in.fin()) : null);
        }
        return participants.save(p);
    }

    private static String idKeyOf(ParticipantInput in) {
        return in.residency() == Participant.Residency.LOCAL
                ? Participant.idKeyForNric(SingaporeIdValidator.normalise(in.nric()))
                : Participant.idKeyForPassport(in.nationality(), in.passportNo());
    }

    /** Counter lookup by NRIC or passport number, used to pre-fill a returning participant. */
    @Transactional(readOnly = true)
    public Optional<Participant> lookup(String idNumber) {
        String v = idNumber == null ? "" : idNumber.trim().toUpperCase();
        if (v.isEmpty()) {
            return Optional.empty();
        }
        Optional<Participant> byNric = participants.findByNric(v);
        if (byNric.isPresent()) {
            return byNric;
        }
        List<Participant> byPassport = participants.findByPassportNoIgnoreCase(v);
        return byPassport.size() == 1 ? Optional.of(byPassport.getFirst()) : Optional.empty();
    }

    @Transactional(readOnly = true)
    public List<Participant> search(String q) {
        PageRequest page = PageRequest.of(0, 50);
        return StringUtils.hasText(q)
                ? participants.search(q.trim(), page)
                : participants.findAllByOrderByUpdatedAtDesc(page);
    }

    @Transactional(readOnly = true)
    public Participant get(Long id) {
        return participants.findById(id).orElseThrow(() -> BusinessException.notFound("Participant", id));
    }

    private static String blankToNull(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }
}
