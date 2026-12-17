package il.co.londkirs.coinpocket;

import java.util.*;

// A confirmed round, a cooling-down task and an exhausted task are distinct states.
final class BonusQueue {
    final Set<String> closed=new LinkedHashSet<>();
    final Map<String,Long> retry=new LinkedHashMap<>();
    final Map<String,Integer> failures=new HashMap<>();
    final Set<String> outstanding=new HashSet<>();
    static boolean sameRound(long at,long now){return DailyTime.confirmedToday(at,now);}
    // Reconcile prior runs only during the initial inventory, never during a live click.
    boolean reopenSurprise(String key){
        return key.startsWith("browse%20surprise%20items@") && closed.remove(key);
    }
    void defer(String key,long until){
        retry.put(key,until);
        outstanding.add(key);
    }
    void verified(String key){
        retry.remove(key);outstanding.remove(key);closed.add(key);
    }
    void failed(String key,long now){
        int n=failures.containsKey(key)?failures.get(key)+1:1;
        failures.put(key,n);outstanding.add(key);
        if(n>=3){retry.remove(key);closed.add(key);}
        else defer(key,now+(n==1?30000L:90000L));
    }
    boolean release(long now){
        boolean changed=false;
        Iterator<Long> it=retry.values().iterator();
        while(it.hasNext())if(it.next()<=now){it.remove();changed=true;}
        return changed;
    }
    long next(){
        long first=Long.MAX_VALUE;
        for(long at:retry.values())first=Math.min(first,at);
        return first;
    }
    Set<String> skipped(){
        Set<String> copy=new LinkedHashSet<>(closed);
        copy.addAll(retry.keySet());return copy;
    }
}
