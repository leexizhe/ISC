package sg.isc.registration.participant;

import static sg.isc.registration.common.ErrorCode.PARTICIPANT_NOT_FOUND;
import static sg.isc.registration.common.ErrorCode.PHOTO_INVALID;
import static sg.isc.registration.common.ErrorCode.PHOTO_NOT_FOUND;

import io.micrometer.core.instrument.MeterRegistry;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import sg.isc.registration.core.PassportPhoto;

/** Passport photos: stored normalised in participant_photo and printed on the e-certificate. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ParticipantPhotoService {

    private static final String PHOTOS_METRIC = "isc.participant.photos";

    private final ParticipantRepository participantRepository;
    private final ParticipantPhotoRepository participantPhotoRepository;
    private final MeterRegistry meterRegistry;
    private final Clock clock;

    /** Saves or replaces the participant's photo. The browser crops it to 7:9; this re-checks and re-encodes it. */
    @Transactional
    public ParticipantResponse save(Long participantId, MultipartFile file) {
        Participant participant = getParticipantForUpdate(participantId);
        byte[] photo = normalisePhoto(participantId, file);
        participantPhotoRepository.upsert(participantId, photo);
        participant.setPhotoUpdatedAt(clock.instant());
        meterRegistry.counter(PHOTOS_METRIC, "action", "saved").increment();
        log.info("Participant photo saved participantId={} bytes={}", participantId, photo.length);
        return ParticipantResponse.from(participant);
    }

    @Transactional(readOnly = true)
    public byte[] photo(Long participantId) {
        return findPhoto(participantId).orElseThrow(() -> {
            log.warn("Participant photo not found participantId={}", participantId);
            return new ParticipantException("No photo for participant " + participantId, PHOTO_NOT_FOUND);
        });
    }

    /** The photo for the certificate, if the participant has one. */
    @Transactional(readOnly = true)
    public Optional<byte[]> findPhoto(Long participantId) {
        return participantPhotoRepository.findById(participantId).map(ParticipantPhoto::getContent);
    }

    @Transactional
    public void delete(Long participantId) {
        Participant participant = getParticipantForUpdate(participantId);
        if (participantPhotoRepository.deleteByParticipantId(participantId) == 0) {
            log.warn("Participant photo not found for delete participantId={}", participantId);
            throw new ParticipantException("No photo for participant " + participantId, PHOTO_NOT_FOUND);
        }
        participant.setPhotoUpdatedAt(null);
        meterRegistry.counter(PHOTOS_METRIC, "action", "deleted").increment();
        log.info("Participant photo deleted participantId={}", participantId);
    }

    // Locks the participant row for the rest of the transaction; see ParticipantRepository.findByIdForUpdate.
    private Participant getParticipantForUpdate(Long participantId) {
        return participantRepository
                .findByIdForUpdate(participantId)
                .orElseThrow(() ->
                        new ParticipantException("Participant not found: " + participantId, PARTICIPANT_NOT_FOUND));
    }

    private static byte[] normalisePhoto(Long participantId, MultipartFile file) {
        try {
            return PassportPhoto.normalise(file.getBytes());
        } catch (PassportPhoto.InvalidPhotoException ex) {
            log.warn("Participant photo rejected participantId={} reason={}", participantId, ex.getMessage());
            throw new ParticipantException(ex.getMessage(), PHOTO_INVALID);
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot read uploaded photo", ex);
        }
    }
}
