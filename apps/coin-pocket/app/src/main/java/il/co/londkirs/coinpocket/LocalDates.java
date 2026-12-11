package il.co.londkirs.coinpocket;

import java.text.DateFormat;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

final class LocalDates {
    private static final Locale HEBREW = new Locale("he", "IL");
    private static final String[] MONTHS = {"תשרי","חשוון","כסלו","טבת","שבט","אדר","ניסן","אייר","סיוון","תמוז","אב","אלול"};

    static String stamp(long time) {
        if(time<=0)return "—";
        return DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(time))
                +" · "+hebrew(time,true);
    }

    static String day(long time) {
        return new SimpleDateFormat("dd/MM",Locale.ROOT).format(new Date(time))+"\n"+hebrew(time,false);
    }

    static boolean sameSiteDay(String value,long time){
        for(String pattern:new String[]{"yyyy-MM-dd","yyyy/MM/dd","MMM d, yyyy","d MMM yyyy","dd.MM.yyyy","dd/MM/yyyy"}){
            SimpleDateFormat format=new SimpleDateFormat(pattern,Locale.US);
            format.setLenient(false);
            ParsePosition position=new ParsePosition(0);
            Date date=format.parse(value,position);
            if(date!=null && (position.getIndex()==value.length() || " T,".indexOf(value.charAt(position.getIndex()))>=0))
                return format.format(date).equals(format.format(new Date(time)));
        }
        return false;
    }

    static String siteDate(String value) {
        for(String pattern:new String[]{"yyyy-MM-dd","yyyy/MM/dd","MMM d, yyyy","d MMM yyyy","dd.MM.yyyy","dd/MM/yyyy"}){
            SimpleDateFormat format=new SimpleDateFormat(pattern,Locale.US);
            format.setLenient(false);
            ParsePosition position=new ParsePosition(0);
            Date date=format.parse(value,position);
            if(date!=null && (position.getIndex()==value.length() || " T,".indexOf(value.charAt(position.getIndex()))>=0))
                return value+" · "+hebrew(date.getTime(),true);
        }
        return value;
    }

    static String hebrew(long time,boolean includeYear) {
        if(android.os.Build.VERSION.SDK_INT>=24)return PlatformHebrew.format(time,includeYear);
        Calendar local=Calendar.getInstance();
        local.setTimeInMillis(time);
        Calendar utc=Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.clear();
        utc.set(local.get(Calendar.YEAR),local.get(Calendar.MONTH),local.get(Calendar.DAY_OF_MONTH));
        long date=utc.getTimeInMillis()/86400000L;
        int year=local.get(Calendar.YEAR)+3760;
        while(newYear(year+1)<=date)year++;
        while(newYear(year)>date)year--;
        int length=(int)(newYear(year+1)-newYear(year));
        boolean leap=(7*year+1)%19<7;
        int[] lengths={30,length%10==5?30:29,length%10==3?29:30,29,30,leap?30:29,leap?29:0,30,29,30,29,30,29};
        int day=(int)(date-newYear(year));
        int month=0;
        while(day>=lengths[month])day-=lengths[month++];
        String name=leap && month==5?"אדר א׳":leap && month==6?"אדר ב׳":MONTHS[month>=7?month-1:month];
        return formatDate(day+1,name,year,includeYear);
    }

    // Days from the Hebrew epoch to Tishrei, including the postponement rules.
    private static long elapsed(int year) {
        long months=(235L*year-234)/19;
        long parts=12084+13753*months;
        long day=29*months+parts/25920;
        return (3*(day+1))%7<3?day+1:day;
    }

    private static long newYear(int year) {
        long day=elapsed(year);
        long correction=elapsed(year+1)-day==356?2:day-elapsed(year-1)==382?1:0;
        return -2092590+day+correction;
    }

    private static String formatDate(int day,String month,int year,boolean includeYear) {
        return letters(day)+" "+month+(includeYear?" "+letters(year%1000):"");
    }

    private static String letters(int number) {
        StringBuilder result=new StringBuilder();
        while(number>=400){result.append('ת');number-=400;}
        if(number>=100){result.append("קרש".charAt(number/100-1));number%=100;}
        if(number==15 || number==16)result.append(number==15?"טו":"טז");
        else {
            if(number>=10){result.append("יכלמנסעפצ".charAt(number/10-1));number%=10;}
            if(number!=0)result.append("אבגדהוזחט".charAt(number-1));
        }
        if(result.length()==1)result.append('׳');
        else if(result.length()>1)result.insert(result.length()-1,'״');
        return result.toString();
    }

    private static final class PlatformHebrew {
        static String format(long time,boolean includeYear) {
            android.icu.util.ULocale locale=android.icu.util.ULocale.forLocale(HEBREW).setKeywordValue("calendar","hebrew");
            android.icu.util.Calendar date=android.icu.util.Calendar.getInstance(locale);
            date.setTimeInMillis(time);
            android.icu.text.SimpleDateFormat formatter=new android.icu.text.SimpleDateFormat("MMMM",locale);
            return formatDate(date.get(android.icu.util.Calendar.DAY_OF_MONTH),formatter.format(new Date(time)),
                    date.get(android.icu.util.Calendar.YEAR),includeYear);
        }
    }
}
