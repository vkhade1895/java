package modern;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/**
 * The java.time classes for one moment (LocalDate, LocalDateTime, ZonedDateTime, Instant),
 * Duration vs Period, a shared DateTimeFormatter, a daylight-saving trap, and a fixed Clock
 * for tests.
 *
 * <p>Keywords: java.time, LocalDate, LocalDateTime, ZonedDateTime, Instant, UTC, ZoneId,
 * Duration vs Period, DateTimeFormatter, SimpleDateFormat, thread-safe, immutable, daylight
 * saving time (DST), plusDays vs plusHours, Clock.fixed, testing with a clock.
 *
 * <p>First written: 2026-12-01.
 */
public class DateTimeDemo {

    private static final ZoneId LONDON = ZoneId.of("Europe/London");

    // A fixed clock always says the same time, so this program prints the same on every run.
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-07-01T09:30:00Z"), LONDON);

    // DateTimeFormatter can't change after it is made, so one static copy is safe to share
    // between threads. The old SimpleDateFormat is NOT thread-safe: it keeps its work in a
    // field, so two threads sharing one copy can get wrong dates or exceptions.
    // Pattern letters: MM = month, mm = minutes, HH = hours 0-23, hh = hours 1-12, and
    // yyyy = year. YYYY is a "week-based year": it gives the wrong year near New Year.
    private static final DateTimeFormatter UK_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public static void main(String[] args) {
        sameMoment();
        durationAndPeriod();
        formatAndParse();
        daylightSaving();
    }

    // One moment, four classes:
    // - Instant: a point on the UTC timeline. Store and send timestamps as Instants, and
    //   turn them into local time only to show them to a person.
    // - ZonedDateTime: date, time and time zone (with the zone's daylight-saving rules).
    //   London is on summer time (UTC+1) in July, so it shows 10:30, not 09:30.
    // - LocalDateTime: date and time with NO zone, so not an exact moment: 10:30 in London
    //   and 10:30 in India are different moments. Don't use it for timestamps.
    // - LocalDate: only a date, like a birthday.
    // All of them are immutable: plusDays(1) returns a new object, so a line like
    // "date.plusDays(1);" on its own changes nothing.
    private static void sameMoment() {
        Instant now = Instant.now(CLOCK);
        ZonedDateTime zoned = ZonedDateTime.now(CLOCK);
        LocalDateTime local = LocalDateTime.now(CLOCK);
        LocalDate today = LocalDate.now(CLOCK);
        System.out.println("Instant:       " + now);      // 2026-07-01T09:30:00Z
        System.out.println("ZonedDateTime: " + zoned);    // 2026-07-01T10:30+01:00[Europe/London]
        System.out.println("LocalDateTime: " + local);    // 2026-07-01T10:30
        System.out.println("LocalDate:     " + today);    // 2026-07-01

        ZonedDateTime inIndia = now.atZone(ZoneId.of("Asia/Kolkata"));
        System.out.println("same Instant shown in India: " + inIndia.toLocalTime()); // 15:00
    }

    // Duration: an exact amount of time, in hours, minutes and seconds.
    // Period: an amount of calendar time, in years, months and days. Months and days are not
    // all the same length, so a Period is not a fixed number of seconds.
    private static void durationAndPeriod() {
        Duration meeting = Duration.between(LocalTime.of(9, 0), LocalTime.of(10, 45));
        // PT1H45M = 105 minutes
        System.out.println("Duration: " + meeting + " = " + meeting.toMinutes() + " minutes");

        Period age = ageOn(LocalDate.of(1990, 5, 20), CLOCK);
        // P36Y1M11D = 36 full years
        System.out.println("Period: " + age + " = " + age.getYears() + " full years");
    }

    // Code that calls LocalDate.now() gives a different answer every day, so a test can't
    // check it. Take a Clock instead: the app passes Clock.systemUTC(), and a test passes
    // Clock.fixed(...), like CLOCK above, so the answer never changes.
    static Period ageOn(LocalDate birthday, Clock clock) {
        return Period.between(birthday, LocalDate.now(clock));
    }

    private static void formatAndParse() {
        LocalDateTime local = LocalDateTime.now(CLOCK);
        System.out.println("format: " + local.format(UK_FORMAT));        // 01/07/2026 10:30
        LocalDateTime parsed = LocalDateTime.parse("25/12/2026 18:00", UK_FORMAT);
        System.out.println("parse:  " + parsed);                         // 2026-12-25T18:00
    }

    // Daylight saving: on 29 March 2026 the clocks in London jump from 01:00 to 02:00, so
    // that day has only 23 hours.
    // - plusDays(1), the same as plus(Period.ofDays(1)), keeps the wall-clock time: 12:00.
    // - plusHours(24), the same as plus(Duration.ofHours(24)), adds 24 real hours: 13:00.
    // Use a region like Europe/London, not a fixed offset like +01:00, so these rules apply.
    private static void daylightSaving() {
        ZonedDateTime start = ZonedDateTime.of(2026, 3, 28, 12, 0, 0, 0, LONDON);
        ZonedDateTime byDays = start.plusDays(1);
        ZonedDateTime byHours = start.plusHours(24);
        System.out.println("start:         " + start);    // 2026-03-28T12:00Z[Europe/London]
        System.out.println("plusDays(1):   " + byDays);   // 2026-03-29T12:00+01:00[Europe/London]
        System.out.println("plusHours(24): " + byHours);  // 2026-03-29T13:00+01:00[Europe/London]

        long realHours = Duration.between(start, byDays).toHours();
        System.out.println("real hours from start to plusDays(1): " + realHours);     // 23
    }
}
