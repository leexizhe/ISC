package sg.isc.registration.participant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ParticipantPhotoRepository extends JpaRepository<ParticipantPhoto, Long> {

    // One atomic statement, so two uploads for the same participant cannot both try to insert: the later one wins.
    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO participant_photo (participant_id, content) VALUES (:participantId, :content) AS incoming
            ON DUPLICATE KEY UPDATE content = incoming.content
            """)
    void upsert(@Param("participantId") Long participantId, @Param("content") byte[] content);

    @Modifying
    @Query("DELETE FROM ParticipantPhoto p WHERE p.participantId = :participantId")
    int deleteByParticipantId(@Param("participantId") Long participantId);
}
