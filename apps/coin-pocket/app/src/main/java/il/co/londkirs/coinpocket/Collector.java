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
    int reward=-1,balance=-1;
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
    String script;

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
        current = this;
        started=System.currentTimeMillis();
        Actions.notify(app,probe?"בדיקת החיבור התחילה":"האיסוף התחיל",false);
        try (BufferedReader in = new BufferedReader(new InputStreamReader(app.getAssets().open("collect.js"), "UTF-8"))) {
            StringBuilder buf = new StringBuilder(); String line;
            while ((line = in.readLine()) != null) buf.append(line).append('\n');
            script = "(function(accountOnly){return " + buf.toString() + "})(" + probe + ")";
            web = new WebView(app);
            configure(web);
            int width = app.getResources().getDisplayMetrics().widthPixels;
            int height = app.getResources().getDisplayMetrics().heightPixels;
            web.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
            web.layout(0, 0, width, height);
            web.setWebViewClient(new Guard() {
                public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
                    if (req.isForMainFrame()) handler.post(() -> finish("טעינת העמוד נכשלה", false));
                }
            });
            deadline = SystemClock.elapsedRealtime() + 60000;
            web.loadUrl(PAGE);
            handler.postDelayed(this::check, 1200);
            handler.postDelayed(() -> finish(probe?"לא התקבל אישור חיבור מהאתר":"לא התקבל אישור איסוף מהאתר", false), 61000);
        } catch (Exception e) { finish("מנוע הדפדפן אינו זמין", false); }
    }
    void check() {
        if (web == null) return;
        String url = web.getUrl();

        if (SystemClock.elapsedRealtime() >= deadline) { finish(probe?"לא התקבל אישור חיבור מהאתר":"לא התקבל אישור איסוף מהאתר", false); return; }
        if (!allowed(url)) { handler.postDelayed(this::check, 1000); return; }
        web.evaluateJavascript(script, value -> {
            if (web == null) return;
            if ("\"verify\"".equals(value)) { recovery=url; finish(VERIFY,false); return; }
            if ("\"connected\"".equals(value)) { connected=true; finish("החשבון מחובר",false); return; }
            if(value!=null && value.startsWith("{")){
                try{
                    org.json.JSONObject result=new org.json.JSONObject(value);
                    if("confirmed".equals(result.optString("state"))){
                        reward=result.optInt("reward",-1);balance=result.optInt("balance",-1);
                        finish(pressed?(reward>=0?"נאספו "+reward+" מטבעות":"האיסוף היומי אושר"):"המטבעות כבר נאספו היום",true);return;
                    }
                }catch(org.json.JSONException ignored){}
            }
            if ("\"auth\"".equals(value)) { finish(AUTH, false); return; }
            if ("\"pressed\"".equals(value)) { pressed = true; connected=true; }
            handler.postDelayed(this::check, 1200);
        });
    }
    void finish(String status, boolean verified) {
        if (current != this) return;
        long now=System.currentTimeMillis();
        SharedPreferences.Editor edit=prefs(app).edit();
        String account=verified || connected ? "in" : VERIFY.equals(status) ? "verify" : AUTH.equals(status) ? "out" : "unknown";
        boolean error=!verified && !status.equals("החשבון מחובר") && !VERIFY.equals(status) && !AUTH.equals(status);
        edit.putBoolean("probeError",probe && error).putString("account",account).putLong("accountAt",now).putString("error",error?status:"");
        if(!probe) edit.putString("status",status).putLong("last",now);
        if(!account.equals("verify")) recovery=null;
        if(verified) edit.putLong("confirmedAt",now).putInt("reward",reward).putInt("balance",balance);
        if(!probe) History.add(prefs(app),edit,started,source,status,reward,balance);
        edit.apply();
        handler.removeCallbacksAndMessages(null);
        if (web != null) { web.stopLoading(); web.destroy(); web = null; }
        current = null;
        Actions.notify(app,status,VERIFY.equals(status)||AUTH.equals(status));
        Actions.refresh(app);
        completion.run();
        if (verified) {
            app.getSystemService(android.app.job.JobScheduler.class).cancel(DailyJob.ID);
            Schedule.arm(app,true);
        }
    }
}
