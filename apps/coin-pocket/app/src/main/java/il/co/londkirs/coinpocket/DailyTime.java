package il.co.londkirs.coinpocket;

import java.util.Calendar;

final class DailyTime {
    static final int DEFAULT_MINUTE = 10 * 60;

    static int dayNumber(long time) {
        Calendar local=Calendar.getInstance();
        local.setTimeInMillis(time);
        if(local.get(Calendar.HOUR_OF_DAY)<10)local.add(Calendar.DATE,-1);
        Calendar date=Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
        date.clear();
        date.set(local.get(Calendar.YEAR),local.get(Calendar.MONTH),local.get(Calendar.DAY_OF_MONTH));
        return (int)(date.getTimeInMillis()/86400000L);
    }

    static boolean open(long time){Calendar c=Calendar.getInstance();c.setTimeInMillis(time);return c.get(Calendar.HOUR_OF_DAY)>=10;}

    static boolean confirmedToday(long confirmed, long now) {
        return confirmed>0 && dayNumber(confirmed)==dayNumber(now);
    }

    static boolean collectionDue(long now,long confirmed) {
        return open(now) && !confirmedToday(confirmed,now);
    }

    static boolean bonusesAllowed(long now,long confirmed,boolean readOnly) {
        return !readOnly && confirmedToday(confirmed,now);
    }

    static boolean missed(long now,int minute,long attempted,long confirmed){
        if(!open(now) || confirmedToday(confirmed,now))return false;
        Calendar due=Calendar.getInstance();
        due.setTimeInMillis(now);
        minute=Math.max(600,minute);
        due.set(Calendar.HOUR_OF_DAY,minute/60);due.set(Calendar.MINUTE,minute%60);
        due.set(Calendar.SECOND,0);due.set(Calendar.MILLISECOND,0);
        return now>=due.getTimeInMillis() && attempted<due.getTimeInMillis();
    }

    static long nextBoundary(long now){
        Calendar at=Calendar.getInstance();
        at.setTimeInMillis(now);if(open(now))at.add(Calendar.DATE,1);
        at.set(Calendar.HOUR_OF_DAY,10);at.set(Calendar.MINUTE,0);
        at.set(Calendar.SECOND,0);at.set(Calendar.MILLISECOND,0);
        return at.getTimeInMillis();
    }

    static long next(long now, int minute, int retryHours, long confirmed) {
        Calendar at = Calendar.getInstance();
        at.setTimeInMillis(now);

        minute=Math.max(600,minute);
        at.set(Calendar.HOUR_OF_DAY, minute / 60);
        at.set(Calendar.MINUTE, minute % 60);
        at.set(Calendar.SECOND, 0);
        at.set(Calendar.MILLISECOND, 0);
        if(confirmedToday(confirmed,now)){
            while(at.getTimeInMillis()<nextBoundary(now))at.add(Calendar.DATE,1);
            return at.getTimeInMillis();
        }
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
