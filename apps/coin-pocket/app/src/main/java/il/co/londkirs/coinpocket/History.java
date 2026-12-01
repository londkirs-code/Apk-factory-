package il.co.londkirs.coinpocket;
import android.content.SharedPreferences;
import org.json.*;

final class History {
    static JSONArray read(SharedPreferences prefs){
        try{return new JSONArray(prefs.getString("history","[]"));}catch(JSONException ex){return new JSONArray();}
    }
    static void add(SharedPreferences prefs,SharedPreferences.Editor edit,long time,String source,String status,int reward,int balance){
        JSONArray rows=read(prefs);
        try{
            JSONObject row=new JSONObject().put("at",time).put("source",source).put("status",status);
            if(reward>=0)row.put("reward",reward);
            if(balance>=0)row.put("balance",balance);
            rows.put(row);
            while(rows.length()>120)rows.remove(0);
            edit.putString("history",rows.toString());
        }catch(JSONException ex){throw new IllegalStateException(ex);}
    }
}
