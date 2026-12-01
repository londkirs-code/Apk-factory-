package il.co.londkirs.coinpocket;
import android.content.SharedPreferences;
import org.json.*;

final class History {
    static JSONArray read(SharedPreferences prefs){
        try{return new JSONArray(prefs.getString("history","[]"));}catch(JSONException ex){return new JSONArray();}
    }
    static void add(SharedPreferences prefs,SharedPreferences.Editor edit,long time,String source,String status,int reward,int balance){
        add(prefs,edit,time,source,status,reward,balance,-1,false);
    }
    static void add(SharedPreferences prefs,SharedPreferences.Editor edit,long time,String source,String status,int reward,int balance,int streak,boolean verified){
        JSONArray rows=read(prefs);
        try{
            JSONObject row=new JSONObject().put("at",time).put("source",source).put("status",status);
            if(reward>=0)row.put("reward",reward);
            if(balance>=0)row.put("balance",balance);
            row.put("verified",verified);
            if(streak>=0)row.put("streak",streak);
            rows.put(row);
            while(rows.length()>120)rows.remove(0);
            edit.putString("history",rows.toString());
        }catch(JSONException ex){throw new IllegalStateException(ex);}
    }
    static void enrich(SharedPreferences p,SharedPreferences.Editor edit,long now,int reward,int balance,int streak){
        JSONArray rows=read(p);
        try{
            for(int i=rows.length()-1;i>=0;i--){
                JSONObject row=rows.optJSONObject(i);
                if(row==null || !DailyTime.confirmedToday(row.optLong("at"),now))continue;
                String status=row.optString("status");
                if(!(row.optBoolean("verified") || status.equals("האיסוף היומי אושר") || status.equals("המטבעות כבר נאספו היום") || status.startsWith("נאספו ")))continue;
                if(reward>=0)row.put("reward",reward);
                if(balance>=0)row.put("balance",balance);
                if(streak>=0)row.put("streak",streak);
                edit.putString("history",rows.toString());return;
            }
            add(p,edit,now,"רענון מהאתר","המטבעות כבר נאספו היום",reward,balance,streak,true);
        }catch(JSONException ex){throw new IllegalStateException(ex);}
    }
}
