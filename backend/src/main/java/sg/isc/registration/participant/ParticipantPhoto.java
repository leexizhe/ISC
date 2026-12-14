package sg.isc.registration.participant;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** A participant's passport photo: a normalised JPEG (see {@code core.PassportPhoto}), one per participant. */
@Entity
@Table(name = "participant_photo")
@Getter
@Setter
public class ParticipantPhoto {

    @Id
    private Long participantId;

    private byte[] content;
}
