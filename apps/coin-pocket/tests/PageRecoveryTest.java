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
            check(steps.remaining(wait+10000)==50000);
            check(steps.remaining(wait+30000)==30000);
            check(steps.remaining(wait+59999)==1);
            check(steps.remaining(wait+60000)==0);
            wait+=PageRecovery.LOAD_GRACE_MS;
        }
        check(wait==180000);
        steps.loading(38000);
        steps.observe(70000,75,2);
        check(steps.remaining(74000)==41000);
        steps.observe(90000,75,2);
        check(steps.remaining(90000)==25000);
        steps.observe(95000,90,2);
        check(steps.remaining(95000)==45000);
        steps.observe(139000,100,3);
        check(steps.remaining(139000)==4000);
        check(steps.remaining(143000)==0);
        steps.loading(150000);
        check(steps.remaining(150000)==60000);
        check(!PageRecovery.exhausted(3,false) && PageRecovery.exhausted(4,false));
        System.out.println("PASS: late replies, duplicate callbacks, 60s minimum, 45s progress grace, 105s cap and wallet fallback");
    }
}
