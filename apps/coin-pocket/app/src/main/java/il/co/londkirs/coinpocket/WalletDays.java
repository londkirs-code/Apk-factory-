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
            e.remove(k).remove(k+"coins").remove(k+"ils").remove(k+"streak");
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
        p.edit().putInt(k,d).putInt(k+"coins",coins).putLong(k+"ils",ils).putInt(k+"streak",streak).apply();
    }
    static long[] read(SharedPreferences p,int d){
        String k=key(d);
        if(p.getInt(k,-1)!=d)return new long[]{-1,-1,-1,-1};
        int coins=p.getInt(k+"coins",-1);
        return new long[]{coins,p.getLong(k+"ils",-1),coins,p.getInt(k+"streak",-1)};
    }
}
