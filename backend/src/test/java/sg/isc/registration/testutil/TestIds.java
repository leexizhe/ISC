package sg.isc.registration.testutil;

import java.util.concurrent.ThreadLocalRandom;
import sg.isc.registration.core.SingaporeIdValidator;

/** Fresh, checksum-valid identity numbers, so every test registers its own participants. */
public final class TestIds {

    private static final int NRIC_DIGITS_BOUND = 10_000_000;

    private TestIds() {}

    public static String randomNric() {
        String body = "S%07d".formatted(ThreadLocalRandom.current().nextInt(NRIC_DIGITS_BOUND));
        for (char checkLetter = 'A'; checkLetter <= 'Z'; checkLetter++) {
            if (SingaporeIdValidator.isValidNric(body + checkLetter)) {
                return body + checkLetter;
            }
        }
        throw new IllegalStateException("No check letter for " + body);
    }

    public static String randomPassportNo() {
        return "TP%08d".formatted(ThreadLocalRandom.current().nextInt(100_000_000));
    }
}
