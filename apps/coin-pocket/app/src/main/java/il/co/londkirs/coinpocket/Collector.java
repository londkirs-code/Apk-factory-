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
    final String cancelAction=CancelOperation.action("check");
    static final String AUTH = "חשבון AliExpress מנותק · נדרשת התחברות";
    static final String VERIFY = "AliExpress מבקשת אימות";
    static String recovery;
    boolean dailyOnly;
    boolean probe,diagnostic,resumeAfterLogin,accountCheck;
    long testDue;

    String source="כפתור האיסוף";
    long started,startedElapsed;
    final int[] forecast={-1,-1,-1,-1};
    int reward=-1,balance=-1,streak=-1;
    int loadRetries, dailyClicks, stalledReloads, recoveries;
    final PageRecovery recoverySteps=new PageRecovery();
    String observerScript;
    boolean walletFallback;
    long retryAt, stalledSince, blockedSince, waitForCredit;
    boolean retryableConnectionFailure;
    boolean areaSeen, pageSeen, claimSeen, readingWallet;
    String walletScript, inspectScript;
    int scans, liveCount=-1;
    String lastScan="", pageLines="", scanInfo="";
    boolean previewAllowed;
    String elapsedText(){
        long sec=Math.max(0,SystemClock.elapsedRealtime()-startedElapsed)/1000;
        return String.format(Locale.US,"%02d:%02d",sec/60,sec%60);
    }
    final BonusJournal journal=new BonusJournal();
    String taskInfo="",safeUrl="",lastEvent="";
    boolean refreshed,taskSafe;
    long taskStarted;
    int taskProgress;
    String planned="",lastProductState="";
    String windows(){
        return "ראשי · "+scanInfo+(sponsoredWindow==null?"":"\nחלון משימה · "+sponsoredWindow.getProgress()+"% · "+taskInfo);
    }
    String technical(){return diagnosis()+"\n"+journal.summary()+checkInLog+journal.errors();}
    String brief(){return diagnosis()+"\n"+journal.summary()+"\nאירועים"+journal.events;}
    void trace(String message){
        if(!message.startsWith("ניסיון ") && !message.startsWith("נקרא מהאתר") && !message.startsWith("סריק") &&
            !message.equals(lastEvent)){
            journal.events.append("\n").append(elapsedText()).append(" · ").append(message);
            lastEvent=message;
        }
        checkInLog.append("\n").append(elapsedText()).append(" · ").append(message);
    }
    void scanResult(String message){
        lastScan=message;
        trace("ניסיון "+scans+" · "+message+" · "+windows()+
            (liveCount>=0?" · יתרה "+liveCount:" · אין קריאת יתרה"));
    }
    boolean safeTask(){
        return sponsoredWindow!=null && taskSafe && allowed(sponsoredWindow.getUrl()) && safeUrl.equals(sponsoredWindow.getUrl());
    }
    android.graphics.Bitmap preview(boolean main){
        if(!main && sponsoredWindow!=null)return safeTask()?render(sponsoredWindow):null;
        if(!previewAllowed || web==null || !allowed(web.getUrl()) ||
            !String.valueOf(Uri.parse(web.getUrl()).getPath()).startsWith("/p/coin-index/") || web.getWidth()<1 || web.getHeight()<1)return null;
        return render(web);
    }
    void shot(String label){
        try{
            android.graphics.Bitmap b=preview(false);
            if(b==null)return;
            if(shots.size()>=12)shots.remove(shots.keySet().iterator().next());
            shots.put(elapsedText()+" · "+bonusTitle+" · "+label,b);
        }catch(RuntimeException ignored){}
    }
    static android.graphics.Bitmap render(WebView web){
        float scale=Math.min(1f,640f/Math.max(web.getWidth(),web.getHeight()));
        android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(Math.max(1,(int)(web.getWidth()*scale)),
            Math.max(1,(int)(web.getHeight()*scale)),android.graphics.Bitmap.Config.RGB_565);
        android.graphics.Canvas c=new android.graphics.Canvas(b);
        c.drawColor(android.graphics.Color.WHITE);c.scale(scale,scale);web.draw(c);
        return b;
    }
    String worth;
    static final Map<String,android.graphics.Bitmap> shots=new LinkedHashMap<>();
    static boolean coinPage(String url){
        return allowed(url) && String.valueOf(Uri.parse(url).getPath()).matches("/p/coin-(pc-)?index/.*");
    }
    static void capture(WebView page,String caption){
        if(page==null || !coinPage(page.getUrl()) || page.getWidth()<1 || page.getHeight()<1)return;
        try{
            android.graphics.Bitmap image=render(page);
            if(shots.size()>=12)shots.remove(shots.keySet().iterator().next());
            shots.put(caption,image);
        }catch(RuntimeException ignored){}
    }
    void beforeReload(){
        if(previewAllowed)capture(web,elapsedText()+" · לפני טעינה חוזרת "+(shots.size()+1));
    }
    void report(String error){
        Integer count=journal.errors.get(error);
        if(count==null && journal.errors.size()>=32)error="שגיאות נוספות";
        count=journal.errors.get(error);
        journal.errors.put(error,count==null?1:count+1);
        if(count==null)trace(error);
    }
    class Diagnostics extends WebChromeClient{
        final boolean child;
        Diagnostics(){this(false);}
        Diagnostics(boolean popup){child=popup;}
        @Override public void onProgressChanged(WebView v,int percent){
            if(v==web && current==Collector.this)recoverySteps.observe(SystemClock.elapsedRealtime(),percent,-1);
        }
        @Override public boolean onConsoleMessage(ConsoleMessage m){
            if(current==Collector.this && m.messageLevel()==ConsoleMessage.MessageLevel.ERROR){
                String type="שגיאת סקריפט";
                for(String name:new String[]{"TypeError","SyntaxError","ReferenceError","RangeError","NetworkError","SecurityError"})
                    if(m.message().contains(name)){type=name;break;}
                report((child?"חלון משימה":"עמוד ראשי")+" · JavaScript · "+
                    (m.sourceId()!=null && m.sourceId().startsWith("https:")?"אתר":"מקור לא ידוע")+" · "+type+" · שורה "+m.lineNumber());
            }
            return true;
        }
    }
    androidx.webkit.ScriptHandler observerHandle;
    boolean injectLate;
    boolean connected;
    static Collector inspect(Context c,Runnable done) {
        Collector run=new Collector(c,done); run.probe=true; return run;
    }
    final Handler handler = new Handler(Looper.getMainLooper());
    final Context app;
    final Runnable completion;
    WebView web, sponsoredWindow;
    String surpriseScript, actionScript;
    String bonusKind="", bonusTitle="";
    boolean destinationReady;
    final org.json.JSONArray surpriseItems=new org.json.JSONArray();
    final SurpriseReturn productReturn=new SurpriseReturn();
    final Set<String> visitedProducts=new LinkedHashSet<>();
    int surpriseProgress=-1;
    long nextSurpriseTap, surpriseChangedAt, surpriseLogAt;
    boolean surpriseRoundComplete;
    boolean openingSponsored, sponsoredNavigationConfigured;
    boolean pressed, checkInPressed, checkInFinished;
    static final long CHECK_IN_SEARCH_MS=60000;
    static final long CHECK_IN_CONFIRMATION_MS=45000;
    private static final long SPONSORED_WAIT_MS=60000;
    private static final long REWARD_VISIT_MS=3000;
    private static final long SPONSORED_SETTLE_MS=25000;
    int checkInExpected=-1, checkInBaseline=-1, sponsoredRound, sponsoredBaseline=-1, sponsoredExpected;
    boolean sponsoredFinished, sponsoredReturning;
    long sponsoredDeadline, unavailableSince;
    String sponsoredKey;
    boolean bonusAttempted, checkInCredited;
    final BonusQueue bonusQueue=new BonusQueue();
    boolean finalPass;
    long waitingBonusUntil;
    private void syncBonusCounts(){
        journal.delayed=bonusQueue.retry.size();
        journal.failed=bonusQueue.outstanding.size()-journal.delayed;
    }
    private void resumeBonusScan(){
        if(current!=this || web==null)return;
        waitingBonusUntil=0;
        sponsoredDeadline=0;unavailableSince=0;
        if(!DailyTime.confirmedToday(started,System.currentTimeMillis()) ||
                !journal.day.equals(BonusJournal.day(System.currentTimeMillis()))){
            handler.post(this::check);return;
        }
        bonusQueue.release(System.currentTimeMillis());
        syncBonusCounts();
        journal.reloads++;
        beforeReload();recoverySteps.loading(SystemClock.elapsedRealtime());
        web.loadUrl(PAGE);
        handler.postDelayed(this::check,1500);
    }
    private void finishBonusPass(){
        long now=System.currentTimeMillis(),next=bonusQueue.next();
        if(next!=Long.MAX_VALUE && next<BonusJournal.nextBonus(now) && next<DailyTime.nextBoundary(now)){
            long wait=Math.max(0,next-now);
            waitingBonusUntil=next;
            logCheckIn("נותרו משימות לניסיון חוזר · סריקה נוספת בעוד "+((wait+999)/1000)+" שניות");
            handler.postDelayed(this::resumeBonusScan,wait+100);return;
        }
        if(!finalPass){
            finalPass=true;
            logCheckIn("בודק שוב את רשימת המשימות מההתחלה");
            handler.postDelayed(this::resumeBonusScan,2000);return;
        }
        sponsoredFinished=true;
        syncBonusCounts();
        logCheckIn(bonusQueue.outstanding.isEmpty()?"לא נשארו משימות זמינות בסבב הזה":"הסריקה הסתיימה · נותרו משימות ללא זיכוי מאומת");
        allowTime(60000);handler.post(this::check);
    }
    long checkInDeadline, unresolvedSince;
    private static String bonusDay(long time){
        return BonusJournal.day(time);
    }
    private void confirmCheckIn(String reason){
        checkInFinished=true;
        journal.daily=true;
        if(!checkInCredited && checkInPressed && checkInExpected>0){
            journal.record(prefs(app),"daily@0/1","Daily check-in",true,checkInExpected,"אושר · +"+checkInExpected);
            int observed=checkInBaseline>=0 && liveCount>=checkInBaseline+checkInExpected?liveCount:-1;
            if(observed<0)prefs(app).edit().putLong("collectionNoticeAt",prefs(app).getLong("confirmedAt",0)).apply();
            Actions.walletNotice(app,observed,observed>=0 && observed==prefs(app).getInt("balance",-1)?prefs(app).getString("worth",null):null);
        }
        checkInCredited=checkInPressed;
        prefs(app).edit().putString("checkInConfirmedDay",bonusDay(started)).apply();
        logCheckIn(reason);
    }
    void stop(){
        if(current!=this)return;
        retryableConnectionFailure=false;
        endProgress();
        current=null;
        handler.removeCallbacksAndMessages(null);
        closeSponsoredWindow();
        if(web!=null){web.stopLoading();web.destroy();web=null;}
        SharedPreferences preferences=prefs(app);
        SharedPreferences.Editor edit=preferences.edit().putLong("checkedAt",System.currentTimeMillis())
            .putString("briefDetails",brief()).putString("checkResult","הבדיקה הופסקה").putString("checkDetails","הבדיקה הופסקה\n"+diagnosis()+checkInLog);
        History.add(preferences,edit,started,source,"הבדיקה הופסקה",-1,-1,-1,false,null,diagnosis());
        edit.apply();
        Actions.refresh(app);
        completion.run();
    }
    String checkInLast="";
    final StringBuilder checkInLog=new StringBuilder();
    void logCheckIn(String status){
        if(status.equals(checkInLast))return;
        checkInLast=status;
        trace(status);
    }
    long deadline;
    String script,readOnlyScript,claimScript;
    boolean checkedDailyPage;
    long dailyPageSince;
    String buttonLabel="", baselineWorth;
    int expected=-1;
    boolean pendingWallet;
    final Runnable watchdog=this::timedOut;
    void allowTime(long millis){
        handler.removeCallbacks(watchdog);
        deadline=SystemClock.elapsedRealtime()+millis;
        handler.postDelayed(watchdog,millis);
    }
    String phase(){
        return (scans>0?"#"+scans+" · ":"")+stage();
    }
    boolean countingOffers,offersFinished,rewindOffers;
    long offersStarted,stableOffers;
    int panelHeight=-1;
    final org.json.JSONObject offers=new org.json.JSONObject();
    String stage(){
        if(waitingBonusUntil>0)return "ניסיון חוזר בעוד "+Math.max(0,(waitingBonusUntil-System.currentTimeMillis()+999)/1000)+" שניות";
        if(countingOffers)return "סופר בונוסים זמינים";
        if(lastScan.startsWith("אין טקסט") || lastScan.startsWith("אין תגובה"))return lastScan;
        if(!lastScan.isEmpty() && !claimSeen && !probe)return lastScan;
        if(readingWallet)return "קורא את הארנק בעמוד החלופי";
        if(sponsoredBaseline>=0 && !sponsoredReturning && bonusKind.equals("surprise") && surpriseProgress>=0)
            return bonusTitle+BonusJournal.round(sponsoredKey)+" · "+surpriseProgress+"/3";
        if(sponsoredBaseline>=0)return bonusTitle+BonusJournal.round(sponsoredKey)+(sponsoredReturning?" · בודק יתרה":" · משימה בתהליך");
        if(claimSeen && pendingWallet && SystemClock.elapsedRealtime()<waitForCredit)return "האיסוף אושר · ממתין לעדכון הארנק";
        if(checkInFinished && !sponsoredFinished && sponsoredDeadline>0)return "מחפש משימת בונוס";
        if(!checkInFinished && checkInDeadline>0)return checkInPressed?"ממתין לאישור הצ׳ק־אין היומי":"מחפש את הצ׳ק־אין היומי";
        if(claimSeen)return "האיסוף אושר · ממתין לעדכון הארנק";
        if(pressed)return "הכפתור נלחץ · ממתין לאישור מהאתר";
        if(probe && dailyPageSince!=0 && !checkedDailyPage)return "מוודא שהאיסוף היומי הושלם";
        if(probe)return "מרענן את נתוני המטבעות";
        return areaSeen?"אזור האיסוף נטען · מחפש כפתור":pageSeen?"העמוד נטען · מחפש אזור איסוף":"פותח את עמוד המטבעות";
    }
    String diagnosis(){
        return "זמן בדיקה "+elapsedText()+" · "+scans+" ניסיונות · "+stalledReloads+" רענוני התאוששות · "+journal.reloads+" טעינות חוזרות למשימות\nעמוד המטבעות: "+(pageSeen?"נטען":"טרם זוהה")+" · אזור האיסוף: "+(areaSeen?"זוהה":"טרם זוהה")
            +"\nכפתור: "+(buttonLabel.isEmpty()?"לא זוהה":buttonLabel)+" · לחיצה: "+(pressed?"בוצעה":"לא בוצעה")
            +" · אישור: "+(claimSeen?"התקבל":probe?"לא נדרש ברענון":"לא התקבל")+"\n"+scanInfo+(liveCount>=0?" · יתרה "+liveCount:"");
    }
    long stableSince,forecastDeadline;
    int firstConfirmedBalance=-1;
    String refreshFailure;

    Collector(Context ctx, Runnable done) { app = ctx.getApplicationContext(); completion = done; }
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("coins", 0); }
    // Legacy timestamp migration only. Active day boundaries live in DailyTime and BonusJournal.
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
    static String inspection(Context context,String wallet) throws IOException{
        try(BufferedReader in=new BufferedReader(new InputStreamReader(context.getAssets().open("inspect-page.js"),"UTF-8"))){
            StringBuilder source=new StringBuilder();String line;
            while((line=in.readLine())!=null)source.append(line).append('\n');
            return "(function(){const read="+source+
                "if(!read.privatePage){try{read.wallet="+wallet+"}catch(e){read.walletError=true;}}return read;})()";
        }
    }
    static void configure(WebView w) {
        w.getSettings().setJavaScriptEnabled(true);
        w.getSettings().setDomStorageEnabled(true);
        w.getSettings().setAllowFileAccess(false);
        w.getSettings().setAllowContentAccess(false);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(w,true);
    }
    static class Guard extends WebViewClient {
        public boolean shouldOverrideUrlLoading(WebView v, String url) { return !allowed(url); }
        public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) { return req.isForMainFrame() && !allowed(req.getUrl().toString()); }
    }
    // Page transitions clear the WebView handler. Keep the notification lease independent.
    final Handler noticeTimer=new Handler(Looper.getMainLooper());
    final Runnable renewNotice=this::showProgress;
    String lastNotice="";
    long lastPublished;
    void showProgress(){
        noticeTimer.removeCallbacks(renewNotice);
        if(current!=this)return;
        String title=diagnostic?"בדיקת רקע מתבצעת":accountCheck?"בודק את החיבור לחשבון":
            !probe && !claimSeen?"בודק את האיסוף היומי":"בודק יתרה ובונוסים";
        if(!Actions.allowed(app)){lastNotice="";Actions.clearProgress(app);return;}
        int coins=liveCount>=0?liveCount:balance;
        String detail=diagnostic || accountCheck?"בודק את החיבור לאתר":stage();
        String expanded=detail+"\n"+source+(coins>=0?" · יתרה "+coins+" מטבעות":"");
        String signature=title+"\n"+expanded;
        long now=SystemClock.elapsedRealtime();
        if(!signature.equals(lastNotice) || now-lastPublished>=60000L){
            Actions.progress(app,title,detail,started,this,expanded);
            lastNotice=signature;lastPublished=now;
        }
        if(current==this)noticeTimer.postDelayed(renewNotice,1000L);
    }
    void endProgress(){
        noticeTimer.removeCallbacks(renewNotice);
        Actions.clearProgress(app);
    }
    void start() {
        if (current != null) { completion.run(); return; }
        started=System.currentTimeMillis();
        long confirmed=prefs(app).getLong("confirmedAt",0);
        // A wallet refresh, widget retry or offline job must not bypass an open daily claim.
        if(DailyTime.open(started))probe=diagnostic || accountCheck || !DailyTime.collectionDue(started,confirmed);
        if(!probe && !DailyTime.open(started)){
            android.widget.Toast.makeText(app,"האיסוף נפתח ב־10:00. רענון ידני זמין.",android.widget.Toast.LENGTH_SHORT).show();
            completion.run();return;
        }
        current = this;
        showProgress();
        shots.clear();
        journal.restore(prefs(app),System.currentTimeMillis(),bonusQueue);
        startedElapsed=SystemClock.elapsedRealtime();
        trace(source+" · "+(diagnostic || accountCheck?"בדיקת חיבור בלבד":dailyOnly?"איסוף יומי בלבד":!probe?"איסוף יומי לפני בונוסים":
            DailyTime.confirmedToday(confirmed,started)?"האיסוף בסבב כבר אושר":"ממתין לפתיחת האיסוף ב־10:00"));
        if(!probe)prefs(app).edit().putLong("dailyAttempt",started).apply();
        Actions.refresh(app);
        String offline=OfflineRetry.reason(app);
        if(offline!=null){finish(offline,false);return;}

        try (BufferedReader in = new BufferedReader(new InputStreamReader(app.getAssets().open("collect.js"), "UTF-8"))) {
            StringBuilder buf = new StringBuilder(); String line;
            while ((line = in.readLine()) != null) buf.append(line).append('\n');

            try(BufferedReader reader=new BufferedReader(new InputStreamReader(app.getAssets().open("wallet.js"),"UTF-8"))){
                StringBuilder wallet=new StringBuilder(); String part;
                while((part=reader.readLine())!=null)wallet.append(part).append('\n');
                walletScript=wallet.toString();
                String body="(function(accountOnly,checkInMode,skippedRewards){const readWallet=()=>{return "+walletScript+"};return "+buf+"})";
                claimScript=body+"(false,";
                script=probe?body+"(true,":claimScript;
                readOnlyScript=body+"(true,";
                try(java.io.BufferedReader reader2=new java.io.BufferedReader(new java.io.InputStreamReader(app.getAssets().open("surprise-items.js"),"UTF-8"))){
                    StringBuilder source=new StringBuilder();String line2;
                    while((line2=reader2.readLine())!=null)source.append(line2).append('\n');
                    surpriseScript=source.toString();
                }
            }
            try(BufferedReader input=new BufferedReader(new InputStreamReader(app.getAssets().open("bonus-action.js"),"UTF-8"))){
                StringBuilder code=new StringBuilder();String part;
                while((part=input.readLine())!=null)code.append(part).append('\n');
                actionScript=code.toString();
            }
            inspectScript=inspection(app,walletScript);
            String observer;
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(app.getAssets().open("metrics.js"),"UTF-8"))){
                StringBuilder js=new StringBuilder();String row;
                while((row=reader.readLine())!=null)js.append(row).append('\n');
                observer=js.toString();
            }
            observerScript=observer;
            createPage();
            allowTime(probe?330000:540000);
            recoverySteps.loading(SystemClock.elapsedRealtime());
            web.loadUrl(PAGE);
            handler.postDelayed(this::check, 1200);

        } catch (Exception e) { finish("מנוע הדפדפן אינו זמין", false); }
    }
    private void createPage(){
            web=new WebView(app);
            configure(web);
            web.getSettings().setCacheMode(recoveries==0?WebSettings.LOAD_NO_CACHE:WebSettings.LOAD_DEFAULT);
            boolean early=androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.DOCUMENT_START_SCRIPT);
            injectLate=!early;
            if(early){
                try{observerHandle=androidx.webkit.WebViewCompat.addDocumentStartJavaScript(web,observerScript,Collections.singleton("https://*.aliexpress.com"));}
                catch(RuntimeException ignored){injectLate=true;}
            }
            int width = app.getResources().getDisplayMetrics().widthPixels;
            int height = app.getResources().getDisplayMetrics().heightPixels;
            web.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
            web.layout(0, 0, width, height);
            web.setWebChromeClient(new Diagnostics());
            web.setWebViewClient(new Guard() {
                @Override public void onReceivedHttpError(WebView v,WebResourceRequest req,WebResourceResponse response){
                    if(v==web && current==Collector.this)report("ראשי · HTTP "+response.getStatusCode()+(req.isForMainFrame()?" · עמוד ראשי":" · משאב"));
                }
                public void onPageStarted(WebView v,String url,android.graphics.Bitmap icon){if(v!=web)return;previewAllowed=false;pageLines="";liveCount=-1;if(injectLate && allowed(url))v.evaluateJavascript(observerScript,null);}
                public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
                    if(v!=web || current!=Collector.this)return;
                    report("ראשי · שגיאת רשת "+err.getErrorCode()+(req.isForMainFrame()?" · עמוד ראשי":" · משאב"));
                    if(req.isForMainFrame() && claimSeen)refreshFailure="טעינת עמוד הרענון נכשלה";
                    if(req.isForMainFrame() && readingWallet){handler.post(Collector.this::endWallet);return;}
                    boolean temporaryNetworkError = err.getErrorCode()==ERROR_HOST_LOOKUP || err.getErrorCode()==ERROR_CONNECT || err.getErrorCode()==ERROR_TIMEOUT || err.getErrorCode()==ERROR_IO;
                    if(req.isForMainFrame() && !pressed && !claimSeen && loadRetries<2 &&
                        SystemClock.elapsedRealtime()+5000<deadline &&
                        temporaryNetworkError){
                        loadRetries++;
                        trace("שגיאת רשת זמנית · ממתין להשלמת חלון הטעינה");
                        // The existing polling loop owns the retry to avoid duplicate reloads.
                        return;
                    }
                    if (req.isForMainFrame()) handler.post(() -> {
                        if(web!=v)return;
                        retryableConnectionFailure = temporaryNetworkError && !pressed && !claimSeen;
                        finish("טעינת העמוד נכשלה ("+err.getErrorCode()+")", false);
                    });
                }
            });
    }

    private boolean replacePage(){
        WebView old=web;
        web=null;
        previewAllowed=false;pageLines="";liveCount=-1;
        try{
            if(observerHandle!=null){observerHandle.remove();observerHandle=null;}
            if(old!=null){old.stopLoading();old.destroy();}
            createPage();
            return true;
        }catch(RuntimeException e){
            finish("לא ניתן להפעיל מחדש את הדפדפן",false);
            return false;
        }
    }

    private void reloadCoins(){
        beforeReload();
        recoverySteps.loading(SystemClock.elapsedRealtime());
        web.reload();
    }

    private void recoverPage(boolean noReply){
        if(web==null || current!=this)return;
        long left=recoverySteps.remaining(SystemClock.elapsedRealtime());
        if(left>0){
            scanResult("ממתין לטעינה · עוד "+((left+999)/1000)+" שנ׳ לפני רענון");
            handler.postDelayed(this::check,Math.min(left,1200));return;
        }
        stalledSince=blockedSince=0;
        if(pressed || claimSeen || checkInPressed || sponsoredDeadline!=0){
            finish("הדפדפן הפסיק להגיב במהלך אימות הפעולה",false);
            return;
        }
        if(PageRecovery.exhausted(recoveries,probe) || deadline-SystemClock.elapsedRealtime()<PageRecovery.LOAD_GRACE_MS){
            if(probe && !diagnostic){
                walletFallback=true;
                if(liveCount>=0){
                    balance=liveCount;
                    worth=prefs(app).getInt("balance",-1)==balance?prefs(app).getString("worth",null):null;
                    if(worth!=null){connected=true;finish("היתרה עודכנה · הבונוסים לא נבדקו",false);return;}
                }
                trace("עמוד המטבעות לא זמין · מנסה לקרוא את הארנק בעמוד החלופי");
                beforeReload();
                if(replacePage())openWallet();
            }else{
                retryableConnectionFailure=!pageSeen;
                finish("עמוד המטבעות לא הגיב לאחר ניסיונות הטעינה",false);
            }
            return;
        }
        recoveries++;stalledReloads++;
        boolean fresh=noReply || recoveries==2;
        scanResult((noReply?"אין תגובה מהדפדפן":"אין טקסט בעמוד")+" · "+
            (fresh?"פותח דפדפן חדש":"מרענן")+" · ניסיון התאוששות "+recoveries);
        if(fresh){
            beforeReload();
            if(!replacePage())return;
            recoverySteps.loading(SystemClock.elapsedRealtime());
            web.loadUrl(PAGE);
        }else reloadCoins();
        handler.postDelayed(this::check,1200);
    }

    private boolean resumeBonusCheck(){
        if("surprise".equals(bonusKind) && !sponsoredReturning && !surpriseRoundComplete && sponsoredBaseline>=0){
            long now=SystemClock.elapsedRealtime();
            WebView task=sponsoredWindow==null?web:sponsoredWindow;
            if(task!=null && allowed(task.getUrl()) && !SurpriseReturn.protectedUrl(task.getUrl())
                    && productReturn.retryRead(now)){
                if(!restoreItemList(task,"timeout")){
                    trace("ממתין לתגובת עמוד הפריטים · בודק שוב ללא לחיצה נוספת");
                    sponsoredDeadline=Math.max(sponsoredDeadline,now+18000);
                    handler.postDelayed(this::check,1200);
                }
                return true;
            }
        }
        if(sponsoredBaseline<0 || sponsoredReturning)return false;
        // A task page stopped responding. Do not repeat a possibly submitted action.
        trace(bonusTitle+" · הפעולה לא השיבה · חוזר לאימות היתרה");
        sponsoredDeadline=SystemClock.elapsedRealtime();
        checkSponsored(readOnlyScript,web.getUrl());
        return true;
    }

    // Use a native timer. A stalled renderer cannot run its own JavaScript timeout.
    private void evaluateStep(WebView page,String script,boolean inspection,ValueCallback<String> callback){
        int request=recoverySteps.begin();
        Runnable timeout=()->{
            if(current!=this || web==null || !recoverySteps.take(request))return;
            trace("לא התקבלה תשובה מהדפדפן במשך 10 שניות");
            if(countingOffers && !inspection){callback.onReceiveValue(null);return;}
            if(resumeBonusCheck())return;
            if(inspection)recoverPage(true);
            else finish("הדפדפן לא החזיר תשובה לפעולה · נדרשת בדיקה חוזרת",false);
        };
        handler.postDelayed(timeout,10000);
        try{
            page.evaluateJavascript(script,value->{
                if(current!=this || web==null || !recoverySteps.take(request))return;
                handler.removeCallbacks(timeout);
                callback.onReceiveValue(value);
            });
        }catch(RuntimeException error){
            handler.removeCallbacks(timeout);
            if(!recoverySteps.take(request))return;
            if(countingOffers && !inspection){callback.onReceiveValue(null);return;}
            if(resumeBonusCheck())return;
            if(inspection)recoverPage(true);
            else finish("הדפדפן לא הצליח לבצע את הפעולה",false);
        }
    }
    void timedOut() {
        if(!checkInFinished)logCheckIn("זמן הבדיקה הכולל הסתיים");
        if(claimSeen){finishConfirmed();return;}
        retryableConnectionFailure = !pageSeen && !pressed;
        finish(pressed?"הכפתור נלחץ · לא התקבל אישור איסוף":!pageSeen?"עמוד המטבעות לא נטען":probe?"העמוד נטען · החשבון טרם אומת":areaSeen?"אזור האיסוף נטען · הכפתור לא זוהה":"העמוד נטען · אזור האיסוף לא זוהה",false);
    }
    private void closeSponsoredWindow(){
        if(sponsoredWindow==null)return;
        if(safeTask() && !surpriseRoundComplete && sponsoredKey!=null)shot("לפני סגירת המשימה");
        taskSafe=false;safeUrl="";taskInfo="";
        if(sponsoredWindow.getParent() instanceof android.view.ViewGroup)
            ((android.view.ViewGroup)sponsoredWindow.getParent()).removeView(sponsoredWindow);
        sponsoredWindow.stopLoading();
        sponsoredWindow.destroy();
        sponsoredWindow=null;
    }

    private void configureSponsoredNavigation(){
        if(sponsoredNavigationConfigured)return;
        sponsoredNavigationConfigured=true;
        web.getSettings().setSupportMultipleWindows(true);
        web.setWebChromeClient(new Diagnostics(){
            @Override public boolean onCreateWindow(WebView opener,boolean dialog,boolean userGesture,android.os.Message result){
                if(opener!=web || (!openingSponsored && sponsoredBaseline<0) || sponsoredWindow!=null)return false;
                sponsoredWindow=new WebView(app);
                configure(sponsoredWindow);
                sponsoredWindow.setWebChromeClient(new Diagnostics(true));
                sponsoredWindow.setWebViewClient(new Guard(){
                    public void onPageStarted(WebView v,String url,android.graphics.Bitmap icon){
                        if(v==sponsoredWindow){taskSafe=false;safeUrl="";taskInfo="טוען חלון משימה";}
                    }
                    public void onPageFinished(WebView v,String url){
                        if(v!=sponsoredWindow || !allowed(url) || url.matches("(?i).*(login|captcha|challenge|checkout|payment|/item/|/account/).*"))return;
                        v.evaluateJavascript("(function(){if(!document.body||document.querySelector('input[type=password],iframe[src*=captcha]'))return null;"+
                            "const t=document.body.innerText;return {chars:t.length,frames:document.querySelectorAll('iframe').length,"+
                            "task:/browse surprise items|super discounts|coins savings recap|explore sponsored items|coupons & shopping credits/i.test(t)};})()",raw->{
                            if(v!=sponsoredWindow || !url.equals(v.getUrl()) || current!=Collector.this)return;
                            try{
                                org.json.JSONObject data=new org.json.JSONObject(raw);
                                taskInfo=data.optInt("chars")+" תווים · "+data.optInt("frames")+" מסגרות";
                                if(data.optBoolean("task") && !taskSafe){taskSafe=true;safeUrl=url;shot("טעינת חלון המשימה");}
                            }catch(Exception ignored){taskSafe=false;}
                        });
                    }
                    public void onReceivedError(WebView v,WebResourceRequest req,WebResourceError err){
                        if(v==sponsoredWindow)report("חלון משימה · רשת "+err.getErrorCode()+(req.isForMainFrame()?" · עמוד":" · משאב"));
                    }
                    public void onReceivedHttpError(WebView v,WebResourceRequest req,WebResourceResponse response){
                        if(v==sponsoredWindow)report("חלון משימה · HTTP "+response.getStatusCode());
                    }
                });
                CookieManager.getInstance().setAcceptThirdPartyCookies(sponsoredWindow,true);
                int width=Math.max(1,opener.getWidth()),height=Math.max(1,opener.getHeight());
                sponsoredWindow.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
                sponsoredWindow.layout(0,0,width,height);
                ((WebView.WebViewTransport)result.obj).setWebView(sponsoredWindow);
                result.sendToTarget();
                logCheckIn("נפתח חלון המשימה");
                return true;
            }
        });
    }

    private void checkSponsored(String checkScript,String url){
        long now=SystemClock.elapsedRealtime();
        if(sponsoredDeadline==0){
            if(!journal.day.equals(BonusJournal.day(System.currentTimeMillis()))){
                sponsoredFinished=true;
                logCheckIn("יום הבונוסים התחלף · סיום הבדיקה הקודמת");
                allowTime(60000);handler.post(this::check);return;
            }
            unavailableSince=0;
            sponsoredDeadline=now+SPONSORED_WAIT_MS;
            handler.removeCallbacks(watchdog);
            deadline=Long.MAX_VALUE;
            logCheckIn("מחפש את המשימה הזמינה הבאה");
        }
        if(sponsoredBaseline>=0 && !sponsoredReturning){
            if(sponsoredWindow!=null && liveCount>=sponsoredBaseline+sponsoredExpected){
                confirmSponsoredBalance(liveCount);handler.post(this::check);return;
            }
            if(sponsoredWindow!=null && !destinationReady && !surpriseRoundComplete && !bonusKind.isEmpty()
                    && surpriseProgress<0 && sponsoredWindow.getProgress()>taskProgress){
                taskProgress=sponsoredWindow.getProgress();
                sponsoredDeadline=Math.min(taskStarted+105000,Math.max(sponsoredDeadline,now+30000));
            }
            if(now<sponsoredDeadline){
                if(bonusKind.equals("surprise") && !surpriseRoundComplete && checkSurpriseItems(checkScript))return;
                if(!destinationReady && !bonusKind.isEmpty() && !bonusKind.equals("surprise")){
                    WebView task=sponsoredWindow==null?web:sponsoredWindow;
                    String action="(function(){const action="+actionScript.replace("$KIND",org.json.JSONObject.quote(bonusKind))+
                        ";return {action,chars:document.body?document.body.innerText.length:0,frames:document.querySelectorAll('iframe').length};})()";
                    evaluateStep(task,action,false,raw->{
                        String value="";
                        try{
                            org.json.JSONObject info=new org.json.JSONObject(raw);
                            value=org.json.JSONObject.quote(info.optString("action"));
                            taskInfo=info.optInt("chars")+" תווים · "+info.optInt("frames")+" מסגרות";
                        }catch(Exception ignored){report("חלון משימה · נתוני טעינה חסרים");}
                        if(web==null)return;
                        if(("\"ready\"".equals(value) && task.getProgress()>=95) || "\"searched\"".equals(value)){
                            destinationReady=true;
                            long visit=bonusKind.equals("visit")?18000:6000;
                            sponsoredDeadline=SystemClock.elapsedRealtime()+visit;
                            logCheckIn(bonusTitle+" · "+(bonusKind.equals("visit")?"העמוד נטען · ממתין 18 שניות":
                                "נשלח חיפוש phone case"));
                        }
                        handler.postDelayed(this::check,1000);
                    });
                    return;
                }
                if(sponsoredWindow!=null){
                    evaluateStep(web,checkScript+"4)",false,value->{
                        if(web==null)return;
                        String result=value==null?"":value.replace("\"","");
                        if(result.startsWith("sponsored:balance:")){
                            int after=Integer.parseInt(result.substring("sponsored:balance:".length()));
                            confirmSponsoredBalance(after);
                        }
                        handler.postDelayed(this::check,1500);
                    });
                }else handler.postDelayed(this::check,1000);
                return;
            }
            if(!destinationReady && !bonusKind.isEmpty() && !bonusKind.equals("surprise"))
                logCheckIn(bonusTitle+" · לא זוהתה פעולה זמינה · בודק את היתרה");
            if(!surpriseRoundComplete && bonusKind.equals("surprise"))trace("סיום ללא אישור מהמונה");
            sponsoredReturning=true;
            boolean keep=coinPage(url);
            closeSponsoredWindow();
            if(keep){
                sponsoredDeadline=now+8000;
                logCheckIn("בודק את הארנק בחלון הראשי הקיים");
            }else reloadForReward(now);
            handler.postDelayed(this::check,900);
            return;
        }
        // A slow reload can supply its first valid balance after the settle deadline.
        if(sponsoredReturning && liveCount>=0 && liveCount-sponsoredBaseline>=sponsoredExpected){
            confirmSponsoredBalance(liveCount);
            handler.post(this::check);
            return;
        }
        if(sponsoredReturning && !refreshed && now>=sponsoredDeadline){
            if(!bonusKind.equals("surprise") || surpriseRoundComplete || surpriseItems.length()>0 || liveCount<0){
                reloadForReward(now);handler.postDelayed(this::check,1200);return;
            }
        }
        if(sponsoredReturning && liveCount<0 && now>=sponsoredDeadline && recoverySteps.remaining(now)>0){
            handler.postDelayed(this::check,1000);
            return;
        }
        if(now>=sponsoredDeadline){
            logCheckIn(sponsoredBaseline<0?"לא הופיע כפתור זמין לסבב הבא":bonusTitle+(liveCount<0?" · לא התקבלה יתרה לאימות":" · לא זוהתה עלייה בסכום הצפוי"));
            if(sponsoredKey!=null){advanceRewardQueue();return;}
            finishBonusPass();return;
        }
        if(!sponsoredReturning && bonusQueue.release(System.currentTimeMillis())){
            unavailableSince=0;syncBonusCounts();logCheckIn("זמן ההמתנה הסתיים · המשימה זמינה לניסיון נוסף");
        }
        openingSponsored=!sponsoredReturning;
        web.getSettings().setJavaScriptCanOpenWindowsAutomatically(openingSponsored);
        evaluateStep(web,checkScript+(sponsoredReturning?4:3)+","+new org.json.JSONArray(bonusQueue.skipped())+")",false,value->{
            openingSponsored=false;
            if(web==null)return;
            web.getSettings().setJavaScriptCanOpenWindowsAutomatically(false);
            String result=value==null?"":value.replace("\\\"","").replace("\"","");
            if(result.equals("auth") || result.equals("verify")){
                logCheckIn("בדיקת המשימה נעצרה · נדרשת כניסה או אימות");
                if(result.equals("verify"))recovery=url;
                finish(result.equals("verify")?VERIFY:AUTH,false);return;
            }
            if(!result.equals("sponsored:unavailable"))unavailableSince=0;
            if(result.startsWith("sponsored:pressed:")){
                String[] amounts=result.substring("sponsored:pressed:".length()).split(":",4);
                if(amounts.length!=4 || !amounts[0].matches("[0-9]{1,9}") || !amounts[1].matches("[1-9][0-9]{0,3}")){
                    logCheckIn("תשובת כפתור התגמול לא זוהתה · הסבב הופסק");
                    sponsoredFinished=true;
                    handler.post(this::check);
                    return;
                }
                sponsoredBaseline=Integer.parseInt(amounts[0]);
                sponsoredExpected=Integer.parseInt(amounts[1]);
                sponsoredKey=amounts[2];
                bonusAttempted=true;
                String name=amounts[3].toLowerCase(java.util.Locale.ROOT);
                bonusTitle=amounts[3];
                bonusKind=name.contains("browse surprise items") || name.contains("tap 3 items")?"surprise":
                    name.contains("search for what you love")?"search":
                    (name.contains("explore sponsored items") || name.contains("browse recently viewed items") || name.contains("coins savings recap") || name.contains("view super discounts") || name.startsWith("coupons "))?"visit":"";
                taskStarted=SystemClock.elapsedRealtime();taskProgress=0;refreshed=false;
                destinationReady=false;planned="";lastProductState="";
                sponsoredDeadline=SystemClock.elapsedRealtime()+(bonusKind.isEmpty()?REWARD_VISIT_MS:SPONSORED_WAIT_MS);
                productReturn.reset();
                surpriseRoundComplete=false;surpriseProgress=-1;nextSurpriseTap=0;
                surpriseChangedAt=SystemClock.elapsedRealtime();surpriseLogAt=0;
                while(surpriseItems.length()>0)surpriseItems.remove(surpriseItems.length()-1);
                logCheckIn("נפתחה משימה"+BonusJournal.round(sponsoredKey)+" · יתרה לפני "+sponsoredBaseline+" · תגמול צפוי "+sponsoredExpected+" · "+amounts[3]+" · ממתין לאישור");
            }else if(result.startsWith("sponsored:balance:")){
                int after=Integer.parseInt(result.substring("sponsored:balance:".length()));
                confirmSponsoredBalance(after);
            }else if(result.equals("sponsored:scroll")){
                logCheckIn("גולל לחיפוש משימות נוספות לפני משימת ההפתעה");
            }else if(result.equals("sponsored:deferred")){
                logCheckIn("Browse surprise items נשמרה לסוף · ממתין לטעינת יתר המשימות");
            }else if(result.equals("sponsored:opening")){
                logCheckIn("פותח את חלון המשימות לחיפוש הבונוס הבא");
            }else if(result.equals("sponsored:no-balance")){
                logCheckIn("ממתין ליתרה לפני ניסיון תגמול");
            }else if(result.equals("sponsored:unavailable")){
                if(unavailableSince==0)unavailableSince=SystemClock.elapsedRealtime();
                logCheckIn("זוהו שורות תגמול · ממתין לכפתור זמין");
                if(SystemClock.elapsedRealtime()-unavailableSince>=6000){
                    finishBonusPass();return;
                }
            }
            handler.postDelayed(this::check,sponsoredFinished?0:1000);
        });
    }
    // Coordinates are relative to the checked WebView viewport, never the device screen.
    private boolean tapProduct(WebView page,org.json.JSONObject result){
        double x=result.optDouble("x"),y=result.optDouble("y");
        if(!(x>0 && x<1 && y>0 && y<1) || page.getWidth()<2 || page.getHeight()<2)return false;
        long start=SystemClock.uptimeMillis();
        android.view.MotionEvent event=android.view.MotionEvent.obtain(start,start,
                android.view.MotionEvent.ACTION_DOWN,(float)(x*page.getWidth()),(float)(y*page.getHeight()),0);
        try{
            event.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
            if(!page.dispatchTouchEvent(event))return false;
            event.setAction(android.view.MotionEvent.ACTION_UP);
            return page.dispatchTouchEvent(event);
        }catch(RuntimeException ignored){return false;}
        finally{event.recycle();}
    }

    private void reportProducts(org.json.JSONObject result,String state,boolean fallback){
        long now=SystemClock.elapsedRealtime();
        if(now<surpriseLogAt && state.equals(lastProductState))return;
        lastProductState=state;
        surpriseLogAt=now+7000;
        org.json.JSONObject stats=result.optJSONObject("stats");
        String label=fallback?"סריקה חלופית":"סריקת מוצרים";
        if(stats==null){
            trace(label+" · "+state+" · "+(sponsoredWindow==null?"עמוד ראשי":"חלון משימה"));
            return;
        }
        trace(label+" · תמונות "+stats.optInt("images")+" · מוצרים "+stats.optInt("products")
            +" · גודל או מיקום "+stats.optInt("small")+" · ללא זיהוי "+stats.optInt("unknown")
            +" · כפולים "+stats.optInt("duplicate")+" · מוסתרים "+stats.optInt("covered")
            +" · מחוץ למסך "+stats.optInt("offscreen")+" · שכבה מעל "+stats.optInt("overlay")
            +" · ללא רכיב "+stats.optInt("empty")+" · נפסלו "+stats.optInt("unsafe")
            +(state.equals("scrolling")?" · גלילה "+stats.optInt("before")+" → "+stats.optInt("after")
              +" · גובה "+stats.optInt("height")+" · תצוגה "+stats.optInt("viewport"):"")
            +(stats.has("changed")?(stats.optBoolean("changed")?" · המוצרים זזו":" · ללא תזוזה"):""));
    }

    private boolean restoreItemList(WebView task,String state){
        long now=SystemClock.elapsedRealtime();
        String url=task.getUrl(),list=productReturn.list;
        if(!allowed(url) || !allowed(list) || !productReturn.shouldReturn(url,state,now))return false;
        WebBackForwardList history=task.copyBackForwardList();
        int index=history.getCurrentIndex(),back=0;
        for(int i=index-1;i>=0 && !list.equals(url);i--){
            if(list.equals(history.getItemAtIndex(i).getUrl())){back=i-index;break;}
        }
        productReturn.returns++;
        productReturn.list=null;
        planned="";taskSafe=false;safeUrl="";
        surpriseChangedAt=now;
        nextSurpriseTap=now+4000;
        sponsoredDeadline=now+35000;
        trace(("product".equals(state)?"יציאה מעמוד מוצר":"טעינת הפריטים התעכבה")+
            " · חוזר לרשימת המשימה ובודק את המונה · "+surpriseProgress+"/3");
        if(back<0)task.goBackOrForward(back);
        else task.loadUrl(list);
        handler.postDelayed(this::check,1200);
        return true;
    }

    private boolean checkSurpriseItems(String checkScript){
        WebView taskView=sponsoredWindow==null?web:sponsoredWindow;
        if(taskView==null || !allowed(taskView.getUrl()))return false;
        long now=SystemClock.elapsedRealtime();
        String taskUrl=taskView.getUrl();
        if(SurpriseReturn.protectedUrl(taskUrl)){
            logCheckIn("חלון מוגן · עובר לאימות היתרה");
            sponsoredDeadline=now;handler.post(this::check);return true;
        }
        boolean fallback=now-surpriseChangedAt>=10000;
        String code=surpriseScript.replace("$PLAN",org.json.JSONObject.quote(planned)).replace("$RECOVER",String.valueOf(fallback)).replace("$PREVIOUS",String.valueOf(surpriseProgress))
                .replace("$WAITING",String.valueOf(now<nextSurpriseTap)).replace("$PRIOR",new org.json.JSONArray(visitedProducts).toString()).replace("$SEEN",surpriseItems.toString());
        evaluateStep(taskView,code,false,value->{
            if(web==null || (taskView!=web && taskView!=sponsoredWindow))return;
            try{
                org.json.JSONObject result=new org.json.JSONObject(value);
                String state=result.optString("state");
                int progress=result.optInt("progress",-1);
                if(!taskUrl.equals(taskView.getUrl())){handler.postDelayed(this::check,700);return;}
                taskInfo=result.optInt("chars")+" תווים · "+result.optInt("frames")+" מסגרות · "+state;
                if(state.equals("error"))report("סקריפט משימת מוצרים · "+result.optString("reason","שגיאה"));
                if(taskView==sponsoredWindow){
                    taskSafe=progress>=0 && !state.equals("protected") && !taskUrl.matches("(?i).*(login|captcha|challenge|checkout|payment).*");
                    safeUrl=taskSafe?taskUrl:"";
                }
                if(progress>=0)productReturn.list=null;
                if(restoreItemList(taskView,state))return;
                boolean usingFallback=fallback && progress==surpriseProgress;
                if(state.equals("protected")){
                    logCheckIn("חלון מוגן · מדלג על הפעולה");
                    sponsoredDeadline=now;
                }
                if(progress>surpriseProgress){
                    surpriseChangedAt=SystemClock.elapsedRealtime();
                    surpriseLogAt=0;
                    shot(surpriseProgress<0?"פתיחת משימה":"לאחר לחיצה · "+progress+"/3");
                    surpriseProgress=progress;
                    sponsoredDeadline=surpriseChangedAt+30000;
                    logCheckIn("משימת פריטים · "+progress+"/3");
                }
                reportProducts(result,state,usingFallback);
                if(state.equals("menu"))logCheckIn("עדיין בחלון המשימות · ממתין לעמוד שלושת הפריטים");
                if(state.equals("plan")){
                    if(now-surpriseChangedAt>28000){sponsoredDeadline=now;handler.post(this::check);return;}
                    planned=result.getString("key");
                    shot("לפני לחיצה · "+progress+"/3");
                    handler.postDelayed(this::check,250);return;
                }
                planned="";
                if(state.equals("stuck") && usingFallback){
                    logCheckIn("הגלילה לא שינתה את הרשימה · עובר לאימות יתרה");
                    sponsoredDeadline=SystemClock.elapsedRealtime();
                }
                boolean touch=state.equals("touch");
                if(touch && (!taskUrl.equals(taskView.getUrl()) || !tapProduct(taskView,result))){
                    logCheckIn("המגע לא התקבל בחלון המשימה");
                    surpriseItems.put(result.getString("key"));
                }else if(state.equals("opened") || touch){
                    surpriseItems.put(result.getString("key"));
                    visitedProducts.add(result.getString("key"));
                    productReturn.tapped(taskUrl,SystemClock.elapsedRealtime());
                    handler.postDelayed(()->{
                        if(current==this && taskView==sponsoredWindow && safeTask())shot("אחרי שליחת לחיצה");
                    },600);
                    nextSurpriseTap=SystemClock.elapsedRealtime()+8000;
                    sponsoredDeadline=Math.max(sponsoredDeadline,nextSurpriseTap+24000);
                    logCheckIn((touch?"נשלח מגע למוצר":"נשלחה לחיצה למוצר")+" · ממתין לעדכון המונה באתר · "+progress+"/3");
                }else if(state.equals("complete") || state.equals("transition")){
                    surpriseRoundComplete=true;
                    sponsoredDeadline=SystemClock.elapsedRealtime()+1500;
                    logCheckIn("האתר הציג סיום סבב פריטים או מעבר לסבב הבא");
                }
            }catch(org.json.JSONException | NullPointerException ignored){logCheckIn("חלון המשימה לא החזיר נתוני מוצרים");}
            if(sponsoredWindow!=null){
                evaluateStep(web,checkScript+"4)",false,balanceResult->{
                    if(web==null)return;
                    String result=balanceResult==null?"":balanceResult.replace("\"","");
                    if(result.matches("sponsored:balance:[0-9]{1,9}"))
                        confirmSponsoredBalance(Integer.parseInt(result.substring("sponsored:balance:".length())));
                    handler.postDelayed(this::check,1000);
                });
            }else handler.postDelayed(this::check,1000);
        });
        return true;
    }

    private void reloadForReward(long now){
        refreshed=true;journal.reloads++;sponsoredDeadline=now+SPONSORED_SETTLE_MS;
        logCheckIn("אין עדכון מאומת · טוען את הארנק מחדש");
        recoverySteps.loading(now);web.loadUrl(PAGE);
    }

    private void confirmSponsoredBalance(int after){
        if(sponsoredBaseline<0 || sponsoredExpected<=0 || after-sponsoredBaseline<sponsoredExpected)return;
        bonusQueue.verified(sponsoredKey);
        finalPass=false;
        sponsoredRound++;
        journal.wallet(after);
        if(after>liveCount){liveCount=after;balance=after;worth=null;}
        WalletDays.record(prefs(app),after,null,-1);
        journal.record(prefs(app),sponsoredKey,bonusTitle,true,sponsoredExpected,"אושר · +"+sponsoredExpected);
        Actions.walletNotice(app,after,after==prefs(app).getInt("balance",-1)?prefs(app).getString("worth",null):null);
        logCheckIn(bonusTitle+BonusJournal.round(sponsoredKey)+" אושר · יתרה "+sponsoredBaseline+" ← "+after
            +" · תגמול צפוי "+sponsoredExpected);
        closeSponsoredWindow();
        markRewardAttempted();
    }

    private void markRewardAttempted(){
        syncBonusCounts();
        sponsoredKey=null;bonusKind="";bonusTitle="";
        sponsoredBaseline=-1;
        sponsoredReturning=false;
        sponsoredDeadline=0;
    }

    private void advanceRewardQueue(){
        String why=bonusKind.equals("surprise") && surpriseProgress>=0?"מונה "+surpriseProgress+"/3 · "+lastProductState+" · ":"";
        bonusQueue.failed(sponsoredKey,System.currentTimeMillis());
        journal.record(prefs(app),sponsoredKey,bonusTitle,false,0,why+"ללא זיכוי מאומת");
        closeSponsoredWindow();
        markRewardAttempted();
        if(coinPage(web.getUrl()) && liveCount>=0){
            handler.post(this::check);
            return;
        }
        journal.reloads++;recoverySteps.loading(SystemClock.elapsedRealtime());
        web.loadUrl(PAGE);
        handler.postDelayed(this::check,1500);
    }

    int siteCount=-1;
    void fromSite(org.json.JSONObject data){
        int count=data.optInt("balance",-1);
        if(count<0 || (liveCount>=0 && count<liveCount))return;
        if(siteCount!=count)trace("יתרה מלשונית האתר · "+count+" מטבעות");
        siteCount=count;
        publishWalletSnapshot(data);
        if(probe && (readingWallet || (!pageSeen && !checkInPressed && sponsoredDeadline==0))){
            balance=count;connected=true;
            worth=prefs(app).getString("worth",null);
            if(readingWallet)endWallet();
            else if(!diagnostic && !claimSeen && !pressed && recoveries>0){walletFallback=true;finish("היתרה עודכנה מלשונית האתר · הבונוסים לא נבדקו",false);}
        }
    }
    private void publishWalletSnapshot(org.json.JSONObject snapshot){
        if(snapshot==null)return;
        int count=snapshot.optInt("balance",-1);
        if(count<0)return;
        if(count>0){connected=true;accountOnline(app);}
        if(liveCount!=count)trace("יתרה מהאתר · "+count+" מטבעות"+
            (snapshot.isNull("worth")?"":" · "+snapshot.optString("worth")));
        journal.wallet(count);
        liveCount=count;
        saveSnapshot(app,snapshot,count);
        if(checkInPressed && !checkInFinished && checkInBaseline>=0 &&
                count-checkInBaseline==checkInExpected)
            confirmCheckIn("בונוס +"+checkInExpected+" אושר · יתרה "+checkInBaseline+" ← "+count);
        if(pendingWallet && walletUpdated(firstConfirmedBalance,baselineWorth,count,null)){
            pendingWallet=false;
            balance=count;
            worth=prefs(app).getString("worth",null);
        }
    }

    static void saveSnapshot(Context app,org.json.JSONObject snapshot,int count){
        if(count<0)return;
        SharedPreferences p=prefs(app);
        String localWorth=snapshot.optString("worth","");
        if(localWorth.equals("null"))localWorth="";
        WalletDays.record(p,count,localWorth,-1);
        int previous=p.getInt("balance",-1);
        if(localWorth.isEmpty() && count==previous)localWorth=p.getString("worth","");
        boolean waiting=p.getBoolean("walletPending",false);
        boolean stillWaiting=waiting && !walletUpdated(p.getInt("pendingBaseline",-1),p.getString("pendingWorth",null),count,localWorth);
        if(WalletChange.day(p.getLong("balanceAt",0))==WalletChange.day(System.currentTimeMillis()) && waiting==stillWaiting && count==p.getInt("balance",-1) && localWorth.equals(p.getString("worth","")))return;
        SharedPreferences.Editor saved=p.edit();
        if(localWorth.isEmpty())saved.remove("worth");else saved.putString("worth",localWorth);
        WalletDays.settle(p,saved,count,System.currentTimeMillis());
        saved.putInt("balance",count).putLong("balanceAt",System.currentTimeMillis()).putBoolean("walletPending",stillWaiting).apply();
        long noticeAt=p.getLong("collectionNoticeAt",0);
        boolean delayed=DailyTime.confirmedToday(noticeAt,System.currentTimeMillis());
        if(!stillWaiting || count<previous){
            Actions.changed(app,previous,count,localWorth);
            if(delayed && !stillWaiting)p.edit().remove("collectionNoticeAt").apply();
        }
        Actions.refresh(app);
    }

    void check() {
        if (web == null) return;
        if(!DailyTime.confirmedToday(started,System.currentTimeMillis())){claimSeen=false;finish("יום האיסוף התחלף במהלך הבדיקה",false);return;}
        if(readingWallet)return;
        String url = web.getUrl();

        if (SystemClock.elapsedRealtime() >= deadline) { timedOut(); return; }
        scans++;
        if(!allowed(url)){
            if(url==null || "about:blank".equals(url)){
                long now=SystemClock.elapsedRealtime();
                if(stalledSince==0)stalledSince=now;
                if(now-stalledSince>=PageRecovery.LOAD_GRACE_MS){recoverPage(true);return;}
            }
            scanInfo="";scanResult("ממתין לפתיחת האתר");
            handler.postDelayed(this::check,1000);return;
        }
        WebView page=web;
        evaluateStep(page,inspectScript,true,value->{
            if(web!=page || current!=this)return;
            if(!url.equals(page.getUrl())){
                scanResult("העמוד התחלף · מתחיל קריאה חוזרת");
                handler.postDelayed(this::check,500);return;
            }
            boolean blank=false;
            previewAllowed=false;
            try{
                org.json.JSONObject read=new org.json.JSONObject(value==null?"":value);
                blank=read.optBoolean("blank");
                previewAllowed=!read.optBoolean("privatePage");
                scanInfo=previewAllowed?read.optInt("chars")+" תווים · "+read.optInt("frames")+" מסגרות":"מחוץ לתצוגת המטבעות";
                String lines=read.optString("lines","");
                if(!lines.equals(pageLines) && !lines.isEmpty())trace("נקרא מהאתר · "+lines.substring(0,Math.min(380,lines.length())));
                pageLines=lines;
                publishWalletSnapshot(read.optJSONObject("wallet"));
                if(read.optBoolean("walletError"))trace("שגיאה בפענוח שורת הארנק");
                scanInfo+=" · טעינה "+page.getProgress()+"%";
                recoverySteps.observe(SystemClock.elapsedRealtime(),page.getProgress(),read.optInt("frames",-1));
                if(previewAllowed)pageSeen=!blank;
            }catch(org.json.JSONException badRead){blank=true;scanInfo="העמוד לא החזיר נתונים";pageLines="";}
            if(blank && !claimSeen && !checkInPressed && sponsoredDeadline==0){
                areaSeen=false;checkInDeadline=0;
                long now=SystemClock.elapsedRealtime();
                if(stalledSince==0)stalledSince=now;
                long left=Math.max(recoverySteps.remaining(now),PageRecovery.LOAD_GRACE_MS-(now-stalledSince));
                if(left<=0){recoverPage(false);return;}
                scanResult("אין טקסט בעמוד · רענון אפשרי בעוד "+((left+999)/1000)+" שנ׳");
                handler.postDelayed(this::check,1200);return;
            }
            stalledSince=0;
            if(lastScan.startsWith("אין טקסט") || lastScan.startsWith("אין תגובה"))lastScan="";
            checkLoaded(url);
        });
    }

    private void countOffers(String script){
        long now=SystemClock.elapsedRealtime();
        if(!countingOffers){
            countingOffers=true;offersStarted=now;
            if(deadline-now<35000)allowTime(35000);
            logCheckIn("סורק את רשימת הבונוסים לפני תחילת המשימות");
        }
        boolean expired=now-offersStarted>=22000;
        boolean rewind=rewindOffers || expired;
        evaluateStep(web,script+"6,"+(rewind?"[\"#rewind\"]":"[]")+")",false,raw->{
            if(web==null)return;
            long tick=SystemClock.elapsedRealtime();
            boolean end=expired;
            boolean complete=false;
            if(raw!=null && raw.startsWith("{")){
                try{
                    org.json.JSONObject page=new org.json.JSONObject(raw);
                    org.json.JSONObject found=page.getJSONObject("offers");
                    int old=offers.length();
                    for(Iterator<String> it=found.keys();it.hasNext();){
                        String key=it.next();int amount=found.optInt(key);
                        if(amount>0 && amount<=9999)offers.put(key,amount);
                    }
                    int height=page.optInt("height");
                    boolean changed=page.optBoolean("more") || height!=panelHeight || old!=offers.length();
                    panelHeight=height;
                    if(changed || stableOffers==0)stableOffers=tick;
                    if(rewind){end=true;complete=!changed && !expired;}
                    else if(tick-stableOffers>=2200)rewindOffers=true;
                }catch(org.json.JSONException e){report("לא ניתן לקרוא את סיכום הבונוסים");}
            }else if("\"auth\"".equals(raw) || "\"verify\"".equals(raw)){
                countingOffers=false;if("\"verify\"".equals(raw))recovery=web.getUrl();finish("\"auth\"".equals(raw)?AUTH:VERIFY,false);return;
            }else if(rewind)end=true;
            if(end){
                offersFinished=true;countingOffers=false;
                long stamp=System.currentTimeMillis();
                for(Iterator<String> it=offers.keys();it.hasNext();){
                    String key=it.next();
                    if(bonusQueue.reopenSurprise(key)){
                        journal.results.put("Browse surprise items"+BonusJournal.round(key),"זמין שוב באתר");
                        trace("האתר מציג משימת הפתעה זמינה · בודק שוב"+BonusJournal.round(key));
                    }
                }
                if((complete || offers.length()>0) && journal.day.equals(BonusJournal.day(stamp))){
                    SharedPreferences p=prefs(app);
                    p.edit().putString(BonusJournal.SCAN,offers.toString()).putString("offersDay",journal.day)
                        .putLong("offersAt",stamp).putBoolean("offersComplete",complete).apply();
                    logCheckIn((complete?"הסריקה הסתיימה":"סריקה חלקית")+" · "+BonusJournal.totals(p,stamp).available());
                }else{
                    if(journal.day.equals(BonusJournal.day(stamp)))prefs(app).edit().putBoolean("offersComplete",false).apply();
                    logCheckIn("רשימת הבונוסים לא אומתה · ממשיך לבדיקה");
                }
            }
            handler.postDelayed(this::check,end?250:750);
        });
    }

    boolean sessionChecked, confirmingLogout;
    long sessionSince, gateSince;
    static void accountOnline(Context context){
        SharedPreferences p=prefs(context);
        if("in".equals(p.getString("account","unknown")))return;
        p.edit().putString("account","in").putLong("accountAt",System.currentTimeMillis()).apply();
        Actions.connection(context,true,null,false);
        Actions.refresh(context);
    }
    private void checkSession(String url){
        WebView page=web;
        if(sessionSince==0){sessionSince=SystemClock.elapsedRealtime();trace("בודק חיבור לחשבון מול האתר");}
        evaluateStep(page,readOnlyScript+"8)",true,value->{
            if(web!=page || current!=this)return;
            if(!url.equals(page.getUrl())){gateSince=0;handler.postDelayed(this::check,600);return;}
            long now=SystemClock.elapsedRealtime();
            if("\"verify\"".equals(value)){recovery=url;finish(VERIFY,false);return;}
            if("\"auth\"".equals(value)){
                if(gateSince==0){gateSince=now;trace("זוהה מסך כניסה · ממתין לסיום ההפניה");}
                if(now-gateSince<6500){handler.postDelayed(this::check,1000);return;}
                confirmingLogout=true;
                finish(AUTH,false);return;
            }
            gateSince=0;
            if("\"connected\"".equals(value)){
                connected=true;accountOnline(app);trace("החיבור אומת בעמוד המטבעות");
                if(accountCheck || diagnostic){finish("החשבון מחובר",false);return;}
            }else if(!"\"ready\"".equals(value) && now-sessionSince<12000){
                handler.postDelayed(this::check,800);return;
            }
            sessionChecked=true;
            checkLoaded(url);
        });
    }
    void checkLoaded(String url){
        if(!sessionChecked){checkSession(url);return;}
        if(probe || claimSeen)scanResult(stage());
        String checkScript=(claimSeen || pressed)?readOnlyScript:script;
        long clock=System.currentTimeMillis();
        if(!DailyTime.confirmedToday(started,clock)){
            claimSeen=false;finish("יום האיסוף התחלף במהלך הבדיקה",false);return;
        }
        boolean allowBonus=!dailyOnly && DailyTime.bonusesAllowed(clock,prefs(app).getLong("confirmedAt",0),diagnostic || accountCheck);
        if(allowBonus && probe && !claimSeen && !checkedDailyPage && DailyTime.open(clock)){
            if(dailyPageSince==0)dailyPageSince=SystemClock.elapsedRealtime();
            evaluateStep(web,readOnlyScript+"7)",false,value->{
                if(current!=this || web==null)return;
                if("\"auth\"".equals(value)){finish(AUTH,false);return;}
                if("\"verify\"".equals(value)){recovery=url;finish(VERIFY,false);return;}
                if("\"daily-available\"".equals(value)){
                    if(!DailyTime.confirmedToday(started,System.currentTimeMillis())){handler.post(this::check);return;}
                    trace("האתר מציג איסוף יומי זמין · בודק את הכפתור לפני בונוסים");
                    probe=false;script=claimScript;
                    prefs(app).edit().remove("confirmedAt").remove("walletPending")
                        .putLong("dailyAttempt",started).apply();
                    Actions.refresh(app);
                    allowTime(540000);
                }else if(!"\"daily-confirmed\"".equals(value) && SystemClock.elapsedRealtime()-dailyPageSince<12000){
                    handler.postDelayed(this::check,750);return;
                }
                checkedDailyPage=true;
                handler.post(this::check);
            });
            return;
        }
        if(allowBonus && !checkInFinished && bonusDay(started).equals(prefs(app).getString("checkInConfirmedDay","")))
            checkInFinished=journal.daily=true;
        if(allowBonus && !checkInFinished && LedgerSync.hasCheckInCredit(app,started))
            confirmCheckIn("זיכוי Daily check-in נמצא בהיסטוריית האתר");
        if(claimSeen && pendingWallet && SystemClock.elapsedRealtime()<waitForCredit){
            if(prefs(app).getBoolean("walletPending",false)){
                handler.postDelayed(this::check,1000);return;
            }
            pendingWallet=false;
            balance=prefs(app).getInt("balance",-1);
            worth=prefs(app).getString("worth",null);
        }
        if(!offersFinished && allowBonus &&
                !checkInPressed && sponsoredDeadline==0 && (countingOffers || previewAllowed)){
            countOffers(checkScript);return;
        }
        if(checkInFinished && !sponsoredFinished && allowBonus){
            configureSponsoredNavigation();
            checkSponsored(checkScript,url);return;
        }
        if(!checkInFinished && allowBonus){
            journal.checked=true;
            if(checkInDeadline==0 && previewAllowed){
                if(deadline-SystemClock.elapsedRealtime()<CHECK_IN_SEARCH_MS+10000)
                    allowTime(CHECK_IN_SEARCH_MS+10000);
                checkInDeadline=SystemClock.elapsedRealtime()+CHECK_IN_SEARCH_MS;
                logCheckIn("מחפש את שורת הבונוס");
            }
            evaluateStep(web,checkScript+(checkInPressed?2:1)+")",false,value->{
                if(web==null)return;
                if("\"auth\"".equals(value) || "\"verify\"".equals(value)){
                    boolean verify="\"verify\"".equals(value);
                    logCheckIn(verify?"נדרש אימות באתר":"נדרשת התחברות");
                    if(verify)recovery=url;
                    finish(verify?VERIFY:AUTH,false);return;
                }
                String result=value==null?"":value.replace("\"","");
                long now=SystemClock.elapsedRealtime();
                if(checkInDeadline==0 && !previewAllowed && !result.startsWith("check-in:")){
                    handler.postDelayed(this::check,1200);return;
                }
                if(result.startsWith("check-in:pressed:")){
                    checkInPressed=true;
                    unresolvedSince=0;
                    checkInDeadline=now+CHECK_IN_CONFIRMATION_MS;
                    String[] parts=result.split(":");
                    checkInExpected=Integer.parseInt(parts[2]);
                    checkInBaseline=Integer.parseInt(parts[3]);
                    logCheckIn("נלחץ כפתור בונוס +"+parts[2]);

                }else if(result.equals("check-in:checked")){
                    confirmCheckIn("Daily check-in · זוהה ✓ במקום כפתור הפעולה · כבר נאסף · ממשיך לבונוס הבא");
                }else if(result.equals("check-in:completed")){
                    confirmCheckIn("האתר מציג שהמשימה הושלמה");
                }else {
                    String[] observation=result.split(":");
                    if(checkInPressed && checkInBaseline>=0 && observation.length==3
                            && Integer.parseInt(observation[2])-checkInBaseline==checkInExpected){
                        liveCount=Integer.parseInt(observation[2]);
                        confirmCheckIn("הבונוס אושר לפי העלייה ביתרה");
                        handler.post(this::check);return;
                    }
                    if(observation.length==3)result=observation[0]+":"+observation[1];
                    String state=result.equals("check-in:opening-rewards")?"נפתח חלון הבונוסים · ממתין לכרטיס הצ׳ק־אין":
                            result.equals("check-in:no-row")?"השורה טרם זוהתה":
                            result.equals("check-in:other-tasks")?"נמצאו בונוסים אחרים · בודק אם הצ׳ק־אין זמין":
                            result.equals("check-in:no-control")?"השורה זוהתה, הכפתור טרם זוהה":
                            result.equals("check-in:disabled")?"הכפתור חסום":
                            result.equals("check-in:available")?"הכפתור עדיין מוצג לאחר הלחיצה":"עמוד המטבעות עוד לא זמין";
                    trace(state);
                    if(result.equals("check-in:no-control") || result.equals("check-in:disabled") ||
                            result.equals("check-in:other-tasks") || (checkInPressed && result.equals("check-in:available"))){
                        if(unresolvedSince==0)unresolvedSince=now;
                    }
                    if(unresolvedSince>0 && now-unresolvedSince>=(checkInPressed?15000:6000)){
                        logCheckIn("Daily check-in · אין אישור ברור · מדלג לבדיקה הבאה בלי לסמן כנאסף");
                        checkInFinished=true;
                    }
                    if(!checkInFinished && checkInDeadline>0 && now>=checkInDeadline){
                        logCheckIn(checkInPressed?"הסתיימה ההמתנה ללא אישור מפורש מהאתר":"הסתיימה ההמתנה ללא כפתור זמין");
                        checkInFinished=true;
                    }
                }
                handler.postDelayed(this::check,checkInFinished?0:750);
            });
            return;
        }
        boolean retry=pressed && !claimSeen && !probe;
        boolean ready=dailyClicks<4 && SystemClock.elapsedRealtime()>=retryAt;
        String call=retry?script+"5,{before:"+firstConfirmedBalance+",amount:"+expected+",ready:"+ready+"})":checkScript+"0)";
        evaluateStep(web,call,false, value -> {
            if(web!=null && !probe && !claimSeen && (value==null || !value.startsWith("{"))){
                boolean missing=value==null || "null".equals(value);
                scanResult(missing?"שגיאת קריאה":"ממתין לתשובת האתר");
                if(!pressed && missing && stalledReloads<5){
                    long now=SystemClock.elapsedRealtime();
                    if(blockedSince==0)blockedSince=now;
                    if(now-blockedSince>=PageRecovery.LOAD_GRACE_MS && recoverySteps.remaining(now)==0){
                        trace("קריאת העמוד נכשלה · רענון "+(++stalledReloads));
                        blockedSince=0;reloadCoins();handler.postDelayed(this::check,2000);return;
                    }
                }
            }
            if (web == null) return;

            if ("\"verify\"".equals(value)) { recovery=url; finish(VERIFY,false); return; }
            if ("\"confirmed\"".equals(value)) {
                pageSeen=true;areaSeen=true;
                if(diagnostic || accountCheck){connected=true;finish("החשבון מחובר",false);return;}
                if(!claimSeen){confirmAndRefresh();return;}
            }
            if ("\"connected\"".equals(value) && probe && !claimSeen){connected=true;finish("החשבון מחובר",false);return;}
            if(value!=null && value.startsWith("{")){
                try{
                    org.json.JSONObject result=new org.json.JSONObject(value);
                    String state=result.optString("state");
                    if(!probe && !claimSeen){
                        String note=result.optString("reason","מחפש את אזור האיסוף");
                        if(state.equals("pressed"))note="נשלחה לחיצה · ממתין לאישור";
                        else if(state.equals("confirmed"))note="האיסוף אושר";
                        else if(state.equals("connected"))note="ממתין לאישור ולשינוי ביתרה";
                        if(result.optBoolean("blocked") || note.contains("כפתור פעיל"))buttonLabel="Collect";
                        if(result.optInt("balance",-1)>=0)liveCount=result.optInt("balance");
                        scanResult(note);
                    }
                    areaSeen |= result.optBoolean("daily") || state.equals("pressed") || state.equals("confirmed");
                    if(state.equals("waiting") && !probe && !claimSeen && stalledReloads<5){
                        long now=SystemClock.elapsedRealtime();
                        if(blockedSince==0)blockedSince=now;
                        if(now-blockedSince>=PageRecovery.LOAD_GRACE_MS && recoverySteps.remaining(now)==0){
                            logCheckIn("האיסוף עדיין לא זמין · רענון "+(++stalledReloads));
                            blockedSince=0;stalledSince=0;
                            reloadCoins();
                            handler.postDelayed(this::check,2000);return;
                        }
                    }else blockedSince=0;
                    if(state.equals("pressed")){
                        retryAt=SystemClock.elapsedRealtime()+20000;
                        logCheckIn("נשלחה לחיצת איסוף "+(++dailyClicks)+" · יתרה לפני הלחיצה "+result.optInt("baseline",-1));
                    }
                    if(state.equals("pressed") && !pressed){
                        pressed=true;connected=true;
                        buttonLabel=result.optString("label");expected=result.optInt("expected",-1);
                        firstConfirmedBalance=result.optInt("baseline",-1);
                        baselineWorth=result.isNull("baselineWorth")?null:result.optString("baselineWorth");
                        allowTime(300000);
                    }
                    if((diagnostic || accountCheck) && (state.equals("confirmed") || state.equals("connected"))){
                        connected=true;finish("החשבון מחובר",false);return;
                    }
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
                        WalletDays.record(prefs(app),count,localWorth,result.optInt("streak",-1));
                        long now=SystemClock.elapsedRealtime();
                        if(count!=balance)stableSince=now;
                        else if(localWorth==null)localWorth=worth;
                        if(localWorth==null && count==prefs(app).getInt("balance",-1))localWorth=prefs(app).getString("worth",null);
                        balance=count;worth=localWorth;
                        connected=true;
                        if(forecastDeadline==0)forecastDeadline=now+12000;
                        boolean waitingForForecast=(forecast[1]<0 || forecast[2]<0 || (!DailyTime.open(started) && forecast[3]<0)) && now<forecastDeadline;
                        if(claimed || claimSeen){
                            if(reward<0 && pressed && expected>0)reward=expected;
                            if(!claimSeen && probe && Actions.done(app) && !prefs(app).getBoolean("walletPending",false) && waitingForForecast){
                                handler.postDelayed(this::check,600);
                                return;
                            }
                            if(!claimSeen){confirmAndRefresh();return;}
                            if((!pressed && Actions.done(app) && firstConfirmedBalance<0 && balance>=0 && worth!=null
                                || walletUpdated(firstConfirmedBalance,baselineWorth,balance,worth)) && !waitingForForecast && now-stableSince>=2000){
                                pendingWallet=false;
                                finishConfirmed();
                            }else handler.postDelayed(this::check,1200);
                        }
                        else if(pressed){handler.postDelayed(this::check,1200);return;}
                        else if(waitingForForecast){handler.postDelayed(this::check,600);return;}
                        else if(balance<0 && probe)openWallet();else finish("החשבון מחובר",false);
                        return;
                    }
                }catch(org.json.JSONException ignored){}
            }
            if ("\"auth\"".equals(value)) { pageSeen=true;finish(AUTH, false); return; }
            handler.postDelayed(this::check, 1200);
        });
    }
    void confirmAndRefresh(){
        if(!DailyTime.confirmedToday(started,System.currentTimeMillis())){
            finish("יום האיסוף התחלף במהלך הבדיקה",false);return;
        }
        claimSeen=true;connected=true;showProgress();
        if(!checkInFinished && !checkInPressed && !checkInLast.contains("הושלמה")){
            checkInFinished=false;
            checkInDeadline=0;
        }
        SharedPreferences.Editor saved=prefs(app).edit();
        if(!Actions.done(app))saved.putLong("confirmedAt",System.currentTimeMillis()).putInt("reward",reward);
        else if(reward>=0)saved.putInt("reward",reward);
        if(balance<0 && liveCount>=0){
            balance=liveCount;
            worth=prefs(app).getString("worth",null);
        }
        if(!pressed && Actions.done(app) && checkInFinished && sponsoredFinished && balance<0){
            saved.apply();
            pendingWallet=true;
            trace("אין יתרה בתום המשימות · מסיים בלי להפעיל סבב המתנה נוסף");
            finishConfirmed();
            return;
        }
        if(!pressed && Actions.done(app) && !prefs(app).getBoolean("walletPending",false) && balance>=0 && checkInFinished){
            pendingWallet=false;
            saved.apply();
            finishConfirmed();
            return;
        }
        if(!pressed && DailyTime.confirmedToday(prefs(app).getLong("confirmedAt",0),started) && prefs(app).getBoolean("walletPending",false)){
            firstConfirmedBalance=prefs(app).getInt("pendingBaseline",-1);
            baselineWorth=prefs(app).getString("pendingWorth",null);
        }
        pendingWallet=!walletUpdated(firstConfirmedBalance,baselineWorth,balance,worth);
        waitForCredit=SystemClock.elapsedRealtime()+30000;
        saved.putBoolean("walletPending",pendingWallet).putInt("pendingBaseline",firstConfirmedBalance).putString("pendingWorth",baselineWorth).apply();
        Actions.refresh(app);
        if(pressed){
            long at=prefs(app).getLong("confirmedAt",System.currentTimeMillis());
            if(pendingWallet)prefs(app).edit().putLong("collectionNoticeAt",at).apply();
            if(!pendingWallet && reward>0 && firstConfirmedBalance>=0 && balance>firstConfirmedBalance)
                Actions.collectionNotice(app,reward,at,collectionDetails());
        }
        allowTime(sponsoredFinished?60000:300000);
        forecastDeadline=SystemClock.elapsedRealtime()+12000;
        handler.postDelayed(this::check,1000);
    }
    static boolean walletUpdated(int before,String previousWorth,int after,String currentWorth){
        return after>=0 && (before<0 || after>before);
    }
    void openWallet(){
        if(claimSeen){finishConfirmed();return;}
        if(readingWallet || web==null)return;
        readingWallet=true;
        scanInfo="עמוד ארנק חלופי";previewAllowed=false;pageLines="";
        handler.removeCallbacksAndMessages(null);
        lastScan="";
        recoverySteps.loading(SystemClock.elapsedRealtime());
        prefs(app).edit().putLong("walletAttempt",System.currentTimeMillis()).apply();
        web.getSettings().setUseWideViewPort(true);
        web.getSettings().setLoadWithOverviewMode(true);
        web.layout(0,0,1080,1200);
        web.loadUrl("https://www.aliexpress.com/p/coin-pc-index/index.html");
        handler.postDelayed(this::checkWallet,650);
        handler.postDelayed(this::walletLimit,PageRecovery.LOAD_GRACE_MS);
    }
    void walletLimit(){
        if(web==null || !readingWallet)return;
        long left=recoverySteps.remaining(SystemClock.elapsedRealtime());
        if(left>0)handler.postDelayed(this::walletLimit,left);
        else endWallet();
    }
    void checkWallet(){
        if(web==null || !readingWallet)return;
        if(recoverySteps.remaining(SystemClock.elapsedRealtime())==0){endWallet();return;}
        scans++;
        WebView page=web;
        int ticket=recoverySteps.begin();
        trace("ניסיון "+scans+" · קורא יתרה בעמוד החלופי · טעינה "+page.getProgress()+"%");
        Runnable timeout=()->{
            if(web!=page || !readingWallet || !recoverySteps.take(ticket))return;
            trace("הארנק החלופי לא ענה במשך 10 שניות · מנסה שוב");
            handler.post(this::checkWallet);
        };
        handler.postDelayed(timeout,10000);
        try{
            page.evaluateJavascript(inspectScript,value->{
                if(web!=page || !readingWallet || !recoverySteps.take(ticket))return;
                handler.removeCallbacks(timeout);
                try{
                    org.json.JSONObject read=new org.json.JSONObject(value==null?"":value);
                    recoverySteps.observe(SystemClock.elapsedRealtime(),page.getProgress(),read.optInt("frames",-1));
                    scanInfo="ארנק חלופי · "+page.getProgress()+"% · "+read.optInt("chars")+" תווים · "+read.optInt("frames")+" מסגרות";
                    pageLines=read.optString("lines","");
                    if(read.optBoolean("walletError"))report("שגיאה בפענוח הארנק החלופי");
                    org.json.JSONObject result=read.optJSONObject("wallet");
                    if(result!=null && result.optInt("balance",-1)>=0){
                        publishWalletSnapshot(result);
                        balance=liveCount;connected=true;pageSeen=true;
                        worth=result.isNull("worth")?null:result.optString("worth");
                        if(worth!=null){endWallet();return;}
                    }
                }catch(org.json.JSONException ignored){report("תשובה לא תקינה מהארנק החלופי");}
                handler.postDelayed(this::checkWallet,1000);
            });
        }catch(RuntimeException e){
            handler.removeCallbacks(timeout);
            if(recoverySteps.take(ticket)){
                report("שגיאת הפעלת סקריפט בארנק החלופי");
                handler.postDelayed(this::checkWallet,1000);
            }
        }
    }
    void endWallet(){
        if(web==null || !readingWallet)return;
        if(walletFallback){
            if(balance>=0 && worth==null && balance==prefs(app).getInt("balance",-1))
                worth=prefs(app).getString("worth",null);
            if(balance>=0)connected=true;
            finish(balance>=0?"היתרה עודכנה · הבונוסים לא נבדקו":"לא התקבלה יתרה משני העמודים",false);
        }else if(claimSeen)finishConfirmed();else finish("החשבון מחובר",false);
    }
    void finishConfirmed(){
        finish(pressed?(reward>=0?"נאספו "+reward+" מטבעות":"האיסוף היומי אושר"):"המטבעות כבר נאספו היום",true);
    }
    String collectionDetails(){
        StringBuilder details=new StringBuilder();
        if(balance>=0 && !pendingWallet){
            details.append("יתרה: ").append(balance).append(" מטבעות");
            if(worth!=null)details.append(" · ").append(worth);
            details.append(String.format(Locale.US," · $%d.%02d",balance/100,balance%100));
        }else details.append("ממתין לעדכון היתרה");
        if(streak>=0)details.append("\nרצף איסוף: ").append(streak).append(" ימים");
        if(forecast[1]>=0)details.append("\nצפויים מחר: ").append(forecast[1]).append(" מטבעות");
        return details.toString();
    }
    void finish(String status, boolean verified) {
        if (current != this) return;
        // A bonus redirect can briefly show a sign-in prompt. Only re-read the
        // session here, never replay a submitted claim or a product action.
        if(AUTH.equals(status) && !confirmingLogout && web!=null){
            confirmingLogout=true;
            trace("האתר ביקש התחברות במהלך הבדיקה · מאמת שוב לפני שינוי מצב החשבון");
            handler.postDelayed(()->{
                if(current!=this || web==null)return;
                if(!allowed(web.getUrl())){finish("לא התקבל אישור חיבור",false);return;}
                evaluateStep(web,readOnlyScript+"8)",true,value->{
                    if("\"auth\"".equals(value)){finish(AUTH,false);return;}
                    if("\"verify\"".equals(value)){recovery=web.getUrl();finish(VERIFY,false);return;}
                    if("\"connected\"".equals(value)){connected=true;accountOnline(app);}
                    finish(connected?"החשבון מחובר · בדיקת המשימה לא הושלמה":"לא התקבל אישור חיבור",false);
                });
            },3500);
            return;
        }
        closeSponsoredWindow();
        if(diagnostic){
            SharedPreferences p=prefs(app);
            SharedPreferences.Editor e=p.edit();
            String plan=LocalDates.stamp(testDue);
            History.add(p,e,started,source,status,-1,-1,-1,false,null,"תוכנן ל־"+plan+"\n"+diagnosis());
            e.apply();endProgress();current=null;
            boolean login=AUTH.equals(status) || VERIFY.equals(status);
            String problem=login?status:retryableConnectionFailure?"החיבור לאתר נכשל":null;
            if(problem==null && !connected && p.getBoolean("offlineAlert",true))problem=OfflineRetry.reason(app);
            Actions.connection(app,connected,problem,login);
            handler.removeCallbacksAndMessages(null);
            if(web!=null){web.stopLoading();web.destroy();web=null;}
            Actions.refresh(app);completion.run();return;
        }
        if(!DailyTime.confirmedToday(started,System.currentTimeMillis())){claimSeen=false;verified=false;status="יום האיסוף התחלף במהלך הבדיקה";}
        String offline=(!verified && !claimSeen && !AUTH.equals(status) && !VERIFY.equals(status))?OfflineRetry.reason(app):null;
        if(offline!=null){
            status=offline;retryableConnectionFailure=false;
            OfflineRetry.record(app,probe,offline);
        }else if(AUTH.equals(status)){
            OfflineRetry.clear(app);prefs(app).edit().remove("offlineReason").apply();
        }else if(verified || connected){
            if(verified || prefs(app).getBoolean("offlineProbe",false))OfflineRetry.clear(app);
            prefs(app).edit().remove("offlineReason").apply();
        }
        if(claimSeen && !verified){refreshFailure=status;finishConfirmed();return;}
        boolean walletOnlyUpdate=!verified && connected && Actions.done(app)
                && prefs(app).getBoolean("walletPending",false)
                && walletUpdated(prefs(app).getInt("pendingBaseline",-1),prefs(app).getString("pendingWorth",null),balance,worth);
        if(pendingWallet || (!verified && !walletOnlyUpdate && prefs(app).getBoolean("walletPending",false))){balance=-1;worth=null;}
        long now=System.currentTimeMillis();
        SharedPreferences.Editor edit=prefs(app).edit();
        if(verified && (!pendingWallet || prefs(app).getBoolean("walletPending",false)))edit.putBoolean("walletPending",pendingWallet);
        if(walletOnlyUpdate)edit.putBoolean("walletPending",false);
        if(verified && (journal.failed>0 || journal.delayed>0 || (journal.checked && !journal.daily)))
            status+=" · חלק מהבונוסים לא אומתו";
        if(verified || connected || AUTH.equals(status) || VERIFY.equals(status))edit.remove("loadFailureAt");
        else if(offline==null && !pageSeen)edit.putLong("loadFailureAt",now);
        if(verified || (probe && connected && Actions.done(app)))edit.remove("unconfirmedAt");
        else if(!probe && pageSeen && offline==null && !AUTH.equals(status) && !VERIFY.equals(status))
            edit.putLong("unconfirmedAt",now);
        edit.putLong("checkedAt",now).putString("checkResult",status);
        if(Schedule.BOOT_SOURCE.equals(source) || "תזמון ברקע".equals(source) || "השלמת תזמון שפוספס".equals(source) || "ניסיון חוזר לאחר חוסר רשת".equals(source))edit.putLong("scheduledAt",now).putString("scheduledResult",status);
        String account=VERIFY.equals(status)||VERIFY.equals(refreshFailure)?"verify":AUTH.equals(status)||AUTH.equals(refreshFailure)?"out":verified||connected?"in":"unknown";
        boolean signedOut=account.equals("out");
        String report=signedOut && verified?status+" · "+AUTH:status;
        if(!verified && connected && status.equals("החשבון מחובר") &&
                (journal.failed>0 || journal.delayed>0 || journal.checked && !journal.daily)){
            report+=" · חלק מהבונוסים לא אומתו";
            edit.putString("checkResult",report);
        }
        if(signedOut){
            LedgerSync.forget(app);
            edit.putString("checkResult",report);
            if(Schedule.BOOT_SOURCE.equals(source) || source.equals("תזמון ברקע") || source.equals("השלמת תזמון שפוספס") || source.equals("ניסיון חוזר לאחר חוסר רשת"))edit.putString("scheduledResult",report);
        }
        String connection=account.equals("in")?"החיבור אומת":account.equals("out")?"נדרשת התחברות":account.equals("verify")?"נדרש אימות":"לא התקבל אישור חיבור";
        String collection=verified?status:probe && Actions.done(app)?"רענון בלבד · האיסוף היומי כבר אושר":probe?"רענון נתונים בלבד":pressed?"נשלחה בקשת איסוף, טרם התקבל אישור":"האיסוף לא אושר";
        String funds=balance>=0?balance+" מטבעות · "+String.format(java.util.Locale.US,"$%d.%02d",balance/100,balance%100)
            +(worth!=null?" · "+worth:" · השווי המקומי לא התקבל"):"טרם התקבלה יתרה עדכנית";
        edit.putString("briefDetails",brief()).putString("checkDetails",diagnosis()+"\n"+journal.summary()+journal.errors()+"\nחיבור: "+connection+"\nאיסוף: "+collection+"\nארנק: "+funds
            +checkInLog+(refreshFailure!=null?"\nרענון: "+refreshFailure:!verified && !status.equals("החשבון מחובר")?"\nתוצאה: "+status:""));
        boolean error=!verified && !(walletFallback && balance>=0) && !status.equals("החשבון מחובר") && !VERIFY.equals(status) && !AUTH.equals(status);
        boolean continueClaim=resumeAfterLogin && account.equals("in") && !error && !verified && DailyTime.open(now)
            && !Actions.done(app) && DailyTime.confirmedToday(prefs(app).getLong("resumeClaimAt",0),now);
        if(!probe && signedOut && !verified)edit.putLong("resumeClaimAt",started);
        if(verified || continueClaim)edit.remove("resumeClaimAt");
        if(!account.equals("unknown"))edit.putString("account",account).putLong("accountAt",now);
        edit.putBoolean("probeError",probe && error).putString("error",error?status:"");
        if(!probe) edit.putString("status",status).putLong("last",now);
        if(!account.equals("verify")) recovery=null;
        int previousWallet=prefs(app).getInt("balance",-1);
        if(balance>=0){
            if(worth!=null)edit.putString("worth",worth);
            else if(balance!=previousWallet)edit.remove("worth");
            else if(balance!=prefs(app).getInt("balance",-1))edit.remove("worth");
            if(!signedOut && DailyTime.confirmedToday(started,now))WalletDays.settle(prefs(app),edit,balance,now);
            edit.putInt("balance",balance).putLong("balanceAt",now);
        }
        if(streak>=0) edit.putInt("streak",streak).putLong("streakAt",now);
        if(verified){
            if(reward>=0 || !Actions.done(app))edit.putInt("reward",reward);
            if(!Actions.done(app))edit.putLong("confirmedAt",now);
        }
        int day=DailyTime.dayNumber(started);
        for(int i=0;i<forecast.length;i++)if(forecast[i]>=0){
            int date=day+i;
            if(i<3)edit.putInt("forecastDate"+(date%3),date).putInt("forecastCoins"+(date%3),forecast[i]);
            else edit.putInt("extraForecastDate",date).putInt("extraForecastCoins",forecast[i]);
        }
        if(journal.failed==0 && journal.delayed==0 && (sponsoredRound>0 || checkInCredited))edit.remove("bonusFailedAt");
        else if(bonusAttempted || checkInPressed)edit.putLong("bonusFailedAt",now);
        History.add(prefs(app),edit,started,source,report,pressed?reward:-1,balance,streak,verified,worth,diagnosis()+"\n"+journal.summary()+(signedOut?"\n"+AUTH:""));

        if(verified || connected)edit.putBoolean("walletMissing",balance<0);
        endProgress();
        current=null;
        edit.apply();
        handler.removeCallbacksAndMessages(null);
        if (web != null) { web.stopLoading(); web.destroy(); web = null; }
        current = null;
        long noticeAt=prefs(app).getLong("collectionNoticeAt",0);
        if((verified || walletOnlyUpdate) && !pendingWallet && DailyTime.confirmedToday(noticeAt,now))
            prefs(app).edit().remove("collectionNoticeAt").apply();
        if(!pendingWallet && !signedOut && !account.equals("verify"))
            Actions.changed(app,previousWallet,balance,worth);
        boolean loginIssue=signedOut || account.equals("verify");
        String issue=loginIssue?(signedOut?AUTH:VERIFY):retryableConnectionFailure?"החיבור לאתר נכשל":null;
        if(offline==null)Actions.connection(app,account.equals("in"),issue,loginIssue);
        Actions.refresh(app);
        if(continueClaim){
            Collector claim=new Collector(app,completion);
            claim.source="המשך איסוף לאחר התחברות";claim.start();return;
        }
        completion.run();
        if (verified) {
            app.getSystemService(android.app.job.JobScheduler.class).cancel(DailyJob.ID);
            Schedule.arm(app,true);
        }
    }
}
