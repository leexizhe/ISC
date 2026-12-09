package sg.isc.registration.core;

import java.util.List;
import java.util.stream.Collectors;

/** RFC 4180 CSV with every field quoted and spreadsheet formula injection neutralised. */
public final class CsvFormatter {

    private static final String LINE_END = "\r\n";
    private static final String FORMULA_PREFIXES = "=+-@";

    private CsvFormatter() {}

    public static String format(List<String> header, List<List<?>> rows) {
        StringBuilder csv = new StringBuilder(line(header));
        rows.forEach(row -> csv.append(line(row)));
        return csv.toString();
    }

    private static String line(List<?> values) {
        return values.stream().map(CsvFormatter::field).collect(Collectors.joining(",")) + LINE_END;
    }

    private static String field(Object value) {
        String text = value == null ? "" : String.valueOf(value);
        if (isFormula(text)) {
            text = "'" + text;
        }
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private static boolean isFormula(String text) {
        return !text.isEmpty() && FORMULA_PREFIXES.indexOf(text.charAt(0)) >= 0;
    }
}
