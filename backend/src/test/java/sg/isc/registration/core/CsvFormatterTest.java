package sg.isc.registration.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class CsvFormatterTest {

    @Test
    void testFormat_QuotesEveryFieldWithCrlfLines() {
        String csv = CsvFormatter.format(List.of("No", "Name"), List.of(List.of(1, "Tan Ah Kow")));

        assertThat(csv).isEqualTo("\"No\",\"Name\"\r\n\"1\",\"Tan Ah Kow\"\r\n");
    }

    @Test
    void testFormat_EscapesEmbeddedQuotes() {
        String csv = CsvFormatter.format(List.of("Company"), List.of(List.of("Lim \"Marine\" Pte Ltd")));

        assertThat(csv).endsWith("\"Lim \"\"Marine\"\" Pte Ltd\"\r\n");
    }

    @Test
    void testFormat_NeutralisesFormulaInjection() {
        String csv = CsvFormatter.format(List.of("Name"), List.of(List.of("=HYPERLINK(\"x\")"), List.of("+65 9123")));

        assertThat(csv).contains("\"'=HYPERLINK(\"\"x\"\")\"").contains("\"'+65 9123\"");
    }
}
