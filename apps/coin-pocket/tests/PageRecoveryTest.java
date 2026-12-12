package il.co.londkirs.coinpocket;

class PageRecoveryTest {
    static void check(boolean condition){if(!condition)throw new AssertionError();}
    public static void main(String[] args){
        PageRecovery steps=new PageRecovery();
        int scan=steps.begin();
        check(steps.take(scan));
        check(!steps.take(scan)); // delayed timeout after successful result
        int lost=steps.begin();
        check(steps.take(lost)); // timer won
        int retry=steps.begin();
        check(!steps.take(lost)); // stale response must not trigger a second check
        check(steps.take(retry));
        long wait=0;
        for(int n=0;n<3;n++){
            check(PageRecovery.exhausted(n,true)==(n==2));
            steps.loading(wait);
            check(steps.remaining(wait+10000)==25000);
            check(steps.remaining(wait+30000)==5000);
            check(steps.remaining(wait+34999)==1);
            check(steps.remaining(wait+35000)==0);
            wait+=PageRecovery.LOAD_GRACE_MS;
        }
        check(wait==105000 && wait+PageRecovery.LOAD_GRACE_MS<150000);
        check(!PageRecovery.exhausted(3,false) && PageRecovery.exhausted(4,false));
        System.out.println("PASS: late replies, duplicate callbacks, 35s minimum waits and wallet fallback");
    }
}
