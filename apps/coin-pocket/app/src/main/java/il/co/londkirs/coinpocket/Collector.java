package il.co.londkirs.coinpocket;

import android.content.*;
import android.net.Uri;
import android.os.*;
import android.webkit.*;
import android.view.View;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

public final class Collector {
    static final String PAGE = "https://m.aliexpress.com/p/coin-index/index.html";
    static Collector current;
    static final String AUTH = "נדרשת התחברות לחשבון";
    static final String VERIFY = "AliExpress מבקשת אימות";
    static String recovery;
    boolean probe;
    String source="כפתור האיסוף";
    long started;
    final int[] forecast={-1,-1,-1};
    int reward=-1,balance=-1,streak=-1;
    int loadRetries;
    boolean retryableConnectionFailure;
    boolean cleanRetry, claimSeen, readingWallet;
    String walletScript;
    String worth;
    long walletDeadline;
    long waitForWalletUntil;
    androidx.webkit.ScriptHandler observerHandle;
    boolean injectLate;
    boolean connected;
    static Collector inspect(Context c,Runnable done) {
        Collector run=new Collector(c,done); run.probe=true; return run;
    }
    final Handler handler = new Handler(Looper.getMainLooper());
    final Context app;
    final Runnable completion;
    WebView web;
    boolean pressed;
    long deadline;
    String script,readOnlyScript;
    boolean refreshedAfterClaim;
    long stableSince,forecastDeadline;
    int firstConfirmedBalance=-1;
    String refreshFailure;

    Collector(Context ctx, Runnable done) { app = ctx.getApplicationContext(); completion = done; }
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("coins", 0); }
    static String rewardDay(long timestamp) {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyyMMdd", Locale.US);
        fmt.setTimeZone(TimeZone.getTimeZone("America/Los_Angeles"));
        return fmt.format(new Date(timestamp));
    }
    static boolean allowed(String url) {
        if (url == null) return false;
        Uri u = Uri.parse(url);
        String host = u.getHost();
        return "https".equals(u.getScheme()) && host != null && (host.equals("aliexpress.com") || host.endsWith(".aliexpress.com"));
    }
    static void configure(WebView w) {
        w.getSettings().setJavaScriptEnabled(true);
        w.getSettings().setDomStorageEnabled(true);
        w.getSettings().setAllowFileAccess(false);
        w.getSettings().setAllowContentAccess(false);
        CookieManager.getInstance().setAcceptCookie(true);
    }
    static class Guard extends WebViewClient {
        public boolean shouldOverrideUrlLoading(WebView v, String url) { return !allowed(url); }
        public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) { return req.isForMainFrame() && !allowed(req.getUrl().toString()); }
    }
    void start() {
        if (current != null) { completion.run(); return; }
        if(!probe && !DailyTime.open(System.currentTimeMillis())){
            android.widget.Toast.makeText(app,"האיסוף נפתח ב־10:00. רענון ידני זמין.",android.widget.Toast.LENGTH_SHORT).show();
            completion.run();return;
        }
        current = this;
        started=System.currentTimeMillis();

        try (BufferedReader in = new BufferedReader(new InputStreamReader(app.getAssets().open("collect.js"), "UTF-8"))) {
            StringBuilder buf = new StringBuilder(); String line;
            while ((line = in.readLine()) != null) buf.append(line).append('\n');

            try(BufferedReader reader=new BufferedReader(new InputStreamReader(app.getAssets().open("wallet.js"),"UTF-8"))){
                StringBuilder wallet=new StringBuilder(); String part;
                while((part=reader.readLine())!=null)wallet.append(part).append('\n');
                walletScript=wallet.toString();
                String body="(function(accountOnly){const readWallet=()=>{return "+walletScript+"};return "+buf+"})";
                script=body+"("+probe+")";
                readOnlyScript=body+"(true)";
            }
            web = new WebView(app);
            configure(web);
            web.getSettings().setCacheMode(WebSettings.LOAD_NO_CACHE);
            String observer;
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(app.getAssets().open("metrics.js"),"UTF-8"))){
                StringBuilder js=new StringBuilder();String row;
                while((row=reader.readLine())!=null)js.append(row).append('\n');
                observer=js.toString();
            }
            boolean early=androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.DOCUMENT_START_SCRIPT);
            injectLate=!early;
            if(early){
                try{observerHandle=androidx.webkit.WebViewCompat.addDocumentStartJavaScript(web,observer,Collections.singleton("https://*.aliexpress.com"));}
                catch(RuntimeException ignored){injectLate=true;}
            }
            int width = app.getResources().getDisplayMetrics().widthPixels;
            int height = app.getResources().getDisplayMetrics().heightPixels;
            web.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
            web.layout(0, 0, width, height);
            web.setWebViewClient(new Guard() {
                public void onPageStarted(WebView v,String url,android.graphics.Bitmap icon){if(injectLate && allowed(url))v.evaluateJavascript(observer,null);}
                public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
                    if(req.isForMainFrame() && claimSeen)refreshFailure="טעינת עמוד הרענון נכשלה";
                    if(req.isForMainFrame() && readingWallet){handler.post(Collector.this::endWallet);return;}
                    boolean temporaryNetworkError = err.getErrorCode()==ERROR_HOST_LOOKUP || err.getErrorCode()==ERROR_CONNECT || err.getErrorCode()==ERROR_TIMEOUT || err.getErrorCode()==ERROR_IO;
                    if(req.isForMainFrame() && !pressed && !claimSeen && loadRetries<2 &&
                        SystemClock.elapsedRealtime()+5000<deadline &&
                        temporaryNetworkError){
                        loadRetries++;
                        handler.postDelayed(()->{if(web!=null && !pressed && !claimSeen && !readingWallet)web.loadUrl(PAGE);},1500L*loadRetries);
                        return;
                    }
                    if (req.isForMainFrame()) handler.post(() -> {
                        retryableConnectionFailure = temporaryNetworkError && !pressed && !claimSeen;
                        finish("טעינת העמוד נכשלה ("+err.getErrorCode()+")", false);
                    });
                }
            });
            deadline = SystemClock.elapsedRealtime() + 60000;
            web.loadUrl(PAGE);
            handler.postDelayed(this::check, 1200);
            handler.postDelayed(this::timedOut, 61000);
        } catch (Exception e) { finish("מנוע הדפדפן אינו זמין", false); }
    }
    void timedOut() {
        retryableConnectionFailure = !connected && !pressed && !claimSeen;
        finish(probe?"לא התקבל אישור חיבור מהאתר":"לא התקבל אישור איסוף מהאתר", false);
    }
    void check() {
        if (web == null) return;
        if(!DailyTime.confirmedToday(started,System.currentTimeMillis())){claimSeen=false;finish("יום האיסוף התחלף במהלך הבדיקה",false);return;}
        if(readingWallet){checkWallet();return;}
        String url = web.getUrl();

        if (SystemClock.elapsedRealtime() >= deadline) { timedOut(); return; }
        if (!allowed(url)) { handler.postDelayed(this::check, 1000); return; }
        web.evaluateJavascript(claimSeen?readOnlyScript:script, value -> {
            if (web == null) return;

            if ("\"verify\"".equals(value)) { recovery=url; finish(VERIFY,false); return; }
            if ("\"confirmed\"".equals(value)) {if(!claimSeen){confirmAndRefresh();}else if(SystemClock.elapsedRealtime()>=waitForWalletUntil)openWallet();else handler.postDelayed(this::check,500);return;}
            if ("\"connected\"".equals(value)) { connected=true; if(claimSeen){if(SystemClock.elapsedRealtime()>=waitForWalletUntil)openWallet();else handler.postDelayed(this::check,500);return;} finish("החשבון מחובר",false); return; }
            if(value!=null && value.startsWith("{")){
                try{
                    org.json.JSONObject result=new org.json.JSONObject(value);
                    boolean claimed="confirmed".equals(result.optString("state"));
                    if(claimed || "connected".equals(result.optString("state"))){
                        org.json.JSONArray upcoming=result.optJSONArray("forecast");
                        if(upcoming!=null)for(int i=0;i<forecast.length;i++){
                            int count=upcoming.optInt(i,-1);
                            if(count>=0)forecast[i]=count;
                        }
                        reward=result.optInt("reward",reward);streak=result.optInt("streak",streak);
                        int count=result.optInt("balance",-1);
                        String localWorth=result.isNull("worth")?null:result.optString("worth");
                        long now=SystemClock.elapsedRealtime();
                        if(count!=balance || !java.util.Objects.equals(worth,localWorth))stableSince=now;
                        balance=count;worth=localWorth;
                        connected=true;
                        if(forecastDeadline==0)forecastDeadline=now+12000;
                        boolean waitingForForecast=(forecast[1]<0 || forecast[2]<0) && now<forecastDeadline;
                        if(claimed || claimSeen){
                            if(!claimSeen && (!probe || !Actions.done(app))){
                                confirmAndRefresh();return;
                            }
                            if(!claimSeen){claimSeen=true;waitForWalletUntil=now+16000;}
                            if(now<waitForWalletUntil && (
                                    waitingForForecast || (pressed && refreshedAfterClaim && balance==firstConfirmedBalance) || balance<0 || reward<0 || worth==null || streak<0 || now-stableSince<2000)){
                                handler.postDelayed(this::check,500);return;
                            }
                            if(balance<0 || worth==null)openWallet();else finishConfirmed();
                        }
                        else if(waitingForForecast){handler.postDelayed(this::check,600);return;}
                        else if(balance<0 && probe)openWallet();else finish("החשבון מחובר",false);
                        return;
                    }
                }catch(org.json.JSONException ignored){}
            }
            if ("\"auth\"".equals(value)) { finish(AUTH, false); return; }
            if ("\"pressed\"".equals(value)) { pressed = true; connected=true; }
            if(claimSeen && SystemClock.elapsedRealtime()>=waitForWalletUntil){openWallet();return;}
            if(!claimSeen && !cleanRetry && !pressed && SystemClock.elapsedRealtime()>=deadline-40000){
                cleanRetry=true;

                Uri actual=Uri.parse(url);
                String host=actual.getHost();
                String region=host!=null?host.replaceFirst("^m\\.",""):"";
                String target=region.matches("[a-z]{2}\\.aliexpress\\.com")?"https://m."+region+Uri.parse(PAGE).getPath():PAGE;
                web.loadUrl(target);
            }
            handler.postDelayed(this::check, 1200);
        });
    }
    void confirmAndRefresh(){
        claimSeen=true;connected=true;
        SharedPreferences.Editor saved=prefs(app).edit();
        if(pressed || !Actions.done(app))saved.putLong("confirmedAt",System.currentTimeMillis()).putInt("reward",reward);
        else if(reward>=0)saved.putInt("reward",reward);
        saved.apply();
        // Let the current page update after collection, then sample it in read-only mode.
        handler.removeCallbacksAndMessages(null);
        firstConfirmedBalance=balance;balance=-1;worth=null;
        handler.postDelayed(()->{
            if(web==null)return;
            refreshedAfterClaim=true;
            long now=SystemClock.elapsedRealtime();
            deadline=now+25000;waitForWalletUntil=now+18000;forecastDeadline=waitForWalletUntil;

            handler.postDelayed(this::check,500);
            handler.postDelayed(()->{if(web!=null && !readingWallet)openWallet();},25000);
        },4000);
    }
    void openWallet(){
        if(claimSeen){finishConfirmed();return;}
        if(readingWallet || web==null)return;
        readingWallet=true;
        handler.removeCallbacksAndMessages(null);
        walletDeadline=SystemClock.elapsedRealtime()+18000;
        prefs(app).edit().putLong("walletAttempt",System.currentTimeMillis()).apply();
        web.getSettings().setUseWideViewPort(true);
        web.getSettings().setLoadWithOverviewMode(true);
        web.layout(0,0,1080,1200);
        web.loadUrl("https://www.aliexpress.com/p/coin-pc-index/index.html");
        handler.postDelayed(this::checkWallet,650);
        handler.postDelayed(this::endWallet,18000);
    }
    void checkWallet(){
        if(web==null || !readingWallet)return;
        if(SystemClock.elapsedRealtime()>=walletDeadline){endWallet();return;}
        web.evaluateJavascript(walletScript,value->{
            if(web==null || !readingWallet)return;
            if(value!=null && value.startsWith("{")){
                try{
                    org.json.JSONObject result=new org.json.JSONObject(value);
                    int count=result.optInt("balance",-1);
                    if(count>=0){
                        balance=count;
                        worth=result.isNull("worth")?null:result.optString("worth");
                        if(worth!=null){endWallet();return;}
                    }
                }catch(org.json.JSONException ignored){}
            }
            handler.postDelayed(this::checkWallet,600);
        });
    }
    void endWallet(){
        if(web==null || !readingWallet)return;
        if(claimSeen)finishConfirmed();else finish("החשבון מחובר",false);
    }
    void finishConfirmed(){
        finish(pressed?(reward>=0?"נאספו "+reward+" מטבעות":"האיסוף היומי אושר"):"המטבעות כבר נאספו היום",true);
    }
    void finish(String status, boolean verified) {
        if (current != this) return;
        if(!DailyTime.confirmedToday(started,System.currentTimeMillis())){claimSeen=false;verified=false;status="יום האיסוף התחלף במהלך הבדיקה";}
        if(claimSeen && !verified){refreshFailure=status;finishConfirmed();return;}
        long now=System.currentTimeMillis();
        SharedPreferences.Editor edit=prefs(app).edit();
        edit.putLong("checkedAt",now).putString("checkResult",status);
        if("תזמון ברקע".equals(source))edit.putLong("scheduledAt",now).putString("scheduledResult",status);
        String account=VERIFY.equals(status)||VERIFY.equals(refreshFailure)?"verify":AUTH.equals(status)||AUTH.equals(refreshFailure)?"out":verified||connected?"in":"unknown";
        String connection=account.equals("in")?"החיבור אומת":account.equals("out")?"נדרשת התחברות":account.equals("verify")?"נדרש אימות":"לא התקבל אישור חיבור";
        String collection=verified?status:probe?"רענון נתונים בלבד":pressed?"נשלחה בקשת איסוף, טרם התקבל אישור":"האיסוף לא אושר";
        String funds=balance>=0?balance+" מטבעות · "+String.format(java.util.Locale.US,"$%d.%02d",balance/100,balance%100)
            +(worth!=null?" · "+worth:" · השווי המקומי לא התקבל"):"טרם התקבלה יתרה עדכנית";
        edit.putString("checkDetails","חיבור: "+connection+"\nאיסוף: "+collection+"\nארנק: "+funds
            +(refreshFailure!=null?"\nרענון: "+refreshFailure:!verified && !status.equals("החשבון מחובר")?"\nתוצאה: "+status:""));
        boolean error=!verified && !status.equals("החשבון מחובר") && !VERIFY.equals(status) && !AUTH.equals(status);
        if(!account.equals("unknown"))edit.putString("account",account).putLong("accountAt",now);
        edit.putBoolean("probeError",probe && error).putString("error",error?status:"");
        if(!probe) edit.putString("status",status).putLong("last",now);
        if(!account.equals("verify")) recovery=null;
        if(balance>=0){
            if(worth!=null)edit.putString("worth",worth);
            else if(balance!=prefs(app).getInt("balance",-1))edit.remove("worth");
            edit.putInt("balance",balance).putLong("balanceAt",now);
        }
        if(streak>=0) edit.putInt("streak",streak).putLong("streakAt",now);
        if(verified){
            if(reward>=0 || !Actions.done(app))edit.putInt("reward",reward);
            if(pressed || !Actions.done(app))edit.putLong("confirmedAt",now);
        }
        int day=DailyTime.dayNumber(started);
        for(int i=0;i<forecast.length;i++)if(forecast[i]>=0){
            int date=day+i;
            edit.putInt("forecastDate"+(date%3),date).putInt("forecastCoins"+(date%3),forecast[i]);
        }
        if(!probe && (!verified || pressed)) History.add(prefs(app),edit,started,source,status,reward,balance,streak,verified,worth);
        else if(verified)History.enrich(prefs(app),edit,now,reward,balance,streak,worth);
        if(verified || connected)edit.putBoolean("walletMissing",balance<0);
        current=null;
        edit.apply();
        handler.removeCallbacksAndMessages(null);
        if (web != null) { web.stopLoading(); web.destroy(); web = null; }
        current = null;
        if(!probe && (pressed || !verified))Actions.notify(app,status,VERIFY.equals(status)||AUTH.equals(status));
        Actions.refresh(app);
        completion.run();
        if (verified) {
            app.getSystemService(android.app.job.JobScheduler.class).cancel(DailyJob.ID);
            Schedule.arm(app,true);
        }
    }
}
