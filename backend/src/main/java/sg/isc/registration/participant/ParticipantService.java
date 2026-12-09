package sg.isc.registration.participant;

import static sg.isc.registration.common.ErrorCode.PARTICIPANT_NOT_FOUND;
import static sg.isc.registration.common.ErrorCode.PARTICIPANT_TOO_YOUNG;
import static sg.isc.registration.common.ErrorCode.PASSPORT_EXPIRED;
import static sg.isc.registration.participant.Participant.LOCAL_NATIONALITY;
import static sg.isc.registration.participant.Participant.Residency.FOREIGNER;

import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import sg.isc.registration.common.PageQuery;
import sg.isc.registration.common.PageResponse;
import sg.isc.registration.core.SingaporeIdValidator;
import sg.isc.registration.registration.RegistrationAssembler;
import sg.isc.registration.registration.RegistrationRepository;

@Slf4j
@Service
@RequiredArgsConstructor
public class ParticipantService {

    private static final int MIN_AGE_YEARS = 16;
    private static final Sort RECENTLY_UPDATED = Sort.by(Sort.Direction.DESC, "updatedAt");
    private static final Sort BY_NAME = Sort.by("fullName");

    private final ParticipantRepository participantRepository;
    private final RegistrationRepository registrationRepository;
    private final RegistrationAssembler registrationAssembler;
    private final Clock clock;

    /** Finds the participant by identity document (creating one if new) and refreshes their particulars. */
    @Transactional
    public Participant upsert(ParticipantRequest request) {
        LocalDate today = LocalDate.now(clock);
        validateMinimumAge(request, today);
        validatePassportNotExpired(request, today);

        String idKey = request.toIdKey();
        Participant participant = participantRepository.findByIdKey(idKey).orElseGet(Participant::new);
        boolean isNew = participant.getId() == null;
        applyParticulars(participant, idKey, request);
        Participant saved = participantRepository.save(participant);
        log.info(
                "Participant {} participantId={} residency={}",
                isNew ? "created" : "updated",
                saved.getId(),
                saved.getResidency());
        return saved;
    }

    /** Counter lookup by NRIC or passport number, used to pre-fill a returning participant. */
    @Transactional(readOnly = true)
    public ParticipantResponse lookup(String idNumber) {
        String normalised = SingaporeIdValidator.normalise(idNumber);
        return participantRepository
                .findByNric(normalised)
                .or(() -> findUniqueByPassport(normalised))
                .map(ParticipantResponse::from)
                .orElseThrow(() ->
                        new ParticipantException("No participant with ID number " + normalised, PARTICIPANT_NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public PageResponse<ParticipantResponse> search(String query, PageQuery pageQuery) {
        String q = StringUtils.hasText(query) ? query.trim() : null;
        Sort sort = q == null ? RECENTLY_UPDATED : BY_NAME;
        return PageResponse.from(
                participantRepository.search(q, pageQuery.toPageable(sort)),
                participants ->
                        participants.stream().map(ParticipantResponse::from).toList());
    }

    @Transactional(readOnly = true)
    public ParticipantDetailResponse detail(Long participantId) {
        Participant participant = participantRepository
                .findById(participantId)
                .orElseThrow(() ->
                        new ParticipantException("Participant not found: " + participantId, PARTICIPANT_NOT_FOUND));
        return new ParticipantDetailResponse(
                ParticipantResponse.from(participant),
                registrationAssembler.toResponses(
                        registrationRepository.findByParticipantIdOrderByRegisteredAtDesc(participantId)));
    }

    private void validateMinimumAge(ParticipantRequest request, LocalDate today) {
        if (Period.between(request.dateOfBirth(), today).getYears() >= MIN_AGE_YEARS) {
            return;
        }
        log.warn("Participant below minimum age dateOfBirth={} minAgeYears={}", request.dateOfBirth(), MIN_AGE_YEARS);
        throw new ParticipantException(
                "Participant must be at least " + MIN_AGE_YEARS + " years old", PARTICIPANT_TOO_YOUNG);
    }

    private void validatePassportNotExpired(ParticipantRequest request, LocalDate today) {
        if (request.residency() != FOREIGNER || request.passportExpiry().isAfter(today)) {
            return;
        }
        log.warn("Passport expired passportExpiry={} today={}", request.passportExpiry(), today);
        throw new ParticipantException("Passport has expired on " + request.passportExpiry(), PASSPORT_EXPIRED);
    }

    private Optional<Participant> findUniqueByPassport(String passportNo) {
        List<Participant> matches = participantRepository.findByPassportNoIgnoreCase(passportNo);
        // The same passport number can exist for two nationalities; only an unambiguous match pre-fills the form.
        return matches.size() == 1 ? Optional.of(matches.getFirst()) : Optional.empty();
    }

    private static void applyParticulars(Participant participant, String idKey, ParticipantRequest request) {
        participant.setIdKey(idKey);
        participant.setResidency(request.residency());
        participant.setFullName(request.fullName().trim().toUpperCase(Locale.ROOT));
        participant.setDateOfBirth(request.dateOfBirth());
        participant.setEmail(request.email().trim().toLowerCase(Locale.ROOT));
        participant.setMobile(request.mobile().trim());
        participant.setCompany(blankToNull(request.company()));
        participant.setCocGrade(blankToNull(request.cocGrade()));
        participant.setCocNumber(blankToNull(request.cocNumber()));
        switch (request.residency()) {
            case LOCAL -> {
                participant.setNric(SingaporeIdValidator.normalise(request.nric()));
                participant.setCitizenship(request.citizenship());
                participant.setPassportNo(null);
                participant.setNationality(LOCAL_NATIONALITY);
                participant.setPassportExpiry(null);
                participant.setFin(null);
            }
            case FOREIGNER -> {
                participant.setNric(null);
                participant.setCitizenship(null);
                participant.setPassportNo(request.passportNo().trim().toUpperCase(Locale.ROOT));
                participant.setNationality(request.nationality().trim().toUpperCase(Locale.ROOT));
                participant.setPassportExpiry(request.passportExpiry());
                participant.setFin(blankToNull(SingaporeIdValidator.normalise(request.fin())));
            }
        }
    }

    private static String blankToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
