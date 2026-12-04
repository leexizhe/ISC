package sg.isc.registration.participant;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

class SingaporeIdValidatorTest {

    @ParameterizedTest
    @ValueSource(strings = {"S1234567D", "T1234567J", "s1234567d", " S1234567D "})
    void acceptsValidNric(String nric) {
        assertThat(SingaporeIdValidator.isValidNric(nric)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"S1234567A", "F1234567N", "S123456D", "X1234567D", ""})
    void rejectsInvalidNric(String nric) {
        assertThat(SingaporeIdValidator.isValidNric(nric)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"F1234567N", "G1234567X", "M1234567K"})
    void acceptsValidFin(String fin) {
        assertThat(SingaporeIdValidator.isValidFin(fin)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"F1234567A", "S1234567D", "G12345X"})
    void rejectsInvalidFin(String fin) {
        assertThat(SingaporeIdValidator.isValidFin(fin)).isFalse();
    }

    @Test
    void masksAllButPrefixAndLastFour() {
        assertThat(SingaporeIdValidator.mask("S1234567D")).isEqualTo("S****567D");
        assertThat(SingaporeIdValidator.mask("E12345678")).isEqualTo("E****5678");
    }
}
