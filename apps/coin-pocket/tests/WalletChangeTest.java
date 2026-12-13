package il.co.londkirs.coinpocket;
import java.time.Instant;
import java.util.TimeZone;
class WalletChangeTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    static int day(String iso){return WalletChange.day(Instant.parse(iso).toEpochMilli());}
    public static void main(String[] args){
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Jerusalem"));
        check(day("2026-12-12T22:00:00Z")==day("2026-12-12T21:59:59Z"));
        check(day("2026-12-13T08:00:00Z")==day("2026-12-13T07:59:59Z")+1);
        check(day("2026-12-12T08:00:00Z")==day("2026-12-13T07:59:59Z"));
        check(day("2026-07-01T07:00:00Z")==day("2026-07-01T06:59:59Z")+1);
        check(day("2026-03-26T08:00:00Z")==day("2026-03-27T06:59:59Z"));
        check(day("2026-10-24T07:00:00Z")==day("2026-10-25T07:59:59Z"));
        check(!WalletChange.showBadge(687,687));
        check(!WalletChange.showBadge(0,0));
        check(!WalletChange.showBadge(-1,42));
        check(!WalletChange.showBadge(42,-1));
        check(WalletChange.showBadge(687,680));
        check(WalletChange.showBadge(680,687));
        check(WalletChange.delta(0,687,580).equals("+107"));
        check(WalletChange.delta(3,12,11).equals("+1"));
        check(WalletChange.delta(3,1,12).equals("−11"));
        check(WalletChange.delta(0,687,687).equals("0"));
        check(WalletChange.delta(1,2341,2400).equals("−₪0.59"));
        check(WalletChange.delta(2,687,580).equals("+$1.07"));
        check(WalletChange.delta(2,687,-1).equals("—"));
        check(WalletChange.agorot("₪23.41")==2341);
        check(WalletChange.agorot("23,41 ₪")==2341);
        check(WalletChange.agorot("ILS 1,234.56")==123456);
        check(WalletChange.agorot("$6.87")==-1);
        System.out.println("PASS: deltas, currency, 10:00, midnight and DST");
    }
}
