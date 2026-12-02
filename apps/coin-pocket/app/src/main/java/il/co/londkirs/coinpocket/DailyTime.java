package il.co.londkirs.coinpocket;

import java.util.Calendar;

final class DailyTime {
    static final int DEFAULT_MINUTE = 10 * 60 + 15;

    static int dayNumber(long time) {
        Calendar local=Calendar.getInstance();
        local.setTimeInMillis(time);
        Calendar date=Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
        date.clear();
        date.set(local.get(Calendar.YEAR),local.get(Calendar.MONTH),local.get(Calendar.DAY_OF_MONTH));
        return (int)(date.getTimeInMillis()/86400000L);
    }

    static boolean confirmedToday(long confirmed, long now) {
        if (confirmed <= 0) return false;
        Calendar first = Calendar.getInstance();
        Calendar second = Calendar.getInstance();
        first.setTimeInMillis(confirmed);
        second.setTimeInMillis(now);
        return first.get(Calendar.YEAR) == second.get(Calendar.YEAR)
            && first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR);
    }

    static long next(long now, int minute, int retryHours, long confirmed) {
        Calendar at = Calendar.getInstance();
        at.setTimeInMillis(now);
        if (confirmedToday(confirmed, now)) at.add(Calendar.DATE, 1);
        at.set(Calendar.HOUR_OF_DAY, minute / 60);
        at.set(Calendar.MINUTE, minute % 60);
        at.set(Calendar.SECOND, 0);
        at.set(Calendar.MILLISECOND, 0);
        if (at.getTimeInMillis() <= now) {
            Calendar tomorrow = (Calendar) at.clone();
            tomorrow.add(Calendar.DATE, 1);
            if (retryHours > 0) {
                int day = at.get(Calendar.DAY_OF_YEAR);
                while (at.getTimeInMillis() <= now) at.add(Calendar.HOUR_OF_DAY, retryHours);
                if (at.get(Calendar.DAY_OF_YEAR) == day) return at.getTimeInMillis();
            }
            return tomorrow.getTimeInMillis();
        }
        return at.getTimeInMillis();
    }
}
