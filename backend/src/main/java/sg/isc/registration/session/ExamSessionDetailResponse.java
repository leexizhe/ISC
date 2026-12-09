package sg.isc.registration.session;

import java.util.List;
import sg.isc.registration.registration.RegistrationResponse;

public record ExamSessionDetailResponse(ExamSessionResponse session, List<RegistrationResponse> registrations) {}
