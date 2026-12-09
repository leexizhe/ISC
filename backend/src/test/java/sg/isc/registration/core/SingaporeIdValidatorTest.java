package sg.isc.registration.core;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SingaporeIdValidatorTest {

    @ParameterizedTest
    @CsvSource({
        "S1234567D, true",
        "T1234567J, true",
        "s1234567d, true",
        "' S1234567D ', true",
        "S1234567A, false",
        "F1234567N, false",
        "S123456D, false",
        "X1234567D, false",
        "'', false"
    })
    void testIsValidNric_Checksum(String nric, boolean expected) {
        assertThat(SingaporeIdValidator.isValidNric(nric)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
        "F1234567N, true",
        "G1234567X, true",
        "M1234567K, true",
        "F1234567A, false",
        "S1234567D, false",
        "G12345X, false"
    })
    void testIsValidFin_Checksum(String fin, boolean expected) {
        assertThat(SingaporeIdValidator.isValidFin(fin)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"S1234567D, S****567D", "E12345678, E****5678", "ABC, ABC"})
    void testMask_KeepsPrefixAndLastFour(String id, String expected) {
        assertThat(SingaporeIdValidator.mask(id)).isEqualTo(expected);
    }
}
