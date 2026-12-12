package il.co.londkirs.coinpocket;
import android.content.SharedPreferences;
import org.json.*;

final class History {
    static void restoreConfirmation(SharedPreferences p){
        // Older builds sometimes saved the last glyph of a rolling counter.
        if(!p.getBoolean("rollingBalanceV1",false)){
            SharedPreferences.Editor migration=p.edit().putBoolean("rollingBalanceV1",true);
            if(p.getInt("balance",-1)==9 && p.getString("worth","").matches("₪\\s*[1-9][0-9]*([.,][0-9]+)?"))
                migration.remove("balance").remove("balanceAt").remove("walletGain").remove("worth");
            migration.apply();
        }
        if(p.getInt("balance",-1)==0 && p.getString("worth","").matches(".*[1-9].*")){
            p.edit().remove("balance").remove("balanceAt").remove("worth").apply();
        }
        if(p.getBoolean("rewardClockV2",false))return;
        long stamp=p.getLong("confirmedAt",0),latestClaim=0;
        JSONArray rows=read(p);
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.optJSONObject(i);
            if(row==null)continue;
            String status=row.optString("status");
            long at=row.optLong("at");
            if(status.startsWith("נאספו ") || status.equals("האיסוף היומי אושר"))latestClaim=Math.max(latestClaim,at);
            if(stamp==0 && row.optBoolean("verified"))stamp=at;
        }
        if(latestClaim>stamp || DailyTime.confirmedToday(stamp,latestClaim))stamp=latestClaim;
        SharedPreferences.Editor e=p.edit().putBoolean("rewardClockV2",true).remove("next");
        for(int i=0;i<3;i++)e.remove("forecastDate"+i).remove("forecastCoins"+i);
        e.remove("extraForecastDate").remove("extraForecastCoins");
        if(stamp>0)e.putLong("confirmedAt",stamp);
        e.apply();
    }
    static JSONArray read(SharedPreferences prefs){
        try{return new JSONArray(prefs.getString("history","[]"));}catch(JSONException ex){return new JSONArray();}
    }
    static void add(SharedPreferences prefs,SharedPreferences.Editor edit,long time,String source,String status,int reward,int balance){
        add(prefs,edit,time,source,status,reward,balance,-1,false,null,null);
    }
    static void add(SharedPreferences prefs,SharedPreferences.Editor edit,long time,String source,String status,int reward,int balance,int streak,boolean verified,String worth,String details){
        JSONArray rows=read(prefs);
        try{
            JSONObject row=new JSONObject().put("at",time).put("source",source).put("status",status);
            if(details!=null)row.put("details",details);
            if(reward>=0)row.put("reward",reward);
            if(balance>=0)row.put("balance",balance);
            if(worth!=null)row.put("worth",worth);
            row.put("verified",verified);
            if(streak>=0)row.put("streak",streak);
            rows.put(row);
            while(rows.length()>120)rows.remove(0);
            edit.putString("history",rows.toString());
        }catch(JSONException ex){throw new IllegalStateException(ex);}
    }
    static void enrich(SharedPreferences p,SharedPreferences.Editor edit,long now,int reward,int balance,int streak,String worth){
        JSONArray rows=read(p);
        try{
            for(int i=rows.length()-1;i>=0;i--){
                JSONObject row=rows.optJSONObject(i);
                if(row==null || !DailyTime.confirmedToday(row.optLong("at"),now))continue;
                String status=row.optString("status");
                if(!(row.optBoolean("verified") || status.equals("האיסוף היומי אושר") || status.equals("המטבעות כבר נאספו היום") || status.startsWith("נאספו ")))continue;
                if(reward>=0)row.put("reward",reward);
                if(worth!=null)row.put("worth",worth);
                else if(balance>=0 && balance!=row.optInt("balance",-1))row.remove("worth");
                if(balance>=0)row.put("balance",balance);
                if(streak>=0)row.put("streak",streak);
                edit.putString("history",rows.toString());return;
            }
            add(p,edit,now,"רענון מהאתר","המטבעות כבר נאספו היום",reward,balance,streak,true,worth,null);
        }catch(JSONException ex){throw new IllegalStateException(ex);}
    }
}
