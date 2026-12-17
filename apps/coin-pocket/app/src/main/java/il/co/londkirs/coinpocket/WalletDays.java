package il.co.londkirs.coinpocket;

import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;

// Keep two dated slots. Dollar cents are always the coin count.
final class WalletDays {
    static final String READY="walletRoundsV2";
    static String key(int day){return "walletRound"+(day&1);}
    static void forget(SharedPreferences.Editor e){
        e.putBoolean(READY,true);
        for(int i=0;i<2;i++){
            String k=key(i);
            e.remove(k).remove(k+"coins").remove(k+"ils").remove(k+"streak").remove(k+"opening").remove(k+"spent");
        }
    }
    // Rebuild both rounds from timestamped readings on upgrade. Midnight slots have no timestamps.
    static void seed(SharedPreferences p){
        if(p.getBoolean(READY,false))return;
        int day=WalletChange.day(System.currentTimeMillis());
        long cutoff=0;
        JSONArray rows=History.read(p);
        for(int i=0;i<rows.length();i++){
            JSONObject r=rows.optJSONObject(i);
            if(r!=null && r.optString("status").contains(Collector.AUTH))cutoff=Math.max(cutoff,r.optLong("at"));
        }
        SharedPreferences.Editor edit=p.edit();
        for(int d=day-1;d<=day;d++){
            long coinsAt=cutoff,streakAt=cutoff,ils=-1;
            int coins=-1,streak=-1;
            for(int i=0;i<rows.length();i++){
                JSONObject r=rows.optJSONObject(i);
                if(r==null || WalletChange.day(r.optLong("at"))!=d)continue;
                long at=r.optLong("at");
                if(at>coinsAt && r.optInt("balance",-1)>=0){
                    coinsAt=at;coins=r.optInt("balance");ils=WalletChange.agorot(r.optString("worth"));
                }
                if(at>streakAt && r.optInt("streak",-1)>=0){streakAt=at;streak=r.optInt("streak");}
            }
            long b=p.getLong("balanceAt",0),s=p.getLong("streakAt",0);
            if(b>coinsAt && WalletChange.day(b)==d && p.getInt("balance",-1)>=0){
                coins=p.getInt("balance",-1);ils=WalletChange.agorot(p.getString("worth",""));
            }
            if(s>streakAt && WalletChange.day(s)==d)streak=p.getInt("streak",-1);
            String k=key(d);
            edit.putInt(k,d).putInt(k+"coins",coins).putLong(k+"ils",ils).putInt(k+"streak",streak);
        }
        edit.putBoolean(READY,true).apply();
    }
    static void record(SharedPreferences p,int coins,String worth,int streak){
        if(coins<0 && streak<0)return;
        seed(p);
        int d=WalletChange.day(System.currentTimeMillis());
        String k=key(d);
        boolean same=p.getInt(k,-1)==d;
        int last=same?p.getInt(k+"coins",-1):-1;
        int days=same?p.getInt(k+"streak",-1):-1;
        long prior=same?p.getLong(k+"ils",-1):-1;
        long ils=WalletChange.agorot(worth);
        if(coins<0)coins=last;
        if(ils<0 && coins==last)ils=prior;
        if(streak<0)streak=days;
        if(same && coins==last && streak==days && ils==prior)return;
        SharedPreferences.Editor e=p.edit();
        if(!same)e.remove(k+"opening").remove(k+"spent");
        if(coins>=0 && (!same || !p.contains(k+"opening"))){
            int priorDay=(int)read(p,d-1)[0];
            int opening=priorDay>=0?priorDay:last>=0?last:coins;
            if(priorDay<0 && last>=0 && !p.getBoolean("walletPending",false)){
                long at=p.getLong("balanceAt",0),confirmed=p.getLong("confirmedAt",0);
                if(confirmed>0 && at>=confirmed && WalletChange.day(confirmed)==d)
                    opening=Math.max(0,last-Math.max(0,p.getInt("reward",0))-BonusJournal.roundEarned(p,at));
            }
            e.putInt(k+"opening",opening);
        }
        e.putInt(k,d).putInt(k+"coins",coins).putLong(k+"ils",ils).putInt(k+"streak",streak).apply();
    }
    // Only committed balance readings establish a debit. Intermediate WebView samples can lag.
    static void settle(SharedPreferences p,SharedPreferences.Editor e,int coins,long now){
        int d=WalletChange.day(now);
        String k=key(d);
        if(coins<0 || p.getInt(k,-1)!=d)return;
        int previous=p.getInt("balance",-1);
        int opening=p.getInt(k+"opening",(int)read(p,d-1)[0]);
        if(WalletChange.day(p.getLong("balanceAt",0))!=d)previous=opening;
        if(previous>coins)e.putLong(k+"spent",p.getLong(k+"spent",0L)+previous-coins);
    }
    static long collected(SharedPreferences p,long now,int daily,int bonuses){
        int d=WalletChange.day(now);
        String k=key(d);
        long count=read(p,d)[0],opening=p.getInt(k+"opening",(int)read(p,d-1)[0]);
        long verified=Math.max(0,daily)+(long)Math.max(0,bonuses);
        if(count<0 || opening<0)return verified;
        // The balance already includes verified credits. Never add the two totals.
        return Math.max(verified,count-opening+p.getLong(k+"spent",0L));
    }
    static long[] read(SharedPreferences p,int d){
        String k=key(d);
        if(p.getInt(k,-1)!=d)return new long[]{-1,-1,-1,-1};
        int coins=p.getInt(k+"coins",-1);
        return new long[]{coins,p.getLong(k+"ils",-1),coins,p.getInt(k+"streak",-1)};
    }
}
