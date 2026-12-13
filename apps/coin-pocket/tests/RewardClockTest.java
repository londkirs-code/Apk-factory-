package il.co.londkirs.coinpocket;

import java.time.Instant;
import java.util.TimeZone;

class RewardClockTest {
    static long time(String instant) { return Instant.parse(instant).toEpochMilli(); }
    static void check(boolean condition) { if (!condition) throw new AssertionError(); }

    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Jerusalem"));
        long yesterday = time("2026-12-02T08:24:00Z");
        long early = time("2026-12-03T06:07:00Z");
        long opening = time("2026-12-03T08:00:00Z");
        long collected = time("2026-12-03T08:54:00Z");
        check(!DailyTime.open(opening - 1) && DailyTime.open(opening));
        check(DailyTime.confirmedToday(yesterday, early));
        check(!DailyTime.confirmedToday(early, opening));
        check(DailyTime.nextBoundary(early) == opening);
        check(DailyTime.next(early, 615, 0, early) == opening + 15 * 60000);
        check(DailyTime.next(early, 420, 0, early) == opening);
        check(DailyTime.next(collected, 615, 0, collected) == time("2026-12-04T08:15:00Z"));
        check(DailyTime.DEFAULT_MINUTE==600);
        check(DailyTime.next(early,DailyTime.DEFAULT_MINUTE,0,yesterday)==opening);
        check(DailyTime.missed(opening,DailyTime.DEFAULT_MINUTE,0,yesterday));
        check(DailyTime.next(collected,DailyTime.DEFAULT_MINUTE,0,collected)==time("2026-12-04T08:00:00Z"));
        long due=opening+15*60000;
        check(!DailyTime.missed(due-1,615,0,0));
        check(DailyTime.missed(due,615,yesterday,yesterday));
        check(DailyTime.missed(due+3600000,615,opening,yesterday));
        check(!DailyTime.missed(due+3600000,615,due,yesterday));
        check(!DailyTime.missed(due+3600000,615,0,opening));
        check(!DailyTime.missed(early,615,0,0));
        long summer = time("2026-07-01T07:00:00Z");
        check(DailyTime.nextBoundary(summer - 1) == summer);
    }
}
