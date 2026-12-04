package sg.isc.registration.participant;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Checksum validation for Singapore NRIC (S/T prefix) and FIN (F/G/M prefix) numbers.
 *
 * <p>M-series FINs (issued from 2022) use a checksum table that is not officially published, so for those only the
 * format is checked.
 */
public final class SingaporeIdValidator {

    private static final Pattern FORMAT = Pattern.compile("^[STFGM]\\d{7}[A-Z]$");
    private static final int[] WEIGHTS = {2, 7, 6, 5, 4, 3, 2};
    private static final String ST_LETTERS = "JZIHGFEDCBA";
    private static final String FG_LETTERS = "XWUTRQPNMLK";

    private SingaporeIdValidator() {}

    public static String normalise(String id) {
        return id == null ? null : id.trim().toUpperCase(Locale.ROOT);
    }

    public static boolean isValidNric(String id) {
        String v = normalise(id);
        return v != null && (v.startsWith("S") || v.startsWith("T")) && isValid(v);
    }

    public static boolean isValidFin(String id) {
        String v = normalise(id);
        return v != null && (v.startsWith("F") || v.startsWith("G") || v.startsWith("M")) && isValid(v);
    }

    private static boolean isValid(String v) {
        if (!FORMAT.matcher(v).matches()) {
            return false;
        }
        char prefix = v.charAt(0);
        if (prefix == 'M') {
            return true;
        }
        int sum = 0;
        for (int i = 0; i < 7; i++) {
            sum += (v.charAt(i + 1) - '0') * WEIGHTS[i];
        }
        if (prefix == 'T' || prefix == 'G') {
            sum += 4;
        }
        String table = (prefix == 'S' || prefix == 'T') ? ST_LETTERS : FG_LETTERS;
        return v.charAt(8) == table.charAt(sum % 11);
    }

    /** Masks all but the first character and last four, e.g. S1234567D → S****567D. */
    public static String mask(String id) {
        if (id == null || id.length() < 6) {
            return id;
        }
        return id.charAt(0) + "*".repeat(id.length() - 5) + id.substring(id.length() - 4);
    }
}
