package il.co.londkirs.coinpocket;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** One key per outer round. The item progress inside Surprise never contributes coins. */
final class BonusTotals {
    final int tasks, rounds, potential, earned, completed;
    BonusTotals(Map<String,Integer> offers,Map<String,Integer> verified,boolean dailyClosed){
        Set<String> titles=new HashSet<>();
        int count=0,value=0,received=0;
        for(Integer coins:verified.values())received+=coins;
        for(Map.Entry<String,Integer> offer:offers.entrySet()){
            String key=offer.getKey();
            int at=key.lastIndexOf('@');
            if(at<1 || verified.containsKey(key) || (dailyClosed && key.equals("daily@0/1")))continue;
            titles.add(key.substring(0,at));
            count++;
            value+=offer.getValue();
        }
        tasks=titles.size();rounds=count;potential=value;earned=received;completed=verified.size();
    }
    String detectedLine(){
        int total=completed+rounds;
        return (total==1?"זוהה בונוס אחד":"זוהו "+total+" בונוסים")+" · עד "+coins(earned+potential);
    }
    String receivedLine(){
        if(completed==0)return "טרם מומשו בונוסים";
        return (completed==1?"מומש בונוס אחד":"מומשו "+completed+" בונוסים")+
            (earned==1?" · התקבל מטבע אחד":" · התקבלו "+coins(earned));
    }
    static String coins(int n){return n==1?"מטבע אחד":n+" מטבעות";}
    String available(){
        if(rounds==0)return "לא נמצאו בונוסים נוספים";
        return (tasks==1?"משימה אחת":tasks+" משימות")+" · "+
            (rounds==1?"סבב אחד":rounds+" סבבים")+" · עד "+potential+" מטבעות";
    }
    static String countdown(long minutes){
        long h=minutes/60,m=minutes%60;
        String hours=h==0?"":h==1?"שעה":h==2?"שעתיים":h+" שעות";
        String mins=m==0?"":m==1?"דקה":m==2?"שתי דקות":m+" דקות";
        return "בעוד "+hours+(h>0 && m>0?(m<=2?" ו":" ו־"):"")+mins;
    }
}
