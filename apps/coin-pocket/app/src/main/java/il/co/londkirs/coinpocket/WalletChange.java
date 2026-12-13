package il.co.londkirs.coinpocket;

import java.math.BigDecimal;
import java.util.Locale;

final class WalletChange {
    // Use the collection clock, including its local daylight-saving transitions.
    static int day(long at){return DailyTime.dayNumber(at);}
    static String since(long now){
        return DailyTime.open(now)?"מהיום ב־10:00":"מאתמול ב־10:00";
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
    static boolean showBadge(long current,long previous){
        return current>=0 && previous>=0 && current!=previous;
    }
    static String delta(int index,long current,long previous){
        if(current<0 || previous<0)return "—";
        long change=current-previous;
        return (change>0?"+":change<0?"−":"")+value(index,Math.abs(change));
    }
}
