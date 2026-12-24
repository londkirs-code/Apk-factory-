package il.co.londkirs.coinpocket;

class WidgetStatusTest {
    static void check(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] args){
        check(WidgetStatus.of(false,true,false,false)==WidgetStatus.WAIT);
        check(WidgetStatus.of(true,false,false,false)==WidgetStatus.READY);
        check(WidgetStatus.of(true,false,false,true)==WidgetStatus.UNKNOWN);
        check(WidgetStatus.of(true,false,true,false)==WidgetStatus.BUSY);
        check(WidgetStatus.of(true,true,true,false)==WidgetStatus.DONE);
        check(WidgetStatus.of(true,true,false,true)==WidgetStatus.DONE);
        check(WidgetStatus.layout(52,58)==0);
        check(WidgetStatus.layout(116,58)==1);
        check(WidgetStatus.layout(250,50)==2);
        check(WidgetStatus.layout(260,120)==3);
        System.out.println("PASS: collection statuses and layout sizes");
    }
}
