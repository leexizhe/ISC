package sg.isc.registration.mail;

import java.util.List;
import java.util.Objects;
import sg.isc.registration.core.SingaporeIdValidator;
import sg.isc.registration.participant.Participant;

/** One line of the coordinator's roster, used by both the HTML template and the CSV attachment. */
public record RosterRow(
        int no,
        String name,
        String id,
        String residency,
        String nationality,
        String company,
        String mobile,
        int attempt) {

    public static final List<String> CSV_HEADER =
            List.of("No", "Name", "ID (masked)", "Residency", "Nationality", "Company", "Mobile", "Attempt");

    public static RosterRow from(int no, SessionMailData.RosterEntry entry) {
        Participant participant = entry.participant();
        return new RosterRow(
                no,
                participant.getFullName(),
                SingaporeIdValidator.mask(participant.getIdNumber()),
                participant.getResidency().getLabel(),
                Objects.toString(participant.getNationality(), ""),
                Objects.toString(participant.getCompany(), ""),
                participant.getMobile(),
                entry.registration().getAttemptNo());
    }

    public List<?> toCsvFields() {
        return List.of(no, name, id, residency, nationality, company, mobile, attempt);
    }
}
