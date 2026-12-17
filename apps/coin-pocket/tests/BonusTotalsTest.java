package il.co.londkirs.coinpocket;

import java.util.HashMap;
import java.util.Map;

class BonusTotalsTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        Map<String,Integer> offers=new HashMap<>(), verified=new HashMap<>();
        offers.put("view@1/3",5);
        offers.put("view@2/3",5);
        offers.put("daily@0/1",1);
        BonusTotals a=new BonusTotals(offers,verified,false);
        check(a.tasks==2 && a.rounds==3 && a.potential==11 && a.earned==0);
        verified.put("view@0/3",5);
        verified.put("view@1/3",5);
        BonusTotals b=new BonusTotals(offers,verified,true);
        check(b.tasks==1 && b.rounds==1 && b.potential==5 && b.earned==10);
        check(b.detectedLine().equals("זוהו 3 בונוסים · עד 15 מטבעות"));
        check(b.receivedLine().equals("מומשו 2 בונוסים · התקבלו 10 מטבעות"));
        verified.put("view@2/3",5);
        verified.put("daily@0/1",1);
        BonusTotals c=new BonusTotals(offers,verified,true);
        check(c.rounds==0 && c.earned==16 && c.completed==4);
        check(BonusTotals.countdown(330).equals("בעוד 5 שעות ו־30 דקות"));
        check(BonusTotals.countdown(61).equals("בעוד שעה ודקה"));
        System.out.println("PASS: remaining rounds, verified coins, daily status and countdown");
    }
}
