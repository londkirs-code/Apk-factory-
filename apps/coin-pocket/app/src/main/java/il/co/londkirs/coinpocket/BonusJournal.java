package il.co.londkirs.coinpocket;

import android.content.SharedPreferences;
import java.util.*;
import org.json.*;

// Keep the site's outer round (0/2, 1/2) independent of the inner item counter.
final class BonusJournal {
    static final String PRIOR="priorBonusJournal";
    // Website tasks reset at midnight. Keep the prior journal for display only.
    static int roundEarned(SharedPreferences prefs,long now){
        int cycle=DailyTime.dayNumber(now),sum=0;
        for(String store:new String[]{STORE,PRIOR}){
            try{
                JSONObject data=new JSONObject(prefs.getString(store,"{}")).optJSONObject("rows");
                if(data==null)continue;
                for(Iterator<String> it=data.keys();it.hasNext();){
                    JSONObject r=data.optJSONObject(it.next());
                    if(r!=null && r.optBoolean("done") && r.optLong("at")>0 && r.optLong("at")<=now
                        && DailyTime.dayNumber(r.optLong("at"))==cycle)
                        sum+=Math.max(0,r.optInt("coins"));
                }
            }catch(JSONException ignored){}
        }
        return sum;
    }
    static final String STORE="bonusJournalV1";
    final LinkedHashMap<String,String> results=new LinkedHashMap<>();
    final LinkedHashMap<String,Integer> errors=new LinkedHashMap<>();
    final StringBuilder events=new StringBuilder();
    int initial=-1,latest=-1,reloads,failed,credited,delayed;
    boolean daily,checked;
    String day="";
    JSONObject rows=new JSONObject();
    static String day(long when){
        return new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date(when));
    }
    static long nextBonus(long when){
        Calendar c=Calendar.getInstance();c.setTimeInMillis(when);
        c.add(Calendar.DATE,1);c.set(Calendar.HOUR_OF_DAY,0);c.set(Calendar.MINUTE,0);
        c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);return c.getTimeInMillis();
    }
    static String round(String key){
        if(key==null)return "";
        String[] fields=key.substring(key.lastIndexOf('@')+1).split("/");
        if(fields.length!=2 || !fields[0].matches("[0-9]{1,2}") || !fields[1].matches("[0-9]{1,2}"))return "";
        return " · סבב "+(Integer.parseInt(fields[0])+1)+"/"+fields[1];
    }
    void restore(SharedPreferences p,long now,BonusQueue queue){
        day=day(now);
        try{
            JSONObject data=new JSONObject(p.getString(STORE,"{}"));
            if(!day.equals(data.optString("day")))return;
            rows=data.getJSONObject("rows");
            Iterator<String> keys=rows.keys();
            while(keys.hasNext()){
                String key=keys.next();JSONObject r=rows.getJSONObject(key);
                if(!key.startsWith("daily@") && !BonusQueue.sameRound(r.optLong("at"),now))continue;
                String label=r.optString("title")+round(key);
                if(r.optBoolean("done")){
                    queue.verified(key);results.put(label,"אושר קודם · +"+r.optInt("coins"));
                }else if(r.optLong("retry")>now){
                    queue.defer(key,r.optLong("retry"));delayed++;
                    results.put(label,"ממתין לניסיון חוזר עד "+LocalDates.stamp(r.optLong("retry")));
                }
            }
        }catch(JSONException ignored){rows=new JSONObject();}
    }
    void record(SharedPreferences p,String key,String title,boolean done,int coins,String detail){
        if(key==null)return;
        long now=System.currentTimeMillis();
        results.put(title+round(key),detail);
        if(done)credited+=coins;else failed++;
        if(!day.equals(day(now)))return;
        try{
            JSONObject r=rows.optJSONObject(key);
            if(r==null)r=new JSONObject();
            int attempts=r.optInt("attempts")+1;
            r.put("title",title).put("attempts",attempts).put("at",now).put("done",done)
                .put("coins",done?coins:0).put("detail",detail)
                .put("retry",Math.min(nextBonus(now),now+(attempts==1?120000L:600000L)));
            rows.put(key,r);
            SharedPreferences.Editor edit=p.edit();
            String previous=p.getString(STORE,"{}");
            if(!day.equals(new JSONObject(previous).optString("day")))edit.putString(PRIOR,previous);
            edit.putString(STORE,new JSONObject().put("day",day).put("rows",rows).toString()).apply();
        }catch(JSONException ignored){}
    }
    static final String SCAN="dailyOffersV1";
    static BonusTotals totals(SharedPreferences prefs,long now){
        Map<String,Integer> offered=new LinkedHashMap<>(),earned=new LinkedHashMap<>();
        String today=day(now);
        try{
            JSONObject saved=new JSONObject(prefs.getString(STORE,"{}"));
            if(today.equals(saved.optString("day"))){
                JSONObject data=saved.getJSONObject("rows");
                for(Iterator<String> it=data.keys();it.hasNext();){
                    String key=it.next();JSONObject row=data.getJSONObject(key);
                    if((key.startsWith("daily@") || BonusQueue.sameRound(row.optLong("at"),now)) && row.optBoolean("done") && row.optInt("coins")>0)earned.put(key,row.optInt("coins"));
                }
            }
            if(today.equals(prefs.getString("offersDay",""))){
                JSONObject data=new JSONObject(prefs.getString(SCAN,"{}"));
                for(Iterator<String> it=data.keys();it.hasNext();){
                    String key=it.next();
                    if(data.optInt(key)>0)offered.put(key,data.optInt(key));
                }
            }
        }catch(JSONException ignored){}
        return new BonusTotals(offered,earned,today.equals(prefs.getString("checkInConfirmedDay","")));
    }
    void wallet(int count){if(initial<0)initial=count;latest=count;}
    String summary(){
        StringBuilder b=new StringBuilder();
        b.append("Daily check-in · ").append(daily?"אושר":checked?"לא אומת":"טרם נבדק");
        for(Map.Entry<String,String> row:results.entrySet())b.append("\n").append(row.getKey()).append(" · ").append(row.getValue());
        if(initial>=0)b.append("\nיתרה ראשונה ").append(initial).append(" · אחרונה ").append(latest)
            .append(" · שינוי ").append(String.format(Locale.US,"%+d",latest-initial));
        b.append("\nזיכויי משימות מאומתים בריצה · ").append(credited).append(" · ללא אישור ").append(failed);
        long now=System.currentTimeMillis();
        b.append("\nאיפוס מקומי משוער לבונוסים · ").append(LocalDates.stamp(nextBonus(now)))
            .append("\nיום האיסוף הבא · ").append(LocalDates.stamp(DailyTime.nextBoundary(now)));
        return b.toString();
    }
    String errors(){
        StringBuilder b=new StringBuilder();
        for(Map.Entry<String,Integer> e:errors.entrySet())b.append("\n").append(e.getKey()).append(" × ").append(e.getValue());
        return b.toString();
    }
}
