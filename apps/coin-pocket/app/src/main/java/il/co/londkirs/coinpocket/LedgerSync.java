package il.co.londkirs.coinpocket;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.WebView;
import org.json.*;
import java.io.*;
import java.util.*;

final class LedgerSync {
    final Context context;
    final Runnable changed;
    final Handler handler=new Handler(Looper.getMainLooper());
    final Map<String,JSONObject> rows=new LinkedHashMap<>();
    WebView view;
    String select,read,status="בודק עדכונים מהאתר…";
    int section,checks,stable,failed;
    boolean reading;
    LedgerSync(Context context,Runnable changed){this.context=context;this.changed=changed;}
    String script(String file)throws IOException{
        try(BufferedReader in=new BufferedReader(new InputStreamReader(context.getAssets().open(file),"UTF-8"))){
            StringBuilder js=new StringBuilder();String line;
            while((line=in.readLine())!=null)js.append(line).append('\n');
            return js.toString();
        }
    }
    static void forget(Context context){
        SharedPreferences.Editor e=Collector.prefs(context).edit();
        for(int i=0;i<4;i++){e.remove("ledgerRows"+i);e.remove("ledgerAt"+i);}
        e.apply();
    }
    void start(){
        String offline=OfflineRetry.reason(context);
        if(offline!=null){finish(offline);return;}
        try{select=script("history-section.js");read=script("history-rows.js");}
        catch(IOException e){finish("קריאת ההיסטוריה אינה זמינה");return;}
        view=new WebView(context);Collector.configure(view);
        CookieManager.getInstance().setAcceptThirdPartyCookies(view,true);
        view.setWebViewClient(new Collector.Guard());
        view.getSettings().setJavaScriptCanOpenWindowsAutomatically(true);
        int width=context.getResources().getDisplayMetrics().widthPixels;
        int height=context.getResources().getDisplayMetrics().heightPixels;
        view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
        view.layout(0,0,width,height);
        view.loadUrl(Collector.PAGE);later();
    }
    void later(){handler.postDelayed(this::poll,900);}
    void poll(){
        if(view==null)return;
        if(++checks>90){if(!reading && section==0){finish("לא ניתן לפתוח את היסטוריית המטבעות");return;}next(false);return;}
        if(!Collector.allowed(view.getUrl())){later();return;}
        view.evaluateJavascript((reading?read:select)+"("+section+")",value->{
            if(view==null)return;
            if(!reading){
                if("\"login\"".equals(value)){forget(context);finish(Collector.AUTH);return;}
                if("\"selected\"".equals(value)){reading=true;checks=0;}
            }else{
                try{
                    JSONObject data=new JSONObject(value);
                    JSONArray page=data.getJSONArray("rows");
                    int previous=rows.size();
                    Map<String,Integer> occurrences=new HashMap<>();
                    for(int i=0;i<page.length();i++){
                        JSONObject row=page.getJSONObject(i);
                        String key=new JSONArray().put(row.getString("date")).put(row.getString("title")).put(row.getString("amount")).put(row.optString("order")).toString();
                        int count=occurrences.containsKey(key)?occurrences.get(key)+1:1;
                        occurrences.put(key,count);rows.put(key+count,row);
                    }
                    stable=previous==rows.size()?stable+1:0;
                    if((!rows.isEmpty() && ((data.optBoolean("end") && stable>=2) || (data.optBoolean("bottom") && stable>=5))) ||
                        (rows.isEmpty() && data.optBoolean("empty") && stable>=3)){next(true);return;}
                }catch(JSONException | NullPointerException ignored){}
            }
            later();
        });
    }
    void next(boolean success){
        if(success){
            JSONArray result=new JSONArray();for(JSONObject row:rows.values())result.put(row);
            SharedPreferences.Editor edit=Collector.prefs(context).edit();
            edit.putString("ledgerRows"+section,result.toString()).putLong("ledgerAt"+section,System.currentTimeMillis()).apply();
        }else failed++;
        section++;rows.clear();reading=false;checks=0;stable=0;
        if(section==4){finish(failed==0?"":"חלק מהנתונים לא התקבלו מהאתר");return;}
        if(!success && section==1 && !Collector.allowed(view.getUrl())){finish("טעינת היסטוריית האתר נכשלה");return;}
        changed.run();later();
    }
    void finish(String message){status=message;close();changed.run();}
    void close(){handler.removeCallbacksAndMessages(null);if(view!=null){view.stopLoading();view.destroy();view=null;}}
}
