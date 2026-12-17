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
    // Snapshot once per scan. Live progress writes must never become stop markers.
    final Map<String,JSONObject> baseline=new LinkedHashMap<>();
    boolean canStopAtMatch;
    static String rowKey(JSONObject row,Map<String,Integer> occurrences)throws JSONException{
        String key=new JSONArray().put(row.getString("date")).put(row.getString("title"))
            .put(row.getString("amount")).put(row.optString("order")).toString();
        int count=occurrences.containsKey(key)?occurrences.get(key)+1:1;
        occurrences.put(key,count);
        return key+count;
    }
    void snapshot(){
        SharedPreferences p=Collector.prefs(context);
        Map<String,Integer> occurrences=new HashMap<>();
        try{
            JSONArray old=new JSONArray(p.getString("ledgerRows"+section,"[]"));
            for(int i=0;i<old.length();i++){
                JSONObject row=old.getJSONObject(i);
                baseline.put(rowKey(row,occurrences),row);
            }
            canStopAtMatch=!baseline.isEmpty() && p.getLong("ledgerAt"+section,0)>0
                && !p.getBoolean("ledgerPartial"+section,
                    p.getLong("ledgerCheckAt"+section,0)>p.getLong("ledgerAt"+section,0));
        }catch(JSONException ignored){canStopAtMatch=false;}
    }
    WebView view;
    String select,read,status="בודק עדכונים מהאתר…";
    final long started=android.os.SystemClock.elapsedRealtime();
    final String cancelAction=CancelOperation.action("history");
    final long startedAt=System.currentTimeMillis();
    long finished;
    final StringBuilder log=new StringBuilder();
    final String[] names={"הכול","התקבלו","נוצלו","פגו תוקף"};
    boolean running=true;
    final int section;
    int stable,readGeneration,stalledReads;
    private static final long END_QUIET_MS=60000;
    private static final int END_SCROLL_RETRIES=6;
    long bottomSince;
    int bottomRetries;
    String lastTail="";
    void note(String message){
        if(message.equals(status) && log.length()>0)return;
        status=message;
        String time=elapsedSeconds()+" שנ׳";
        log.append(time).append(" · ").append(message).append('\n');
        if(log.length()>14000)log.delete(0,log.indexOf("\n",log.length()-12000)+1);
        if(running)changed.run();
    }
    interface SectionSaved {void update(int index);}
    SectionSaved saved;
    boolean reading, openedFrame;
    long loginSince;
    LedgerSync(Context context,int section,Runnable changed){this.context=context;this.section=section;this.changed=changed;}
    String script(String file)throws IOException{
        try(BufferedReader in=new BufferedReader(new InputStreamReader(context.getAssets().open(file),"UTF-8"))){
            StringBuilder js=new StringBuilder();String line;
            while((line=in.readLine())!=null)js.append(line).append('\n');
            return js.toString();
        }
    }
    static void forget(Context context){
        SharedPreferences.Editor e=Collector.prefs(context).edit().remove(BonusJournal.STORE).remove(BonusJournal.PRIOR).remove(BonusJournal.SCAN).remove("offersDay").remove("offersAt").remove("offersComplete").remove("checkInConfirmedDay");
        WalletDays.forget(e);
        for(int i=0;i<4;i++){e.remove("ledgerRows"+i).remove("ledgerPartial"+i);e.remove("ledgerAt"+i);}
        e.apply();
    }
    void start(){
        note("מתחיל בדיקת היסטוריה");
        String offline=OfflineRetry.reason(context);
        if(offline!=null){finish(offline);return;}
        try{select=script("history-section.js");read=script("history-rows.js");}
        catch(IOException e){finish("קריאת ההיסטוריה אינה זמינה");return;}
        snapshot();
        view=new WebView(context);Collector.configure(view);
        CookieManager.getInstance().setAcceptThirdPartyCookies(view,true);
        view.setWebViewClient(new Collector.Guard(){
            public void onPageStarted(WebView w,String url,android.graphics.Bitmap icon){
                if(view!=w)return;
                readGeneration++;
                handler.removeCallbacksAndMessages(null);
                note("טוען את עמוד ההיסטוריה");
                later();
            }
            public void onPageFinished(WebView w,String url){
                if(view!=w)return;
                readGeneration++;
                handler.removeCallbacksAndMessages(null);
                note("העמוד נטען · מתחיל לקרוא את רכיבי ההיסטוריה");
                later();
            }
            public void onReceivedError(WebView w,android.webkit.WebResourceRequest req,android.webkit.WebResourceError err){
                if(view==w && req.isForMainFrame())finish("טעינת העמוד נכשלה · קוד "+err.getErrorCode());
            }
        });
        view.getSettings().setJavaScriptCanOpenWindowsAutomatically(true);
        int width=context.getResources().getDisplayMetrics().widthPixels;
        int height=context.getResources().getDisplayMetrics().heightPixels;
        view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
        view.layout(0,0,width,height);
        view.loadUrl(Collector.PAGE);later();
    }
    void later(){handler.postDelayed(this::poll,900);}
    // Coordinates are relative to the current visible CSS viewport, never the phone screen.
    private void tapBalance(String value){
        try{
            String[] xy=((String)new JSONTokener(value).nextValue()).split(":");
            float x=Float.parseFloat(xy[1]),y=Float.parseFloat(xy[2]);
            if(!(x>0 && x<1 && y>0 && y<=.45f) || !Collector.coinPage(view.getUrl()))return;
            WebView page=view;
            long t=android.os.SystemClock.uptimeMillis();
            for(int action:new int[]{android.view.MotionEvent.ACTION_DOWN,android.view.MotionEvent.ACTION_UP}){
                android.view.MotionEvent event=android.view.MotionEvent.obtain(t,android.os.SystemClock.uptimeMillis(),
                    action,x*page.getWidth(),y*page.getHeight(),0);
                event.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
                try{page.dispatchTouchEvent(event);}finally{event.recycle();}
            }
            note("הלשוניות טרם הופיעו · נשלחה נגיעה במרכז מלבן היתרה");
        }catch(JSONException | RuntimeException e){note("לא ניתן היה לשלוח נגיעה במרכז היתרה");}
    }
    void poll(){
        if(view==null)return;
        if(!reading && elapsedSeconds()>=165){finish("לא ניתן לפתוח את היסטוריית המטבעות · הלשוניות לא זוהו");return;}
        if(!Collector.allowed(view.getUrl())){note("ממתין לעמוד AliExpress");later();return;}
        int generation=++readGeneration;
        Runnable stalled=()->{
            if(view==null || generation!=readGeneration)return;
            readGeneration++;
            if(++stalledReads>=3){finish("העמוד לא השיב לשלוש קריאות · "+names[section]);return;}
            note("קריאת העמוד טרם השיבה · מנסה שוב");
            later();
        };
        handler.postDelayed(stalled,22000);
        view.evaluateJavascript((reading?read:select)+"("+section+")",value->{
            handler.removeCallbacks(stalled);
            if(view==null || generation!=readGeneration)return;
            stalledReads=0;
            if(!reading){
                if("\"login\"".equals(value)){
                    long now=android.os.SystemClock.elapsedRealtime();
                    if(loginSince==0)loginSince=now;
                    if(now-loginSince<6500){note("ממתין לסיום ההתחברות");later();return;}
                    if(Collector.prefs(context).getLong("accountAt",0)<=startedAt){
                        Collector.prefs(context).edit().putString("account","out").putLong("accountAt",System.currentTimeMillis()).apply();
                        forget(context);Actions.refresh(context);
                    }
                    finish(Collector.AUTH);return;
                }
                loginSince=0;
                if(!openedFrame && value!=null && value.startsWith("\"history-frame:")){
                    try{
                        String route=((String)new JSONTokener(value).nextValue()).substring("history-frame:".length());
                        if(Collector.allowed(route)){
                            openedFrame=true;
                            note("זוהתה כתובת היסטוריה של AliExpress · פותח אותה ישירות");
                            view.loadUrl(route);
                            later();
                            return;
                        }
                    }catch(JSONException ignored){}
                }
                if(value!=null && value.startsWith("\"tap:")){
                    tapBalance(value);
                    if(view!=null && generation==readGeneration)later();
                    return;
                }
                switch(value==null?"null":value){
                case "\"selected\"":Collector.accountOnline(context);reading=true;note("נמצאו ארבע הלשוניות · נשלחה בחירה ב״"+names[section]+"״");break;
                case "\"pill\"":note("נשלחה לחיצה על מלבן היתרה המלא · מחפש לשוניות");break;
                case "\"pill-arrow\"":note("ניסיון נוסף · לחיצה בקצה הימני של מלבן היתרה");break;
                case "\"covered\"":note("מלבן היתרה מוסתר · ממתין לחשיפה");break;
                case "\"clicked\"":note("נשלחה לחיצה על החץ או על קישור היתרה");break;
                case "\"waiting_recap\"":note("ממתין לפתיחת סיכום המטבעות ולזיהוי הלשוניות");break;
                case "\"frame\"":note("אחרי הלחיצה זוהתה מסגרת שאינה נגישה לקריאה · מחפש לשוניות");break;
                case "\"recap\"":note("סיכום המטבעות נטען · מחפש את ארבע הלשוניות");break;
                case "\"missing_arrow\"":note("זוהתה שורת היתרה או השווי · החץ מימין למספר טרם זוהה");break;
                case "\"missing_balance\"":note("מחפש יתרה ושורת שווי בראש עמוד המטבעות");break;
                default:note("ממתין לתשובה מרכיבי העמוד");break;
                }
            }else{
                try{
                    JSONObject data=new JSONObject(value);
                    JSONArray page=data.getJSONArray("rows");
                    int previous=rows.size();
                    Map<String,Integer> occurrences=new HashMap<>();
                    boolean overlap=false;
                    // Consume the already loaded batch to retain equal rows within the same minute.
                    for(int i=0;i<page.length();i++){
                        JSONObject row=page.getJSONObject(i);
                        String key=rowKey(row,occurrences);
                        rows.put(key,row);
                        if(canStopAtMatch && baseline.containsKey(key))overlap=true;
                    }
                    if(overlap){
                        int added=publishRows(true,true);
                        note(names[section]+" · נמצאה תנועה שמורה · הסריקה הסתיימה");
                        finish(names[section]+" · "+(added==0?"אין תנועות חדשות":
                            added==1?"נוספה תנועה אחת":"נוספו "+added+" תנועות"));
                        return;
                    }
                    boolean unchanged=previous==rows.size();
                    if(!unchanged)publishRows(false,true);
                    stable=unchanged?stable+1:0;
                    long now=android.os.SystemClock.elapsedRealtime();
                    boolean bottom=data.optBoolean("bottom");
                    JSONObject last=page.optJSONObject(page.length()-1);
                    String tail=last==null?"":last.toString()+"@"+data.optInt("scrollHeight");
                    if(!bottom || !unchanged || !tail.equals(lastTail) || tail.isEmpty()){
                        bottomSince=0;
                        bottomRetries=0;
                        lastTail=tail;
                    }else{
                        if(bottomSince==0)bottomSince=now;
                        bottomRetries++;
                    }
                    note(names[section]+" · נקראו "+rows.size()+" תנועות · "
                        +(bottom?"מנסה לטעון תנועות ישנות יותר":"גולל להמשך הרשימה"));
                    if((!rows.isEmpty() && bottomSince>0 && now-bottomSince>=END_QUIET_MS
                            && bottomRetries>=END_SCROLL_RETRIES)
                        || (rows.isEmpty() && data.optBoolean("empty") && stable>=3)){
                        complete(true);return;
                    }
                }catch(JSONException | NullPointerException ignored){note(names[section]+" · ממתין לרשימה קריאה במסנן שנבחר");}
            }
            if(bottomSince>0)handler.postDelayed(this::poll,8000);
            else later();
        });
    }
    private int publishRows(boolean finishedReading,boolean preserveOlder){
        SharedPreferences prefs=Collector.prefs(context);
        if(finishedReading && preserveOlder && baseline.keySet().containsAll(rows.keySet())){
            prefs.edit().putLong("ledgerAt"+section,System.currentTimeMillis())
                .putBoolean("ledgerPartial"+section,false).apply();
            if(saved!=null)saved.update(section);
            return 0;
        }
        JSONArray result=new JSONArray();
        for(JSONObject row:rows.values())result.put(row);
        if(preserveOlder){
            for(Map.Entry<String,JSONObject> savedRow:baseline.entrySet()){
                if(!rows.containsKey(savedRow.getKey()))result.put(savedRow.getValue());
            }
        }
        int added=result.length()-baseline.size();
        SharedPreferences.Editor changes=prefs.edit().putBoolean("ledgerPartial"+section,!finishedReading);
        if(!preserveOlder || added>0)changes.putString("ledgerRows"+section,result.toString());
        if(finishedReading)changes.putLong("ledgerAt"+section,System.currentTimeMillis());
        changes.apply();
        if(saved!=null)saved.update(section);
        return added;
    }

    void complete(boolean success){
        if(success){
            publishRows(true,false);
            note(names[section]+" · נשמרו "+rows.size()+" תנועות");
            finish("עדכון הכרטיס הושלם · "+names[section]);
        }else finish("הזמן הסתיים לפני השלמת הקריאה · "+names[section]);
    }
    long elapsedSeconds(){
        return ((finished==0?android.os.SystemClock.elapsedRealtime():finished)-started)/1000;
    }
    static boolean hasCheckInCredit(Context context,long time){
        SharedPreferences prefs=Collector.prefs(context);
        for(int section=0;section<2;section++){
            JSONArray cached;
            try{cached=new JSONArray(prefs.getString("ledgerRows"+section,"[]"));}
            catch(JSONException ignored){continue;}
            for(int i=0;i<cached.length();i++){
                JSONObject row=cached.optJSONObject(i);
                if(row==null || !row.optString("amount").trim().matches("\\+\\s*[1-9]\\d*"))continue;
                String title=row.optString("title").trim();
                if(!title.matches("(?i)(?:Daily check[-‑– ]in|Daily check[-‑– ]in bonus|בונוס צ׳ק־אין יומי)"))continue;
                if(LocalDates.sameSiteDay(row.optString("date"),time))return true;
            }
        }
        return false;
    }
    void finish(String message){
        if(!running)return;
        running=false;
        finished=android.os.SystemClock.elapsedRealtime();
        dispose();
        note(message.isEmpty()?"עדכון ההיסטוריה הושלם":message);
        SharedPreferences prefs=Collector.prefs(context);
        SharedPreferences.Editor edit=prefs.edit();
        edit.putLong("ledgerCheckAt"+section,startedAt)
            .putLong("ledgerCheckSeconds"+section,elapsedSeconds())
            .putString("ledgerCheckStatus"+section,status)
            .putString("ledgerCheckLog"+section,log.toString());
        History.add(prefs,edit,startedAt,"בדיקת היסטוריית אתר · "+names[section],
            status+" · "+elapsedSeconds()+" שנ׳",-1,-1,-1,false,null,log.toString());
        edit.apply();
        changed.run();
    }
    void close(){
        if(running)finish("בדיקת ההיסטוריה הופסקה");
        else dispose();
    }
    private void dispose(){
        handler.removeCallbacksAndMessages(null);
        if(view!=null){view.stopLoading();view.destroy();view=null;}
    }
}
