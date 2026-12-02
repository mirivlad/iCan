package top.mirv.ican;
import java.time.*;
public class DayTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args) {
        ZoneId zone=ZoneId.of("Europe/Amsterdam");
        LocalDate d=LocalDate.of(2026,12,2);
        long start=Day.start(d,5,zone);
        check(Day.date(start,5,zone).equals(d));
        check(Day.date(start-1,5,zone).equals(d.minusDays(1)));
        check(Day.date(start+22*3600000L,5,zone).equals(d));
        LocalDate dst=LocalDate.of(2026,3,28);
        check(Day.start(dst.plusDays(1),5,zone)-Day.start(dst,5,zone)==23*3600000L);
        check(Day.csv("a,\"b").equals("\"a,\"\"b\""));
        check(Day.csv("=1+1").equals("\"'=1+1\""));
        System.out.println("Day/CSV: 6 assertions passed");
    }
}
