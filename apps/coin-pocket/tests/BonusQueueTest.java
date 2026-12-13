package il.co.londkirs.coinpocket;
import java.time.Instant;
import java.util.TimeZone;

class BonusQueueTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Jerusalem"));
        long now=Instant.parse("2026-12-13T08:40:00Z").toEpochMilli();
        check(!BonusQueue.sameRound(now-3600000,now));
        check(BonusQueue.sameRound(now-600000,now));
        BonusQueue queue=new BonusQueue();
        String visit="super@2/3",sponsor="sponsored@1/2";
        queue.defer(visit,now+30000);
        queue.failed(sponsor,now+20000);
        check(queue.skipped().size()==2 && queue.next()==now+30000);
        check(!queue.release(now+29999) && queue.release(now+30000));
        check(!queue.skipped().contains(visit) && queue.skipped().contains(sponsor));
        queue.verified(visit);
        check(queue.release(now+50000) && !queue.skipped().contains(sponsor));
        queue.failed(sponsor,now+60000);
        check(!queue.release(now+149999) && queue.release(now+150000));
        queue.failed(sponsor,now+151000);
        check(queue.next()==Long.MAX_VALUE && queue.skipped().contains(sponsor));
        check(queue.outstanding.size()==1);
        queue.verified("browse%20surprise%20items@0/2");
        check(queue.reopenSurprise("browse%20surprise%20items@0/2"));
        check(!queue.reopenSurprise(visit));
        check(!queue.skipped().contains("browse%20surprise%20items@0/2"));
        queue.verified("surprise@0/2");
        check(!queue.skipped().contains("surprise@1/2"));
        System.out.println("PASS: prior cycle, independent rounds, concurrent timers and bounded retries");
    }
}
