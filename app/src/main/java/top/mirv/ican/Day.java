package top.mirv.ican;
import java.time.*;
final class Day {
    static LocalDate date(long millis, int hour, ZoneId zone) {
        ZonedDateTime z = Instant.ofEpochMilli(millis).atZone(zone);
        return z.toLocalTime().isBefore(LocalTime.of(hour,0)) ? z.toLocalDate().minusDays(1) : z.toLocalDate();
    }
    static long start(LocalDate day, int hour, ZoneId zone) {
        return day.atTime(hour,0).atZone(zone).toInstant().toEpochMilli();
    }
    static String csv(String value) {
        if (value == null) value = "";
        // Neutralize spreadsheet formula injection in user-entered text.
        if (value.trim().matches("(?s)^[=+@-].*") || value.startsWith("\t") || value.startsWith("\r") || value.startsWith("\n")) value = "'" + value;
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
