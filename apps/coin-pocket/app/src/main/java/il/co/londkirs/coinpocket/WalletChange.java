package il.co.londkirs.coinpocket;

import java.math.BigDecimal;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

final class WalletChange {
    // Calendar days, independent of collection eligibility at 10:00 and DST.
    static int day(long at){
        Calendar local=Calendar.getInstance();
        local.setTimeInMillis(at);
        Calendar utc=Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.clear();
        utc.set(local.get(Calendar.YEAR),local.get(Calendar.MONTH),local.get(Calendar.DAY_OF_MONTH));
        return (int)(utc.getTimeInMillis()/86400000L);
    }
    static long agorot(String raw){
        if(raw==null)return -1;
        String s=raw.replaceAll("[\\s\\u00a0\\u200e\\u200f]","");
        if(!s.matches("(?i)(?:₪|ILS)[0-9.,]+|[0-9.,]+(?:₪|ILS)"))return -1;
        s=s.replaceAll("(?i)₪|ILS","");
        if(s.matches("[0-9]{1,3}(,[0-9]{3})+(\\.[0-9]{1,2})?"))s=s.replace(",","");
        else if(s.matches("[0-9]{1,3}(\\.[0-9]{3})+,[0-9]{2}"))s=s.replace(".","");
        if(!s.matches("[0-9]{1,10}([.,][0-9]{1,2})?"))return -1;
        return new BigDecimal(s.replace(',','.')).movePointRight(2).longValueExact();
    }
    static String value(int index,long number){
        if(number<0)return "—";
        if(index==1 || index==2)return String.format(Locale.US,"%s%d.%02d",index==1?"₪":"$",number/100,number%100);
        return String.format(Locale.US,"%,d",number);
    }
    static String delta(int index,long current,long previous){
        if(current<0 || previous<0)return "—";
        long change=current-previous;
        return (change>0?"+":change<0?"−":"")+value(index,Math.abs(change));
    }
}
