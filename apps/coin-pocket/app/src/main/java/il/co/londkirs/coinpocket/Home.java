package il.co.londkirs.coinpocket;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.view.*;
import android.webkit.*;
import android.widget.*;

public class Home extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener {
    DesignSystem design;
    int gold;
    boolean night;
    int ink,paper,surface,muted,edge,accent;

    void palette(){
        boolean systemNight=(getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES;
        night=prefs().getBoolean("nightMode",systemNight);
        setTheme(night?R.style.CoinNight:R.style.CoinDay);
        design=new DesignSystem(this);
        ink=design.color(R.attr.coinInk);
        paper=design.color(R.attr.coinPaper);
        surface=design.color(R.attr.coinSurface);
        muted=design.color(R.attr.coinMuted);
        edge=design.color(R.attr.coinEdge);
        accent=design.color(R.attr.coinAccent);
        gold=design.color(R.attr.coinGold);
        getWindow().setStatusBarColor(paper);
        getWindow().setNavigationBarColor(night?paper:0xff661122);
        View decor=getWindow().getDecorView();
        int flags=decor.getSystemUiVisibility();
        decor.setSystemUiVisibility(night?flags & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR:flags | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
    }
    LinearLayout column;
    TextView next, scheduledSummary, retrySummary, walletTime;
    final TextView[] changes=new TextView[4];
    final String[] walletNames={"מטבעות","שקלים","דולרים","ימי רצף"};
    Button accountChip;
    Button permission;
    Switch exactSetting, networkSetting, notices, offlineAlerts, validation;
    enum Screen { HOME, SETTINGS, HISTORY, SITE, GUIDE }
    Screen screen=Screen.HOME;
    final java.util.Map<String,Integer> scrollPositions=new java.util.HashMap<>();
    ScrollView activeScroll;
    String activeScrollKey;
    TextView siteHost;
    ProgressBar siteProgress;
    ImageButton siteExpand;
    View siteNav,siteDivider;
    boolean expandedSite,barHidden;
    LinearLayout siteHeader;
    android.animation.ValueAnimator barMotion;
    int scrollTravel;
    float gestureX,gestureY;
    void rememberScroll(){
        if(activeScroll!=null && activeScrollKey!=null && activeScroll.isAttachedToWindow())
            scrollPositions.put(activeScrollKey,activeScroll.getScrollY());
    }
    boolean heldFive;
    void enter(Screen destination){
        stopMotion();
        keyTimer.removeCallbacks(longFive);
        heldFive=false;
        rememberScroll();
        if(destination==Screen.SITE)activeScroll=null;
        screen=destination;
        if(destination!=Screen.GUIDE)guideStep=-1;
        if(destination!=Screen.SITE)guideLogin=false;
        if(destination!=Screen.GUIDE)java.util.Arrays.fill(grants,null);
    }
    Button battery;
    final Runnable rollover=new Runnable(){public void run(){
        if(isFinishing() || isDestroyed())return;
        refresh();
        if(DailyTime.open(System.currentTimeMillis()) && guideStep<0 && login==null && prefs().getBoolean("onOpen",true) && !Actions.done(Home.this) && Collector.current==null)Home.this.run(false,"תחילת יום איסוף");
        armRollover();
    }};
    void armRollover(){long now=System.currentTimeMillis();keyTimer.removeCallbacks(rollover);java.util.Calendar midnight=java.util.Calendar.getInstance();midnight.add(java.util.Calendar.DATE,1);midnight.set(java.util.Calendar.HOUR_OF_DAY,0);midnight.set(java.util.Calendar.MINUTE,0);midnight.set(java.util.Calendar.SECOND,0);midnight.set(java.util.Calendar.MILLISECOND,0);keyTimer.postDelayed(rollover,Math.min(midnight.getTimeInMillis(),DailyTime.nextBoundary(now))-now+100);}
    final TextView[] metrics=new TextView[4],dayValues=new TextView[3],dayLabels=new TextView[3];

    final LinearLayout[] forecastCells=new LinearLayout[3];
    final boolean[] forecastRefreshable=new boolean[3];
    final android.os.Handler keyTimer=new android.os.Handler(android.os.Looper.getMainLooper());
    final Runnable longFive=()->{heldFive=true;manualAction("לחיצה ארוכה על 5");};
    Button noticePermission;
    boolean processingNotice;
    int guideStep=-1;
    boolean replayGuide;
    final Runnable checkAfterSite=new Runnable(){
        public void run(){
            if(isFinishing() || isDestroyed() || login!=null)return;
            if(Collector.current!=null){keyTimer.postDelayed(this,350);return;}
            runConnectionCheck();
        }
    };
    void runConnectionCheck(){
        Collector check=Collector.inspect(this,()->{if(!isDestroyed())refresh();});
        check.accountCheck=true;check.resumeAfterLogin=true;
        check.source="בדיקת חשבון לאחר התחברות";check.start();
        refresh();
    }
    static final int INTRO=0,PERMISSIONS=1,SHORTCUTS=2,TIMING=3,SIGN_IN=4;
    static final int[] GUIDE_ART={2,3,4,1,0};
    static final String[][] GUIDE={
        {"איסוף, ארנק ובונוסים","במסך האיסוף אפשר לאסוף מטבעות בכל יום. אחרי האיסוף נבדקים גם הבונוסים. לחצו על ״בונוסים״ כדי לראות כמה מומשו. בארנק תראו את השינוי מאז 10:00 ובהיסטוריה את פירוט התנועות."},
        {"הרשאות ובדיקות רקע","אפשר לאסוף ידנית גם בלי לתת את כל ההרשאות. לחצו על הרשאה כדי לאשר אותה באנדרואיד, ואז חזרו לכאן."},
        {"גישה מהירה","בחרו וידג׳ט, קיצור דרך או אריח. לחצו לחיצה ארוכה על סמל האפליקציה לאיסוף, רענון כולל בונוסים, טעינת היסטוריה או פתיחת האתר. במכשיר עם מקשים, 2 ו־8 מזיזים את הסימון ו־5 בוחר. במסך האיסוף לחיצה ארוכה על 5 מפעילה איסוף."},
        {"מתי לאסוף?","ב־10:00 מתחיל יום איסוף חדש באתר. גללו את השעות והדקות לבחירת שעת האיסוף. הבחירה נשמרת מיד."},
        {"התחברות ל־AliExpress","זה השלב האחרון. פתחו את האתר, התחברו לחשבון והשלימו אימות אם נדרש. לחצו על ✓ בסרגל האתר כדי לסיים את המדריך."}
    };
    boolean guideLogin;
    void showGallery(){new ShortcutGallery(this).show();}
    void changeTheme(){
        prefs().edit().putBoolean("nightMode",!night).apply();
        palette();Actions.refresh(this);
        switch(screen){
            case GUIDE: guide(guideStep,replayGuide);break;
            case SITE:
                boolean wide=expandedSite;
                parkSite();openLogin();
                if(wide)expandSite(true);
                break;
            case SETTINGS: preferences();break;
            case HISTORY: history();break;
            default: dashboard();
        }
    }
    void themeButton(LinearLayout row,boolean browser){
        ImageButton toggle=browserAction(row,night?R.drawable.ui_day:R.drawable.ui_night,
            night?"מעבר למצב יום":"מעבר למצב לילה",this::changeTheme);
        if(!browser){
            toggle.setLayoutParams(new LinearLayout.LayoutParams(dp(44),dp(44)));
            toggle.setBackground(design.selectable(0,dp(22)));
        }
    }
    boolean requestNotice(){
        if(android.os.Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},77);
            return true;
        }
        return false;
    }
    private static final String QUICK="il.co.londkirs.coinpocket.quick.";
    private boolean quickEntry(Intent intent){
        String action=intent.getAction();
        return action!=null && action.startsWith(QUICK);
    }
    void handleEntry(Intent intent){
        if(quickEntry(intent)){
            processingNotice=true;
            String command=intent.getAction().substring(QUICK.length());
            if((intent.getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)!=0)return;
            switch(command){
                case "site": openLogin();break;
                case "history":
                    LedgerSync service=LedgerService.active;
                    boolean running=service!=null && service.running;
                    historySection=running?service.section+1:1;
                    history();
                    if(!running)refreshSiteHistory();
                    break;
                case "refresh": dashboard();refreshWallet();break;
                case "collect":
                    dashboard();
                    if(Collector.current!=null){showCheckDetails();break;}
                    if(Actions.done(this)){Toast.makeText(this,"האיסוף היומי כבר אושר",Toast.LENGTH_SHORT).show();break;}
                    Collector daily=new Collector(this,()->{if(!isDestroyed())refresh();});
                    daily.dailyOnly=true;
                    daily.source="איסוף עכשיו";
                    daily.start();refresh();break;
            }
            return;
        }
        String action=intent.getAction();
        processingNotice="coins.ATTEMPT".equals(action)||"coins.RECOVER".equals(action)||"coins.STATUS".equals(action);
        if(LedgerService.OPEN.equals(action)){
            processingNotice=true;
            int index=LedgerService.active!=null?LedgerService.active.section:intent.getIntExtra("section",0);
            historySection=Math.max(0,Math.min(3,index))+1;
            history();return;
        }
        if("coins.WALLET".equals(action)){processingNotice=true;dashboard();}
        if("coins.RECOVER".equals(action)&&login==null)openAccount();
        if("coins.ATTEMPT".equals(action)){dashboard();if(Collector.current!=null)showCheckDetails();}
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);handleEntry(i);}
    @Override protected void onStart(){
        super.onStart();
        boolean autoStartPending=guideStep<0 && !processingNotice && login==null && prefs().getBoolean("onOpen",true) && DailyTime.open(System.currentTimeMillis()) && !Actions.done(this) && Collector.current==null;
        boolean catchUp=guideStep<0 && login==null && !processingNotice && Schedule.catchUp(this);
        if(autoStartPending && !catchUp)run(false,"פתיחת האפליקציה");

        processingNotice=false;
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);Actions.refresh(this);refresh();
    }

    SeekBar retryHours;
    SeekBar offlineHoursBar;
    SharedPreferences prefs(){return Collector.prefs(this);}
    Button auto, collect;
    LinearLayout hero;
    TextView heroStatus,heroValue,heroUnit,heroDetail,bonusAvailable,bonusCollected;
    ProgressBar collectSpinner;
    ImageView collectionPullArrow;
    Button stopCollection,stopHistory;
    ImageView pendingWarning;

    final Runnable liveTick=new Runnable(){public void run(){
        if(isFinishing() || isDestroyed())return;
        if(screen==Screen.HOME && (Collector.current!=null || !DailyTime.open(System.currentTimeMillis())))refresh();
        if(screen==Screen.HISTORY && LedgerService.active!=null && LedgerService.active.running)updateLedgerStatus();
        keyTimer.postDelayed(this,1000);
    }};
    WebView login,parkedSite;
    ImageButton browserBack,browserForward;
    void parkSite(){
        if(login==null)return;
        login.setOnScrollChangeListener(null);login.setOnTouchListener(null);
        setBarHidden(false,false);
        // The retained WebView owns its scroll state. Do not replay stale pixel offsets.
        ((ViewGroup)login.getParent()).removeView(login);login.onPause();
        parkedSite=login;login=null;CookieManager.getInstance().flush();
    }
    void displayTab(View content,int selected){
        LinearLayout shell=new LinearLayout(this);frame(shell);
        content.setFitsSystemWindows(false);shell.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        View divider=new View(this);divider.setBackgroundColor(edge);
        shell.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));
        LinearLayout nav=new LinearLayout(this);nav.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        nav.setBackgroundColor(surface);shell.addView(nav,new LinearLayout.LayoutParams(-1,-2));
        String[] titles={"איסוף","אתר","היסטוריה","הגדרות"};
        int[] icons={R.drawable.line_bag,R.drawable.line_globe,R.drawable.line_scroll,R.drawable.line_gear};
        nav.setPadding(dp(4),dp(3),dp(4),dp(3));
        Runnable[] pages={this::dashboard,this::openLogin,this::history,this::preferences};
        for(int i=0;i<titles.length;i++){
            boolean active=i==selected;
            Button tab=new Button(this);
            tab.setTag("nav"+i);tab.setText(titles[i]);
            tab.setCompoundDrawables(null,icon(icons[i],active?accent:ink,21),null,null);tab.setContentDescription(titles[i]);tab.setAllCaps(false);tab.setTextSize(14);
            tab.setCompoundDrawablePadding(design.px(R.dimen.space_4));
            tab.setTypeface(design.font,active?Typeface.BOLD:Typeface.NORMAL);
            tab.setTextColor(active?accent:ink);tab.setSelected(active);
            tab.setGravity(Gravity.CENTER);tab.setMinWidth(0);tab.setMinimumWidth(0);
            tab.setMinHeight(dp(48));tab.setPadding(dp(2),dp(6),dp(2),dp(6));
            tab.setStateListAnimator(null);tab.setElevation(0);tab.setBackgroundTintList(null);
            int fill=active?design.color(R.attr.coinRaised):surface;
            tab.setBackground(rowBackground(fill));
            Runnable page=pages[i];tab.setOnClickListener(v->{if(!v.isSelected())page.run();});
            nav.addView(tab,new LinearLayout.LayoutParams(0,-2,1));
        }
        if(selected==1){
            siteNav=nav;siteDivider=divider;
            if(android.os.Build.VERSION.SDK_INT>=30){
                shell.setFitsSystemWindows(false);
                shell.setOnApplyWindowInsetsListener((v,insets)->{
                    android.graphics.Insets safe=insets.getInsets(WindowInsets.Type.systemBars()|
                        WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                    v.setPadding(safe.left,safe.top,safe.right,safe.bottom);
                    return WindowInsets.CONSUMED;
                });
            }
        }
        setContentView(shell);
    }
    void browserButtons(){
        if(login==null)return;
        displaySiteHost(login.getUrl());
        browserBack.setEnabled(login.canGoBack());browserForward.setEnabled(login.canGoForward());
    }
    int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    public void onCreate(Bundle state) {
        super.onCreate(state);palette();History.restoreConfirmation(prefs());Schedule.arm(this,false);
        dashboard();
        if(state!=null && quickEntry(getIntent()))processingNotice=true;
        else handleEntry(getIntent());
        if(login==null && !processingNotice){
            if(state!=null && state.getInt("slide",-1)>=0)guide(state.getInt("slide"),state.getBoolean("replay"));
            else if(!prefs().getBoolean("guideSeen",false))guide(0,false);
            else askFirstNotice();
        }
    }
    void askFirstNotice(){
        if(!prefs().getBoolean("noticeAsked",false)){
            prefs().edit().putBoolean("noticeAsked",true).apply();requestNotice();
        }
    }
    @Override public void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);state.putInt("slide",guideStep);state.putBoolean("replay",replayGuide);
    }
    @Override public void onDestroy(){closingSite=true;if(accountWindow!=null)accountWindow.dismiss();keyTimer.removeCallbacks(checkAfterSite);parkSite();if(parkedSite!=null)parkedSite.destroy();super.onDestroy();}
    public void onResume() { super.onResume();resumedForMotion=true;startMotion();keyTimer.removeCallbacks(liveTick);keyTimer.post(liveTick);armRollover(); prefs().registerOnSharedPreferenceChangeListener(this); Schedule.arm(this,false); Actions.refresh(this); if(screen==Screen.HISTORY)renderHistory();else refresh(); }
    public void onPause() { resumedForMotion=false;stopMotion();keyTimer.removeCallbacks(liveTick);keyTimer.removeCallbacks(rollover);keyTimer.removeCallbacks(longFive);heldFive=false; Collector.prefs(this).unregisterOnSharedPreferenceChangeListener(this); super.onPause(); }
    public void onSharedPreferenceChanged(SharedPreferences prefs,String key) {
        if(screen==Screen.HISTORY){
            if(historySection==0 && "history".equals(key) || historySection>0 &&
                (("ledgerRows"+(historySection-1)).equals(key) || ("ledgerCheckAt"+(historySection-1)).equals(key) || "ledgerRunning".equals(key)))renderHistory();
        }else refresh();
    }

    GradientDrawable shape(int color,int stroke) {
        return design.shape(color,stroke,design.px(R.dimen.tile_radius));
    }
    void frame(LinearLayout layout) {
        layout.setFitsSystemWindows(true);
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); layout.setOrientation(1);
        layout.setBackgroundColor(paper);
    }
    TextView label(LinearLayout parent,String text,int size,int color,boolean bold) {
        TextView t=new TextView(this); t.setText(text); t.setTextSize(size); t.setTextColor(color);
        t.setTypeface(design.font,bold?Typeface.BOLD:Typeface.NORMAL);
        t.setGravity(Gravity.START); parent.addView(t); return t;
    }
    Button action(LinearLayout parent,String title,String hint,boolean primary,Runnable click) {
        Button b=new Button(this); b.setText(title); b.setAllCaps(false); b.setTextSize(16);
        b.setTextColor(primary?0xffffffff:0xffffffff);
        b.setTypeface(Typeface.create(design.font,Typeface.BOLD));
        int from=primary?(night?0xff8e2846:accent):design.color(R.attr.coinSecondary);
        int to=primary?0xff87102b:(night?0xff403b40:0xff741e2c);
        StateListDrawable bg=new StateListDrawable();
        int[] states={android.R.attr.state_pressed,android.R.attr.state_focused,0};
        for(int state:states){
            GradientDrawable fill=new GradientDrawable(GradientDrawable.Orientation.RIGHT_LEFT,new int[]{
                state==android.R.attr.state_pressed?(primary?0xff790f23:0xff652235):from,to});
            fill.setCornerRadius(dp(12));
            fill.setStroke(dp(state==android.R.attr.state_focused?3:1),
                state==android.R.attr.state_focused?(primary?0xffffb9be:gold):(primary?0xffb74454:0xff9e636c));
            bg.addState(state==0?new int[]{}:new int[]{state},fill);
        }
        b.setStateListAnimator(null); b.setElevation(dp(primary?3:1));
        b.setPadding(dp(12),dp(8),dp(12),dp(8));
        b.setBackgroundTintList(null); b.setBackground(bg); b.setMinHeight(dp(48)); b.setOnClickListener(v->click.run());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.topMargin=dp(8);parent.addView(b,lp);
        if(!hint.isEmpty()){
            TextView help=label(parent,hint,13,muted,false);
            help.setPaddingRelative(dp(6),dp(3),dp(6),dp(4));
        }
        b.setTag(title);return b;
    }
    void pinWidget(Class<?> type){
        android.appwidget.AppWidgetManager manager=android.appwidget.AppWidgetManager.getInstance(this);
        if(android.os.Build.VERSION.SDK_INT>=26 && manager.isRequestPinAppWidgetSupported() &&
            manager.requestPinAppWidget(new ComponentName(this,type),null,null))return;
        Toast.makeText(this,"במסך הבית פתחו את רשימת הווידג׳טים ובחרו מטבעות אקספרס",Toast.LENGTH_LONG).show();
    }
    static final String NEWS="בדיקת חיבור חדשה מול האתר לפני איסוף ורענון. אפשר לפתוח חלון התחברות נפרד דרך כפתור החשבון ולבדוק שוב אחרי הכניסה.";
    final class RefreshScroll extends ScrollView {
        float anchorY,anchorX,pull;
        android.animation.ValueAnimator settle;
        final Drawable refreshArrow=icon(R.drawable.browser_refresh,accent,22);
        boolean pulling;
        final android.graphics.Paint indicator=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        RefreshScroll(){super(Home.this);}

        @Override public boolean dispatchTouchEvent(android.view.MotionEvent event){
            int action=event.getActionMasked();
            if(action==android.view.MotionEvent.ACTION_DOWN){
                if(settle!=null)settle.cancel();
                anchorY=event.getY();
                anchorX=event.getX();
                setPull(0);
                pulling=false;
            }else if(action==android.view.MotionEvent.ACTION_MOVE){
                if(canScrollVertically(-1)){
                    anchorY=event.getY();
                    anchorX=event.getX();
                }
                float distance=event.getY()-anchorY;
                if(!pulling && !canScrollVertically(-1)
                        && distance>dp(12) && distance>Math.abs(event.getX()-anchorX)){
                    android.view.MotionEvent cancel=android.view.MotionEvent.obtain(event);
                    cancel.setAction(android.view.MotionEvent.ACTION_CANCEL);
                    super.dispatchTouchEvent(cancel);
                    cancel.recycle();
                    pulling=true;
                }
                if(pulling){
                    float drag=Math.max(0,distance-dp(12));
                    setPull(dp(64)*drag/(dp(35)+drag));
                    return true;
                }
            }else if(pulling && (action==android.view.MotionEvent.ACTION_UP
                    || action==android.view.MotionEvent.ACTION_CANCEL)){
                boolean refresh=action==android.view.MotionEvent.ACTION_UP && pull>=dp(40);
                pulling=false;
                settle=android.animation.ValueAnimator.ofFloat(pull,0);
                settle.setDuration(180);
                settle.setInterpolator(new android.view.animation.DecelerateInterpolator());
                settle.addUpdateListener(animation->setPull((float)animation.getAnimatedValue()));
                settle.start();
                if(refresh){
                    performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
                    if(screen==Screen.HOME && Collector.current==null)refreshWallet();
                    else if(screen==Screen.HISTORY && historySection>0)refreshSiteHistory();
                }
                return true;
            }
            return super.dispatchTouchEvent(event);
        }

        void setPull(float distance){
            pull=distance;
            if(getChildCount()>0)getChildAt(0).setTranslationY(pull);
            if(screen==Screen.HOME && collectionPullArrow!=null && collectionPullArrow.isAttachedToWindow()){
                collectionPullArrow.setVisibility(pull>0 && Collector.current==null?View.VISIBLE:View.GONE);
                collectionPullArrow.setRotation(pull/dp(40)*285);
                collectionPullArrow.setAlpha(pull>=dp(40)?1f:0.65f);
            }
            invalidate();
        }

        @Override protected void dispatchDraw(android.graphics.Canvas canvas){
            super.dispatchDraw(canvas);
            if(screen!=Screen.HISTORY || !pulling || pull<=0 ||
                (LedgerService.active!=null && LedgerService.active.running))return;
            float x=getWidth()/2f,y=getScrollY()+pull-dp(18);
            boolean ready=pull>=dp(40);
            indicator.setColor(0x26000000);
            canvas.drawCircle(x,y+dp(2),dp(19),indicator);
            indicator.setColor(ready?accent:surface);
            canvas.drawCircle(x,y,dp(18),indicator);
            float rotation=pull/dp(40)*285;
            refreshArrow.setTint(ready?0xffffffff:accent);
            refreshArrow.setBounds((int)x-dp(11),(int)y-dp(11),(int)x+dp(11),(int)y+dp(11));
            canvas.save();
            canvas.rotate(rotation,x,y);
            refreshArrow.draw(canvas);
            canvas.restore();

        }
    }

    void page(String title) {

        rememberScroll();
        parkSite();
        ScrollView scroll=screen==Screen.GUIDE?new GuideScroll():(screen==Screen.HOME || screen==Screen.HISTORY && historySection>0)
            ?new RefreshScroll():new ScrollView(this);
        scroll.setFitsSystemWindows(true); scroll.setBackgroundColor(paper);
        column=new LinearLayout(this); frame(column); column.setPadding(dp(14),dp(12),dp(14),dp(24));
        scroll.addView(column);
        if(screen==Screen.HOME){
            LinearLayout root=new LinearLayout(this);
            frame(root);root.setFitsSystemWindows(true);scroll.setFitsSystemWindows(false);
            root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));displayTab(root,0);
        }else if(guideStep>=0)setContentView(scroll);else displayTab(scroll,screen==Screen.SETTINGS?3:2);
        pageHeading(column,title,screen==Screen.HOME);
        activeScroll=scroll;
        activeScrollKey=screen==Screen.HISTORY?"history-"+historySection:screen.name();
        int offset=screen!=Screen.GUIDE && scrollPositions.containsKey(activeScrollKey)?scrollPositions.get(activeScrollKey):0;
        scroll.post(()->{if(activeScroll==scroll)scroll.scrollTo(0,offset);});
    }

    void pageHeading(LinearLayout parent,String title,boolean showAccount){
        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        parent.addView(row);
        TextView heading=label(row,title,24,ink,true);
        heading.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        heading.setPadding(0,0,0,dp(3));
        if(showAccount){
            accountChip=new Button(this);stylePreference(accountChip);
            accountChip.setMinimumHeight(dp(48));accountChip.setMinHeight(dp(48));accountChip.setTextSize(13);
            accountChip.setMaxWidth(dp(getResources().getConfiguration().screenWidthDp*2/5));
            accountChip.setGravity(Gravity.CENTER);
            accountChip.setOnClickListener(v->accountDetails());row.addView(accountChip);
            // Equal-width sides keep the account status centered as its text changes.
            LinearLayout left=new LinearLayout(this);left.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);
            row.addView(left,new LinearLayout.LayoutParams(0,-2,1));
            themeButton(left,false);
        }else if(screen!=Screen.GUIDE)themeButton(row,false);
        if(screen==Screen.GUIDE){
            Button x=quiet(row,"×",0,this::exitGuide);x.setTextSize(23);
            x.setContentDescription("סגירת המדריך");x.setLayoutParams(new LinearLayout.LayoutParams(dp(44),dp(44)));
        }
    }
    LinearLayout panel(String name,boolean dark) {
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);
        int inset=design.px(R.dimen.space_16);
        box.setPadding(inset,inset,inset,inset);
        GradientDrawable bg=shape(dark?0xff521221:surface,0);
        bg.setStroke(dp(1),dark?0xff96414b:edge);
        if(dark){
            bg=new OrbitPanel(getResources().getDisplayMetrics().density,night);
            box.setPaddingRelative(dp(16),dp(16),dp(getResources().getConfiguration().screenWidthDp<280?49:78),dp(17));
        }
        bg.setCornerRadius(design.px(R.dimen.card_radius));
        box.setElevation(dp(dark?2:1));
        box.setBackground(bg);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(10);column.addView(box,lp);
        label(box,name,18,dark?0xffffd7da:muted,true);
        return box;
    }
    LinearLayout tile(LinearLayout parent){
        LinearLayout cell=new LinearLayout(this);cell.setOrientation(1);
        cell.setPadding(dp(7),dp(8),dp(7),dp(8));cell.setBackground(shape(design.color(R.attr.coinRaised),0));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(2),dp(5),dp(2),0);
        parent.addView(cell,lp);return cell;
    }
    Button shortcut(LinearLayout row,String title,Runnable click){
        Button b=action(row,title,"",false,click);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
        lp.setMargins(dp(2),dp(2),dp(2),0);b.setLayoutParams(lp);
        b.setPadding(dp(3),dp(3),dp(3),dp(3));b.setTextSize(14);b.setMinWidth(0);
        return b;
    }
    // Measure both cards at their actual widths before matching the taller one.
    class MatchedCards extends LinearLayout {
        MatchedCards(){super(Home.this);}
        @Override protected void onMeasure(int width,int height){
            for(int i=0;i<getChildCount();i++)getChildAt(i).getLayoutParams().height=LayoutParams.WRAP_CONTENT;
            super.onMeasure(width,height);
            int tallest=0;
            for(int i=0;i<getChildCount();i++)tallest=Math.max(tallest,getChildAt(i).getMeasuredHeight());
            for(int i=0;i<getChildCount();i++)getChildAt(i).getLayoutParams().height=tallest;
            super.onMeasure(width,height);
        }
    }
    TextView walletNumber(LinearLayout parent,int size,int min){
        TextView t=label(parent,"—",size,ink,true);
        t.setGravity(Gravity.CENTER);
        t.setTextDirection(View.TEXT_DIRECTION_LTR);
        t.setIncludeFontPadding(false);
        t.setMaxLines(1);
        if(android.os.Build.VERSION.SDK_INT>=26)t.setAutoSizeTextTypeUniformWithConfiguration(
            min,size,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        return t;
    }
    TextView walletBadge(int i){
        TextView t=new TextView(this);
        changes[i]=t;
        t.setTypeface(design.font,Typeface.BOLD);
        t.setTextSize(i==0?13:11);
        t.setTextDirection(View.TEXT_DIRECTION_LTR);
        t.setIncludeFontPadding(false);
        t.setMaxLines(1);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(5),dp(2),dp(5),dp(2));
        if(android.os.Build.VERSION.SDK_INT>=26)t.setAutoSizeTextTypeUniformWithConfiguration(
            8,i==0?13:11,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        return t;
    }
    ImageButton walletRefresh;
    ProgressBar walletSpinner;
    static final String WALLET_REFRESH="רענון הארנק והתחזית";
    void walletPanel(){
        boolean narrow=getResources().getConfiguration().screenWidthDp<340;
        LinearLayout box=panel("הארנק שלי",false);
        box.setPadding(dp(6),dp(1),dp(6),dp(10));
        TextView title=(TextView)box.getChildAt(0);
        box.removeView(title);
        LinearLayout header=new LinearLayout(this);
        header.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        box.addView(header);
        title.setTextColor(ink);
        title.setTextSize(narrow?15:17);
        title.setPadding(0,0,dp(6),0);
        header.addView(title,new LinearLayout.LayoutParams(-2,-2));
        walletTime=label(header,"",narrow?10:12,muted,false);
        walletTime.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);
        walletTime.setPadding(0,0,dp(4),0);
        walletTime.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        ImageButton refresh=walletRefresh=new ImageButton(this);
        refresh.setImageResource(R.drawable.browser_refresh);
        refresh.setColorFilter(accent);
        refresh.setBackground(design.selectable(surface,dp(24)));
        refresh.setContentDescription("רענון הארנק");
        refresh.setOnClickListener(v->refreshWallet());
        FrameLayout refreshSlot=new FrameLayout(this);
        header.addView(refreshSlot,new LinearLayout.LayoutParams(dp(48),dp(48)));
        refreshSlot.addView(refresh,new FrameLayout.LayoutParams(-1,-1));
        walletSpinner=new ProgressBar(this,null,android.R.attr.progressBarStyleSmall);
        walletSpinner.setIndeterminateTintList(ColorStateList.valueOf(accent));
        walletSpinner.setContentDescription("מרענן את הארנק");
        walletSpinner.setVisibility(View.GONE);
        refreshSlot.addView(walletSpinner,new FrameLayout.LayoutParams(dp(24),dp(24),Gravity.CENTER));

        LinearLayout main=new LinearLayout(this);
        main.setGravity(Gravity.CENTER);
        main.setBackground(design.selectable(surface,dp(18)));
        main.setOnClickListener(v->walletDetails(0));
        main.setFocusable(true);
        box.addView(main,new LinearLayout.LayoutParams(-1,-2));
        main.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout caption=new LinearLayout(this);
        caption.setOrientation(LinearLayout.VERTICAL);
        caption.setGravity(Gravity.LEFT);
        main.addView(caption,new LinearLayout.LayoutParams(-2,-2));
        caption.addView(walletBadge(0),new LinearLayout.LayoutParams(-2,-2));
        changes[0].setMaxWidth(dp(narrow?65:88));
        TextView unit=label(caption,walletNames[0],narrow?13:16,muted,true);
        unit.setPadding(dp(5),0,0,0);
        unit.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
        metrics[0]=walletNumber(main,narrow?36:44,16);
        metrics[0].setMaxWidth(Math.max(dp(64),dp(getResources().getConfiguration().screenWidthDp-(narrow?148:180))));
        metrics[0].setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
        int icon=dp(narrow?32:40);
        LinearLayout.LayoutParams stack=new LinearLayout.LayoutParams(icon,icon);
        stack.setMarginStart(dp(6));
        main.addView(new CoinStack(this),stack);
        main.setPadding(0,0,0,dp(6));

        divider(box,edge);
        LinearLayout row=new MatchedCards(){
            final android.graphics.Paint rule=new android.graphics.Paint();
            @Override protected void dispatchDraw(android.graphics.Canvas canvas){
                super.dispatchDraw(canvas);
                rule.setColor(edge);rule.setStrokeWidth(Math.max(1,dp(1)));
                for(int i=1;i<=2;i++){
                    float x=getWidth()*i/3f;
                    canvas.drawLine(x,dp(9),x,getHeight()-dp(3),rule);
                }
            }
        };
        int[] symbols={0,R.drawable.wallet_ils,R.drawable.wallet_usd,R.drawable.wallet_streak};
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.addView(row,new LinearLayout.LayoutParams(-1,-2));
        // Reserve half the badge above the surface so the corner stays inside the touch target.
        int half=Math.round(10*getResources().getDisplayMetrics().scaledDensity);
        for(int i=1;i<4;i++){
            final int index=i;
            FrameLayout frame=new FrameLayout(this);
            LinearLayout.LayoutParams slot=new LinearLayout.LayoutParams(0,-2,1);
            slot.setMargins(dp(2),0,dp(2),0);
            row.addView(frame,slot);
            frame.setFocusable(true);
            frame.setOnClickListener(v->walletDetails(index));
            LinearLayout cell=new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.setDuplicateParentStateEnabled(true);
            cell.setPadding(dp(2),half+dp(1),dp(2),dp(7));
            cell.setBackground(design.selectable(0,dp(10)));
            FrameLayout.LayoutParams face=new FrameLayout.LayoutParams(-1,-1);
            face.topMargin=half;
            frame.addView(cell,face);
            metrics[i]=walletNumber(cell,narrow?17:21,9);
            TextView name=label(cell,walletNames[i],narrow?12:13,muted,true);
            name.setGravity(Gravity.CENTER);
            name.setIncludeFontPadding(false);
            name.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
            name.setCompoundDrawablesRelative(icon(symbols[i],accent,narrow?15:17),null,null,null);
            name.setCompoundDrawablePadding(dp(4));
            FrameLayout.LayoutParams corner=new FrameLayout.LayoutParams(-2,2*half,Gravity.TOP|Gravity.RIGHT);
            corner.rightMargin=dp(5);
            frame.addView(walletBadge(i),corner);
        }
    }
    void updateWallet(SharedPreferences p){
        WalletDays.seed(p);
        long now=System.currentTimeMillis();
        int day=WalletChange.day(now);
        long[] current=WalletDays.read(p,day),previous=WalletDays.read(p,day-1);
        int coins=p.getInt("balance",-1);
        long[] cached={coins,WalletChange.agorot(p.getString("worth","")),coins,p.getInt("streak",-1)};
        for(int i=0;i<4;i++){
            long value=current[i];
            if(value<0 && (i!=1 || current[0]<0 || coins==current[0]))value=cached[i];
            metrics[i].setText(WalletChange.value(i,value));
            String change=WalletChange.delta(i,current[i],previous[i]);
            TextView badge=changes[i];
            badge.setVisibility(WalletChange.showBadge(current[i],previous[i])?View.VISIBLE:View.GONE);
            badge.setContentDescription(change.equals("—")?"אין נתונים להשוואה":"שינוי "+WalletChange.since(now)+" "+change);
            if(!change.equals(badge.getTag())){
                badge.setTag(change);
                boolean up=change.startsWith("+"),down=change.startsWith("−");
                int bg=up?(night?0xff193e33:0xffdef5e6):down?(night?0xff582431:0xffffe3e6):(night?0xff40393d:0xfff0eae6);
                badge.setBackground(design.shape(bg,0,dp(14)));
                badge.setTextColor(up?(night?0xffa1f3be:0xff11643a):down?(night?0xffffb0b7:0xffa01935):muted);
                badge.setText(change);
            }
        }
        long at=p.getLong("balanceAt",0);
        String time=at<=0?"טרם התקבלה יתרה":BonusJournal.day(at).equals(BonusJournal.day(now))?
            "עודכן ב־"+android.text.format.DateFormat.getTimeFormat(this).format(new java.util.Date(at)):"עדכון אחרון · "+stamp(at);
        walletTime.setText((p.getBoolean("walletPending",false)?"ממתין לעדכון יתרה\n":"")+WalletChange.since(now)+" · "+time);
    }
    void walletDetails(int index){
        long now=System.currentTimeMillis();
        int day=WalletChange.day(now);
        long today=WalletDays.read(prefs(),day)[index],yesterday=WalletDays.read(prefs(),day-1)[index];
        String info="סוף הסבב הקודם · \u200e"+WalletChange.value(index,yesterday)+"\nהסבב הנוכחי · \u200e"+WalletChange.value(index,today)+
            (WalletChange.showBadge(today,yesterday)?"\nשינוי "+WalletChange.since(now)+" · \u200e"+WalletChange.delta(index,today,yesterday):"")+"\n\n"+
            (today<0?"טרם התקבל נתון בסבב הנוכחי.":yesterday<0?"אין קריאה מהסבב הקודם להשוואה.":
            "השינוי מחושב לפי הקריאה האחרונה בכל סבב, מ־10:00 עד 10:00 למחרת לפי שעון המכשיר.");
        if(index==1)info+="\nהשווי בשקלים כפי שהוצג באתר.";
        if(index==2)info+="\nכל מטבע שווה סנט אחד.";
        detailDialog(walletNames[index],info,"היסטוריה",this::history,null,null);
    }
    TextView lastCheck, earnedBadge;
    LinearLayout strip(LinearLayout parent){
        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        parent.addView(row,new LinearLayout.LayoutParams(-1,-2));
        return row;
    }
    void stretch(View view){view.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));}
    LinearLayout stack(LinearLayout parent){
        LinearLayout group=new LinearLayout(this);
        group.setOrientation(LinearLayout.VERTICAL);
        parent.addView(group,new LinearLayout.LayoutParams(-1,-2));
        return group;
    }
    LinearLayout section(String title,int symbol){
        LinearLayout card=panel(title,false);
        card.setPadding(dp(10),dp(8),dp(10),dp(9));
        TextView heading=(TextView)card.getChildAt(0);
        heading.setTextColor(ink);
        heading.setCompoundDrawablesRelative(icon(symbol,accent,20),null,null,null);
        heading.setCompoundDrawablePadding(dp(6));
        return card;
    }
    TextView stat(LinearLayout row,String name,int symbol){
        LinearLayout group=stack(row);stretch(group);group.setGravity(Gravity.CENTER);
        group.setPadding(dp(2),dp(4),dp(2),dp(4));
        TextView caption=label(group,name,12,muted,false);
        caption.setGravity(Gravity.CENTER);
        if(getResources().getConfiguration().screenWidthDp>=330){
            caption.setCompoundDrawablesRelative(icon(symbol,accent,15),null,null,null);
            caption.setCompoundDrawablePadding(dp(4));
        }
        TextView value=label(group,"",18,ink,true);
        value.setGravity(Gravity.CENTER);value.setIncludeFontPadding(false);
        return value;
    }
    Button quiet(LinearLayout parent,String title,int symbol,Runnable run){
        Button b=prefAction(parent,title,run);
        b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setMinWidth(0);b.setMinimumWidth(0);
        b.setTextSize(14);b.setTextColor(accent);b.setGravity(Gravity.CENTER);
        b.setBackground(design.selectable(0,dp(14)));
        b.setPadding(dp(4),0,dp(4),0);
        b.setCompoundDrawablesRelative(symbol==0?null:icon(symbol,accent,17),null,null,null);
        b.setCompoundDrawablePadding(dp(5));return b;
    }
    void disclosure(View trigger,View body,String title){
        body.setVisibility(View.GONE);
        trigger.setFocusable(true);
        trigger.setContentDescription(title+" · מכווץ");
        trigger.setOnClickListener(v->{
            boolean open=body.getVisibility()!=View.VISIBLE;
            body.setVisibility(open?View.VISIBLE:View.GONE);
            v.setContentDescription(title+(open?" · מורחב":" · מכווץ"));
            if(v instanceof TextView)((TextView)v).setCompoundDrawablesRelative(
                ((TextView)v).getCompoundDrawablesRelative()[0],null,icon(open?R.drawable.ui_up:R.drawable.ui_down,accent,18),null);
        });
        if(trigger instanceof TextView)((TextView)trigger).setCompoundDrawablesRelative(
            ((TextView)trigger).getCompoundDrawablesRelative()[0],null,icon(R.drawable.ui_down,accent,18),null);
    }
    LinearLayout fold(LinearLayout parent,String title,int symbol){
        Button button=quiet(parent,title,symbol,()->{});
        button.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        button.setTextColor(ink);
        button.setPadding(dp(10),0,dp(10),0);
        GradientDrawable border=design.shape(surface,0,dp(14));border.setStroke(dp(1),edge);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x229c2a46),border,null));
        LinearLayout body=stack(parent);body.setPadding(dp(6),dp(5),dp(6),dp(5));
        disclosure(button,body,title);return body;
    }
    final View[] dayTokens=new View[3];
    final float[] lift=new float[3];
    View heroCoins;
    boolean resumedForMotion;
    android.animation.ValueAnimator motion;
    static float pulse(float phase,float start,float width){
        float t=(phase-start)/width;
        return t<=0 || t>=1 ? 0f : (float)(.5-.5*Math.cos(2*Math.PI*t));
    }
    void animateRewards(float phase){
        float rise=pulse(phase,0,.52f), amount=pulse(phase,.08f,.54f);
        heroCoins.setScaleX(1+.09f*rise);heroCoins.setScaleY(1+.09f*rise);
        heroCoins.setTranslationY(-dp(3)*rise);
        heroValue.setScaleX(1+.055f*amount);heroValue.setScaleY(1+.055f*amount);
        for(int i=0;i<3;i++){
            float wave=pulse(phase,.32f+i*.145f,.35f);
            if(lift[i]!=wave){lift[i]=wave;dayTokens[i].invalidate();}
        }
    }
    void startMotion(){
        if(!resumedForMotion || screen!=Screen.HOME || motion!=null || heroCoins==null)return;
        if(android.os.Build.VERSION.SDK_INT>=26 && !android.animation.ValueAnimator.areAnimatorsEnabled())return;
        motion=android.animation.ValueAnimator.ofFloat(0f,1f);
        motion.setDuration(3400);
        motion.setInterpolator(new android.view.animation.LinearInterpolator());
        motion.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        motion.addUpdateListener(a->animateRewards(a.getAnimatedFraction()));
        motion.start();
    }
    void stopMotion(){
        if(motion==null)return;
        motion.cancel();motion=null;animateRewards(0f);
    }
    void dashboard() {
        enter(Screen.HOME);page("איסוף");
        boolean small=getResources().getConfiguration().screenWidthDp<340;
        hero=new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(7),dp(3),dp(7),dp(5));
        LinearLayout.LayoutParams heroSize=new LinearLayout.LayoutParams(-1,-2);
        heroSize.topMargin=dp(6);column.addView(hero,heroSize);
        LinearLayout head=strip(hero);
        Button info=quiet(head,"ⓘ",0,this::showCheckDetails);
        info.setTextColor(0xffffdf91);info.setTextSize(20);
        info.setContentDescription("פרטי בדיקה");
        head.removeView(info);head.addView(info,new LinearLayout.LayoutParams(dp(48),dp(48)));
        heroStatus=label(head,"",15,0xffffffff,true);stretch(heroStatus);
        heroStatus.setGravity(Gravity.CENTER);
        FrameLayout indicators=new FrameLayout(this);
        head.addView(indicators,new LinearLayout.LayoutParams(dp(48),dp(48)));
        collectSpinner=new ProgressBar(this);
        collectSpinner.setIndeterminateTintList(ColorStateList.valueOf(0xffffdf9f));
        collectSpinner.setContentDescription("בדיקה מתבצעת");
        collectionPullArrow=new ImageView(this);
        collectionPullArrow.setImageDrawable(icon(R.drawable.browser_refresh,0xffffdf9f,22));
        collectionPullArrow.setVisibility(View.GONE);
        for(View v:new View[]{collectSpinner,collectionPullArrow})
            indicators.addView(v,new FrameLayout.LayoutParams(dp(21),dp(21),Gravity.CENTER));
        LinearLayout main=strip(hero);
        main.setPadding(dp(6),0,dp(6),0);
        heroValue=label(main,"",40,0xffffdf8e,true);
        heroValue.setIncludeFontPadding(false);
        heroValue.setGravity(Gravity.CENTER);
        View line=new View(this);line.setBackgroundColor(0x88ffdf9f);
        LinearLayout.LayoutParams lineSize=new LinearLayout.LayoutParams(dp(1),dp(30));
        lineSize.setMargins(dp(8),0,dp(8),0);main.addView(line,lineSize);
        heroUnit=label(main,"",small?13:15,0xffffffff,true);stretch(heroUnit);
        int size=dp(small?38:54);
        main.setClipChildren(false);
        heroCoins=new CoinStack(this);
        main.addView(heroCoins,new LinearLayout.LayoutParams(size,size));
        heroDetail=label(hero,"",12,0xffffe6c3,false);heroDetail.setGravity(Gravity.CENTER);
        LinearLayout controls=strip(hero);
        stopCollection=quiet(controls,"■",0,()->{if(Collector.current!=null)Collector.current.stop();});
        stopCollection.setContentDescription("עצור בדיקה");
        stopCollection.setTextColor(0xff931c3a);stopCollection.setTextSize(19);
        stopCollection.setBackground(new InsetDrawable(design.selectable(0xffffdf91,dp(20)),dp(5)));
        stopCollection.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(48)));
        collect=action(controls,"אסוף עכשיו","",true,()->manualAction("כפתור האיסוף"));
        stretch(collect);collect.setTextSize(15);collect.setElevation(0);
        collect.setPadding(dp(4),dp(6),dp(4),dp(6));collect.setTextColor(0xff841932);
        collect.setBackground(new InsetDrawable(design.selectable(0xffffedd4,dp(24)),dp(5)));
        collect.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        hero.setOnClickListener(v->collect.performClick());hero.setFocusable(false);
        pendingWarning=new ImageView(this);
        pendingWarning.setImageResource(R.drawable.pending_warning);
        pendingWarning.setContentDescription("איסוף המטבעות להיום טרם אושר");
        controls.addView(pendingWarning,new LinearLayout.LayoutParams(dp(32),dp(32)));
        GradientDrawable wine=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{night?0xff802440:0xffae3553,0xff75162f,0xff540c24});
        wine.setCornerRadius(dp(20));hero.setBackground(wine);
        walletPanel();
        LinearLayout chart=section("תגמול יומי",R.drawable.ui_gift);
        TextView heading=(TextView)chart.getChildAt(0);chart.removeView(heading);
        LinearLayout row=strip(chart);row.addView(heading);stretch(heading);
        earnedBadge=label(row,"בונוסים",13,accent,true);
        earnedBadge.setMinHeight(dp(40));earnedBadge.setGravity(Gravity.CENTER);
        earnedBadge.setPadding(dp(8),dp(3),dp(8),dp(3));
        earnedBadge.setBackground(design.shape(design.color(R.attr.coinRaised),0,dp(14)));
        LinearLayout bonus=stack(chart);
        bonusAvailable=label(bonus,"",14,ink,true);
        bonusCollected=label(bonus,"",14,muted,false);
        disclosure(earnedBadge,bonus,"פירוט בונוסים");
        LinearLayout days=new MatchedCards();chart.addView(days);
        days.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        for(int i=0;i<3;i++){
            LinearLayout cell=tile(days);forecastCells[i]=cell;
            cell.setPadding(0,dp(5),0,dp(4));cell.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
            cell.setBackground(i==0?design.shape(design.color(R.attr.coinRaised),0,dp(15)):null);
            dayLabels[i]=label(cell,"",13,ink,true);dayLabels[i].setGravity(Gravity.CENTER);
            final int index=i;
            View token=new View(this){
                final android.graphics.Paint pen=new android.graphics.Paint(1);
                @Override protected void onDraw(android.graphics.Canvas c){
                    float x=getWidth()/2f,y=getHeight()/2f;
                    pen.setColor(0xffe3ab77);
                    for(float d=dp(15);d<x+dp(2);d+=dp(5)){
                        if(index>0)c.drawCircle(x+d,y,dp(1),pen);
                        if(index<2)c.drawCircle(x-d,y,dp(1),pen);
                    }
                    // Keep the dotted connector stationary.
                    c.save();
                    float scale=1+.14f*lift[index];
                    c.translate(0,-dp(3)*lift[index]);
                    c.scale(scale,scale,x,y);
                    pen.setColor(index==0?accent:0xffefd1ad);c.drawCircle(x,y,dp(13),pen);
                    pen.setColor(surface);c.drawCircle(x,y,dp(11),pen);
                    pen.setColor(0xffce7805);c.drawCircle(x,y,dp(9),pen);
                    pen.setColor(0xffffd15a);c.drawCircle(x,y-dp(1),dp(8),pen);
                    pen.setColor(0xffeda01c);c.drawRect(x-dp(3),y-dp(4),x+dp(3),y+dp(2),pen);
                    c.restore();
                }
            };
            dayTokens[i]=token;
            cell.addView(token,new LinearLayout.LayoutParams(-1,dp(38)));
            dayValues[i]=label(cell,"—",20,ink,true);dayValues[i].setGravity(Gravity.CENTER);
            dayValues[i].setIncludeFontPadding(false);
        }
        LinearLayout schedule=section("תזמון",R.drawable.line_clock);
        LinearLayout times=strip(schedule);
        next=stat(times,"הבדיקה הבאה",R.drawable.line_clock);
        lastCheck=stat(times,"בדיקה אחרונה",R.drawable.browser_refresh);
        for(int i=0;i<2;i++){
            View item=times.getChildAt(i);
            item.setBackground(design.shape(design.color(R.attr.coinRaised),0,dp(15)));
            ((LinearLayout.LayoutParams)item.getLayoutParams()).setMargins(dp(2),dp(5),dp(2),0);
        }
        scheduledSummary=label(schedule,"",13,muted,false);
        disclosure(schedule.getChildAt(0),scheduledSummary,"תזמון");
        times.setOnClickListener(v->schedule.getChildAt(0).performClick());
        retrySummary=label(schedule,"",13,muted,false);
        refresh();startMotion();
    }
    void addCornerBadge(FrameLayout frame,String glyph,String description,Runnable click){
        Button badge=new Button(this);
        badge.setText(glyph);badge.setTextSize(20);badge.setTypeface(design.font,Typeface.BOLD);
        badge.setAllCaps(false);
        badge.setTextColor(0xffffebbf);
        badge.setContentDescription(description);badge.setPadding(0,0,0,0);
        badge.setMinWidth(0);badge.setMinimumWidth(0);badge.setElevation(dp(6));
        badge.setBackgroundTintList(null);
        InsetDrawable background=new InsetDrawable(design.selectable(0xff842442,dp(17)),dp(7));
        badge.setBackground(background);
        FrameLayout.LayoutParams position=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP|Gravity.END);
        position.setMarginEnd(-dp(9));
        position.topMargin=-dp(9);
        frame.addView(badge,position);
        badge.setOnClickListener(v->click.run());
    }
    void refreshWallet(){
        if(Collector.current!=null){showCheckDetails();return;}
        manualAction(WALLET_REFRESH);
    }
    void manualAction(String source){
        run(!DailyTime.collectionDue(System.currentTimeMillis(),prefs().getLong("confirmedAt",0)),source);
    }
    void checkAccountOnly(){
        if(Collector.current!=null){showCheckDetails();return;}
        Collector check=Collector.inspect(this,()->{if(!isDestroyed())refresh();});
        check.accountCheck=true;check.source="בדיקת חיבור";check.start();refresh();
    }
    void run(boolean inspect,String source) {
        if(Collector.current!=null){showCheckDetails();return;}
        Runnable done=()->{
            if(isDestroyed())return;
            refresh();
            if(!isFinishing() && resumedForMotion && screen==Screen.HOME && CollectionState.read(this).needsAccount())
                accountDetails();
        };
        Collector task=inspect?Collector.inspect(this,done):new Collector(this,done);
        task.source=source;task.start();refresh();
    }
    String clock(int minute){return String.format(java.util.Locale.US,"%02d:%02d",minute/60,minute%60);}
    String stamp(long t){return LocalDates.stamp(t);}
    void toggle(String key,boolean fallback){
        prefs().edit().putBoolean(key,!prefs().getBoolean(key,fallback)).apply();
        if(key.equals("wifi") && prefs().getBoolean("auto",false)){
            android.app.job.JobScheduler js=getSystemService(android.app.job.JobScheduler.class);
            for(android.app.job.JobInfo job:js.getAllPendingJobs()) if(job.getId()==DailyJob.ID){DailyJob.enqueue(this);break;}
        }
        if((key.equals("notify") || key.equals("offlineAlert")) && prefs().getBoolean(key,false))requestNotice();
        if(key.equals("notify")){
            Actions.refresh(this);
            if(Collector.current!=null)Collector.current.showProgress();
        }
        Schedule.arm(this,key.equals("auto"));refresh();
    }
    final String[] historyNames={"יומן האפליקציה","הכול","התקבלו","נוצלו","פגו תוקף"};

    TextView ledgerStatus,ledgerTime;

    LinearLayout ledgerPanelBox;
    boolean ledgerLoadingShown;
    void updateLedgerStatus(){
        if(screen!=Screen.HISTORY || LedgerService.active==null || LedgerService.active.section!=historySection-1 || ledgerStatus==null)return;
        String status=LedgerService.active.running?"טוען היסטוריה · "+LedgerService.active.status:LedgerService.active.status;
        if(!status.contentEquals(ledgerStatus.getText()))ledgerStatus.setText(status);

        if(ledgerLoadingShown!=LedgerService.active.running){
            ledgerLoadingShown=LedgerService.active.running;
            GradientDrawable frame=shape(LedgerService.active.running?design.color(R.attr.coinRaised):surface,0);
            frame.setCornerRadius(design.px(R.dimen.card_radius));
            frame.setStroke(dp(1),LedgerService.active.running?accent:edge);
            ledgerPanelBox.setBackground(frame);
        }
        ledgerTime.setText("זמן בדיקה · "+LedgerService.active.elapsedSeconds()+" שנ׳");
    }
    void ledgerPanel(){
        LinearLayout panel=panel("בדיקת היסטוריה מהאתר",false);
        ledgerPanelBox=panel;
        ledgerLoadingShown=false;
        ledgerStatus=label(panel,"",15,ink,false);
        ledgerStatus.setLineSpacing(dp(3),1f);
        ledgerStatus.setPadding(0,dp(5),0,dp(3));
        ledgerStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        ledgerTime=label(panel,"",13,muted,false);
        stopHistory=prefAction(panel,"עצור רענון היסטוריה",()->{if(LedgerService.active!=null)LedgerService.active.close();});
        stopHistory.setVisibility(LedgerService.active!=null && LedgerService.active.running?View.VISIBLE:View.GONE);
        updateLedgerStatus();
        if(LedgerService.active==null || LedgerService.active.section!=historySection-1){
            ledgerStatus.setText(LedgerService.active!=null && LedgerService.active.running?"לשונית אחרת מתעדכנת · משכו לרענון לאחר הסיום":"משכו לרענון");

        }
        SharedPreferences p=prefs();
        int section=historySection-1;
        long at=p.getLong("ledgerCheckAt"+section,0);
        if(at>0){
            LinearLayout previous=panel("בדיקה אחרונה",false);
            label(previous,stamp(at),13,muted,false);
            TextView result=label(previous,p.getString("ledgerCheckStatus"+section,"")+" · "+p.getLong("ledgerCheckSeconds"+section,0)+" שנ׳",15,ink,false);
            result.setLineSpacing(dp(3),1f);
            result.setPadding(0,dp(5),0,0);
            String trace=p.getString("ledgerCheckLog"+section,"");
            String summary=p.getString("ledgerCheckStatus"+section,"")+" · "+p.getLong("ledgerCheckSeconds"+section,0)+" שנ׳";
            if(!trace.trim().isEmpty())bindHistoryDetails(previous,"בדיקה אחרונה · "+stamp(at),summary,trace);
        }
    }
    int historySection;
    void historyCards(LinearLayout parent,int selected){
        LinearLayout sources=new LinearLayout(this);parent.addView(sources);
        historyTab(sources,"היסטוריית אפליקציה",0,selected==0);
        historyTab(sources,"היסטוריית אתר",1,selected!=0);
        if(selected==0)return;
        LinearLayout filters=new LinearLayout(this);
        filters.setPadding(0,dp(6),0,0);
        parent.addView(filters);
        for(int i=1;i<=4;i++){
            int section=i;
            boolean active=i==selected;
            LinearLayout item=new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            filters.addView(item,new LinearLayout.LayoutParams(0,-2,1));
            Button tab=new Button(this);
            tab.setText(historyNames[i]);tab.setTextSize(13);tab.setAllCaps(false);
            tab.setMinHeight(dp(48));tab.setMinimumHeight(dp(48));tab.setMinWidth(0);tab.setMinimumWidth(0);
            tab.setPadding(dp(2),0,dp(2),0);tab.setStateListAnimator(null);
            tab.setTypeface(design.font,active?Typeface.BOLD:Typeface.NORMAL);
            tab.setTextColor(active?accent:ink);tab.setTag(historyNames[i]);tab.setSelected(active);
            tab.setBackgroundTintList(null);
            tab.setBackground(design.selectable(active?design.color(R.attr.coinRaised):surface,dp(8)));
            item.addView(tab,new LinearLayout.LayoutParams(-1,-2));
            View line=new View(this);line.setBackgroundColor(active?accent:edge);
            item.addView(line,new LinearLayout.LayoutParams(-1,dp(active?3:1)));
            tab.setOnClickListener(v->selectHistory(section));
        }
    }
    void historyTab(LinearLayout row,String title,int section,boolean selected){
        Button button=shortcut(row,title,()->selectHistory(section));
        button.setTag(title);
        button.setSelected(selected);
        button.setTextColor(selected?(night?paper:0xffffffff):ink);
        button.setBackgroundTintList(null);
        button.setBackground(design.selectable(selected?accent:surface,dp(48)));
        if(section==0)collect=button;
    }
    void history(){
        if(screen!=Screen.HISTORY)enter(Screen.HISTORY);
        renderHistory();
    }
    void selectHistory(int section){
        if(section==historySection)return;
        historySection=section;
        renderHistory();
    }
    void refreshSiteHistory(){
        if(LedgerService.active!=null && LedgerService.active.running)return;
        android.content.Intent intent=new android.content.Intent(this,LedgerService.class)
            .putExtra("section",historySection-1);
        if(android.os.Build.VERSION.SDK_INT>=26)startForegroundService(intent);
        else startService(intent);
    }
    String transactionTitle(String title){
        if(title.equalsIgnoreCase("App daily check-in"))return "איסוף יומי";
        if(title.equalsIgnoreCase("Coin page task"))return "משימה בעמוד המטבעות";
        if(title.equalsIgnoreCase("Refund: Coins reclaimed"))return "החזר הזמנה · מטבעות שנגרעו";
        if(title.equalsIgnoreCase("Expired"))return "מטבעות שפג תוקפם";
        return title;
    }
    Object focusKey(){
        View current=getCurrentFocus();
        return current!=null && !current.isInTouchMode()?current.getTag():null;
    }
    void restoreFocus(Object key){
        if(key==null)return;
        View target=getWindow().getDecorView().findViewWithTag(key);
        if(target!=null && target.isShown())target.requestFocus();
    }
    void renderHistory(){
        Object focus=focusKey();
        buildHistory();
        restoreFocus(focus);
    }
    void buildHistory(){
        page("היסטוריית מטבעות");historyCards(column,historySection);if(historySection!=0)ledgerPanel();
        if(historySection!=0){
            int index=historySection-1;
            long at=prefs().getLong("ledgerAt"+index,0);
            if(at>0)label(column,"עודכן מהאתר · "+stamp(at),13,muted,false);

            try{
                org.json.JSONArray rows=new org.json.JSONArray(prefs().getString("ledgerRows"+index,"[]"));
                if(rows.length()==0)label(column,at>0?"אין תנועות בכרטיס הזה":"טרם התקבלו נתונים לכרטיס הזה",16,ink,false);
                LinearLayout box=null;
                String previousDay=null;
                for(int i=0;i<rows.length();i++){
                    org.json.JSONObject row=rows.optJSONObject(i);
                    if(row==null)continue;
                    String date=row.optString("date");
                    String day=date.split("[ T]\\d{1,2}:",2)[0];
                    if(box==null || !day.equals(previousDay)){
                        box=panel(day.isEmpty()?"תנועות":LocalDates.siteDate(day),false);
                        previousDay=day;
                    }
                    String order=row.optString("order");
                    String title=transactionTitle(row.optString("title","תנועת מטבעות"));
                    String amount=row.optString("amount");
                    LinearLayout entry=new LinearLayout(this);
                    entry.setGravity(Gravity.CENTER_VERTICAL);
                    entry.setMinimumHeight(dp(56));
                    entry.setPadding(dp(8),dp(8),dp(8),dp(8));
                    box.addView(entry,new LinearLayout.LayoutParams(-1,-2));
                    entry.setBackground(design.selectable(surface,dp(12)));
                    entry.setFocusable(true);
                    LinearLayout text=new LinearLayout(this);text.setOrientation(LinearLayout.VERTICAL);
                    entry.addView(text,new LinearLayout.LayoutParams(0,-2,1));
                    label(text,title,16,ink,true);
                    if(!date.isEmpty())label(text,LocalDates.siteDate(date),12,muted,false);
                    TextView value=label(entry,amount,19,amount.startsWith("+")?design.color(R.attr.coinSuccess):
                        amount.startsWith("-") || amount.startsWith("−")?accent:ink,true);
                    value.setTextDirection(View.TEXT_DIRECTION_LTR);
                    value.setPaddingRelative(dp(8),0,0,0);
                    value.setContentDescription(amount+" מטבעות");
                    entry.setOnClickListener(v->detailDialog(title,amount+" מטבעות\n"+LocalDates.siteDate(date)
                        +(order.isEmpty()?"":"\nהזמנה "+order),null,null,null,null));
                    if(i+1<rows.length())divider(box,edge);
                }
            }catch(org.json.JSONException e){label(column,"קריאת הנתונים השמורים נכשלה",14,muted,false);}
            return;
        }
        org.json.JSONArray rows=History.read(prefs());
        if(rows.length()==0)label(column,"ניסיונות האיסוף הבאים יופיעו כאן.",16,ink,false);
        LinearLayout dayGroup=null;
        String previousDay="";
        for(int i=rows.length()-1;i>=0;i--){
            org.json.JSONObject row=rows.optJSONObject(i);if(row==null)continue;
            long at=row.optLong("at");
            String day=android.text.format.DateFormat.getDateFormat(this).format(new java.util.Date(at));
            if(dayGroup==null || !day.equals(previousDay)){
                dayGroup=panel(day,false);
                previousDay=day;
            }else divider(dayGroup,edge);
            String title=row.optString("source");
            String status=row.optString("status");
            LinearLayout entry=new LinearLayout(this);
            entry.setGravity(Gravity.CENTER_VERTICAL);
            entry.setMinimumHeight(dp(56));
            entry.setPadding(dp(8),dp(8),dp(8),dp(8));
            dayGroup.addView(entry,new LinearLayout.LayoutParams(-1,-2));
            entry.setBackground(design.selectable(surface,dp(12)));
            entry.setFocusable(true);
            LinearLayout text=new LinearLayout(this);text.setOrientation(LinearLayout.VERTICAL);
            entry.addView(text,new LinearLayout.LayoutParams(0,-2,1));
            label(text,title,16,ink,true);
            label(text,status+" · "+stamp(at),12,muted,false);
            if(row.optInt("reward")>0 && !status.startsWith("המטבעות כבר נאספו"))
                label(entry,"+"+row.optInt("reward"),19,design.color(R.attr.coinSuccess),true)
                    .setTextDirection(View.TEXT_DIRECTION_LTR);
            StringBuilder detail=new StringBuilder(status);
            String[] keys={"reward","balance","worth","streak"};
            String[] names={"נאספו","יתרה","שווי מקומי","ימים ברצף"};
            for(int k=0;k<keys.length;k++)if(row.has(keys[k]) && (k!=0 || !status.startsWith("המטבעות כבר נאספו")))
                detail.append('\n').append(names[k]).append(" · ").append(row.optString(keys[k]));
            String trace=row.optString("details").trim();
            if(!trace.isEmpty())detail.append("\n\n").append(trace);
            entry.setOnClickListener(v->detailDialog(title+" · "+stamp(at),detail.toString(),null,null,null,null));
        }
    }
    void bindHistoryDetails(LinearLayout card,String title,String summary,String trace){
        card.setFocusable(true);
        int fill=design.color(R.attr.coinSurface);
        GradientDrawable normal=design.shape(fill,0,dp(24));
        normal.setStroke(dp(1),edge);
        StateListDrawable states=new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused},design.shape(fill,accent,dp(24)));
        states.addState(new int[0],normal);
        card.setBackground(new RippleDrawable(ColorStateList.valueOf(0x337d4552),states,null));
        TextView hint=label(card,"לפרטי הבדיקה",14,accent,true);
        hint.setPadding(0,dp(6),0,0);
        card.setOnClickListener(v->{
            String details=summary.isEmpty()?trace.trim():summary+"\n\n"+trace.trim();

            detailDialog(title,details,null,null,null,null);
        });
    }
    boolean exempt(){return getSystemService(android.os.PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());}
    void special(String action){
        try{startActivity(new Intent(action,android.net.Uri.parse("package:"+getPackageName())));}
        catch(ActivityNotFoundException ex){Toast.makeText(this,"מסך ההרשאה אינו זמין במכשיר",Toast.LENGTH_LONG).show();}
    }
    int expandedGroups;
    Button guideButton;
    LinearLayout groups;
    Switch autoSwitch,openSwitch,bootSwitch;
    Drawable icon(int resource,int color,int size){
        Drawable d=getDrawable(resource).mutate();d.setTint(color);d.setBounds(0,0,dp(size),dp(size));return d;
    }
    Drawable rowBackground(int fill){
        return design.selectable(fill,design.px(R.dimen.tile_radius));
    }
    void settingsCard(View v,int fill){
        GradientDrawable bg=design.shape(fill,0,design.px(R.dimen.card_radius));bg.setStroke(dp(1),night?edge:0xffeadad2);
        v.setBackground(bg);v.setClipToOutline(true);v.setElevation(dp(1));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(9);column.addView(v,lp);
    }
    void divider(LinearLayout layout,int color){
        View line=new View(this);line.setBackgroundColor(color);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(1));
        lp.setMargins(dp(12),0,dp(12),0);layout.addView(line,lp);
    }
    LinearLayout preferenceGroup(int bit,int symbol,String title){
        if(groups.getChildCount()>0)divider(groups,night?edge:0xffefdeda);
        Button heading=new Button(this);stylePreference(heading);
        heading.setBackground(rowBackground(0x00000000));heading.setMinimumHeight(dp(52));heading.setMinHeight(dp(52));
        Drawable glyph=icon(symbol,accent,21);
        LayerDrawable badge=new LayerDrawable(new Drawable[]{shape(night?0xff452f36:0xfffae7e1,0),glyph});
        badge.setLayerInset(1,dp(7),dp(7),dp(7),dp(7));badge.setBounds(0,0,dp(35),dp(35));
        heading.setCompoundDrawablePadding(dp(10));heading.setText(title);groups.addView(heading);
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(8),0,dp(8),dp(8));groups.addView(body);
        Runnable bind=()->{
            boolean open=(expandedGroups & bit)!=0;
            RotateDrawable arrow=new RotateDrawable();arrow.setDrawable(icon(R.drawable.line_chevron,accent,16));
            arrow.setFromDegrees(0);arrow.setToDegrees(-90);arrow.setLevel(open?10000:0);arrow.setBounds(0,0,dp(16),dp(16));
            heading.setCompoundDrawablesRelative(badge,null,arrow,null);
            heading.setContentDescription(title+(open?" · מורחב":" · מכווץ"));
            body.setVisibility(open?View.VISIBLE:View.GONE);
        };
        heading.setOnClickListener(v->{expandedGroups^=bit;bind.run();});
        bind.run();return body;
    }
    Switch collectionSwitch(String title,String key,boolean fallback,int color){
        return design.toggle(title,prefs().getBoolean(key,fallback),color,rowBackground(0),checked->{
            if(checked!=prefs().getBoolean(key,fallback))toggle(key,fallback);
        });
    }
    Switch settingSwitch(LinearLayout group,String title,String key,boolean fallback,String help){
        Switch control=collectionSwitch(title,key,fallback,ink);
        explainSwitch(control,title,help);
        group.addView(control);
        return control;
    }
    void explainSwitch(Switch control,String title,String help){
        control.setSingleLine(false);
        control.setHorizontallyScrolling(false);
        control.setMaxLines(Integer.MAX_VALUE);
        control.setEllipsize(null);
        control.setTextDirection(View.TEXT_DIRECTION_RTL);
        control.setPaddingRelative(dp(12),dp(8),dp(12),dp(8));
        control.setText(settingCaption(title,help));
    }
    Button timeValue;
    int chosenMinute(){return Math.max(600,Math.min(1439,prefs().getInt("minute",DailyTime.DEFAULT_MINUTE)));}
    final Runnable rearmClock=()->Schedule.arm(this,true);
    final class GuideWheel extends View{
        final int min,count;
        final String[] digits;
        final String name;
        final android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        final Typeface heavy=Typeface.create(design.font,Typeface.BOLD);
        int index;
        float offset,lastY,downY;
        boolean dragged;
        android.animation.ValueAnimator snap;
        GuideWheel(int low,int high,int value,String title){
            super(Home.this);min=low;count=high-low+1;index=value-low;name=title;
            digits=new String[count];
            for(int i=0;i<count;i++)digits[i]=(i+low<10?"0":"")+(i+low);
            paint.setTextAlign(android.graphics.Paint.Align.CENTER);
            setFocusable(true);setClickable(true);setContentDescription(name+" "+digits[index]);
        }
        int wrap(int n){return (n%count+count)%count;}
        float step(){return Math.max(1f,getHeight()/3f);}
        @Override protected void onDraw(android.graphics.Canvas c){
            float unit=step();
            for(int i=-2;i<=2;i++){
                float dy=i*unit+offset;
                float focus=Math.max(0f,1f-Math.abs(dy)/unit);
                paint.setTypeface(focus>=.5f?heavy:design.font);
                paint.setTextSize(unit*(.49f+.24f*focus));
                paint.setColor((Integer)colors.evaluate(focus,muted,accent));
                paint.setAlpha((int)(255*Math.max(0f,Math.min(1f,1.80f-Math.abs(dy)/unit))));
                c.drawText(digits[wrap(index+i)],getWidth()/2f,getHeight()/2f+dy-(paint.ascent()+paint.descent())/2f,paint);
            }
            if(isFocused()&&!isInTouchMode()){
                paint.setColor(accent);c.drawRect(getWidth()*.3f,unit*2-dp(3),getWidth()*.7f,unit*2-dp(1),paint);
            }
        }
        final android.animation.ArgbEvaluator colors=new android.animation.ArgbEvaluator();
        void select(int delta){
            if(delta==0)return;
            index=wrap(index+delta);
            int old=chosenMinute(),n=min+index;
            prefs().edit().putInt("minute",min==10?n*60+old%60:old/60*60+n).apply();
            keyTimer.removeCallbacks(rearmClock);keyTimer.postDelayed(rearmClock,300);
            setContentDescription(name+" "+digits[index]);
        }
        void settle(int delta){
            if(snap!=null)snap.cancel();
            select(delta);offset+=delta*step();
            snap=android.animation.ValueAnimator.ofFloat(offset,0f);
            snap.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
            snap.setDuration(190);
            snap.addUpdateListener(a->{offset=(float)a.getAnimatedValue();invalidate();});snap.start();
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            float y=e.getY();
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    if(snap!=null)snap.cancel();
                    getParent().requestDisallowInterceptTouchEvent(true);
                    downY=lastY=y;dragged=false;break;
                case MotionEvent.ACTION_MOVE:
                    if(!dragged && Math.abs(y-downY)<ViewConfiguration.get(getContext()).getScaledTouchSlop())break;
                    dragged=true;offset+=y-lastY;lastY=y;
                    int delta=Math.round(-offset/step());
                    offset+=delta*step();select(delta);invalidate();break;
                case MotionEvent.ACTION_UP:
                    if(!dragged && y>=step() && y<2*step())super.performClick();
                    settle(dragged?0:y<step()?-1:y>=2*step()?1:0);break;
                case MotionEvent.ACTION_CANCEL:settle(0);break;
            }
            return true;
        }
        @Override public boolean onKeyDown(int code,KeyEvent e){
            if(code==KeyEvent.KEYCODE_DPAD_CENTER || code==KeyEvent.KEYCODE_ENTER){
                if(collect!=null)collect.requestFocus();return true;
            }
            if(code==KeyEvent.KEYCODE_DPAD_UP || code==KeyEvent.KEYCODE_DPAD_DOWN){
                settle(code==KeyEvent.KEYCODE_DPAD_UP?-1:1);return true;
            }
            return super.onKeyDown(code,e);
        }
        @Override public void onInitializeAccessibilityNodeInfo(android.view.accessibility.AccessibilityNodeInfo info){
            super.onInitializeAccessibilityNodeInfo(info);info.setScrollable(true);
            info.addAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
            info.addAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
        }
        @Override public boolean performAccessibilityAction(int action,Bundle args){
            if(action==android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD){settle(1);return true;}
            if(action==android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD){settle(-1);return true;}
            return super.performAccessibilityAction(action,args);
        }
    }
    void addTimeWheels(LinearLayout parent){
        int value=chosenMinute();
        LinearLayout panel=stack(parent);
        panel.setBackground(design.shape(surface,0,dp(20)));
        panel.setPadding(dp(10),dp(12),dp(10),dp(2));
        LinearLayout labels=strip(panel);
        FrameLayout dial=new FrameLayout(this);
        panel.addView(dial,new LinearLayout.LayoutParams(-1,dp(150)));
        View center=new View(this);
        center.setBackground(design.shape(night?0xff532839:0xfff9e0e5,0,dp(16)));
        dial.addView(center,new FrameLayout.LayoutParams(-1,dp(50),Gravity.CENTER));
        LinearLayout row=new LinearLayout(this);
        dial.addView(row,new FrameLayout.LayoutParams(-1,-1));
        labels.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        labels.setGravity(Gravity.CENTER);row.setGravity(Gravity.CENTER);
        row.setBaselineAligned(false);
        int width=dp(Math.min(106,Math.max(70,(getResources().getConfiguration().screenWidthDp-126)/2)));
        for(String name:new String[]{"שעות","","דקות"}){
            TextView labelView=label(labels,name,15,accent,true);labelView.setGravity(Gravity.CENTER);
            labelView.setLayoutParams(new LinearLayout.LayoutParams(name.isEmpty()?dp(26):width,-2));
        }
        GuideWheel hours=new GuideWheel(10,23,value/60,"שעות"),minutes=new GuideWheel(0,59,value%60,"דקות");
        row.addView(hours,new LinearLayout.LayoutParams(width,-1));
        TextView colon=label(row,":",28,accent,true);colon.setGravity(Gravity.CENTER);
        colon.setLayoutParams(new LinearLayout.LayoutParams(dp(26),-2));
        row.addView(minutes,new LinearLayout.LayoutParams(width,-1));
        divider(panel,edge);
        Switch enabled=collectionSwitch("איסוף אוטומטי","auto",false,ink);
        panel.addView(enabled,new LinearLayout.LayoutParams(-1,-2));collect=enabled;
    }
    void stylePreference(Button b){
        GradientDrawable normal=shape(surface,0);
        normal.setStroke(dp(1),edge);
        StateListDrawable bg=new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_focused},shape(surface,accent));
        bg.addState(new int[]{},normal);
        b.setBackgroundTintList(null);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(night?0x44ff939d:0x22aa172c),bg,null));
        b.setTextColor(ink);b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        b.setStateListAnimator(null);b.setElevation(0);b.setAllCaps(false);
        b.setTextSize(16);b.setMinHeight(dp(64));b.setMinimumHeight(dp(64));
        b.setPaddingRelative(dp(12),dp(8),dp(12),dp(8));
        b.setTypeface(design.font,Typeface.BOLD);
    }
    Button prefAction(LinearLayout parent,String title,Runnable click){
        Button b=new Button(this);stylePreference(b);b.setTextSize(16);b.setText(title);
        if(screen==Screen.SETTINGS && parent!=column){
            b.setBackground(rowBackground(0));
            b.setMinHeight(dp(56));b.setMinimumHeight(dp(56));
            b.setCompoundDrawablesRelative(null,null,icon(R.drawable.line_chevron,accent,16),null);
        }
        b.setOnClickListener(v->click.run());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=dp(4);parent.addView(b,lp);return b;
    }
    CharSequence settingCaption(String title,String detail){
        android.text.SpannableString text=new android.text.SpannableString(title+"\n"+detail);
        int start=title.length()+1;
        text.setSpan(new android.text.style.RelativeSizeSpan(0.8f),start,text.length(),0);
        text.setSpan(new android.text.style.ForegroundColorSpan(muted),start,text.length(),0);
        text.setSpan(new android.text.style.StyleSpan(Typeface.NORMAL),start,text.length(),0);
        return text;
    }
    Button prefAction(LinearLayout parent,String title,String detail,Runnable click){
        Button button=prefAction(parent,title,click);
        button.setText(settingCaption(title,detail));
        return button;
    }
    String installedVersion(){
        try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}
        catch(android.content.pm.PackageManager.NameNotFoundException e){return "—";}
    }
    void preferences(){
        enter(Screen.SETTINGS);
        buildPreferencesUi();
        bindPreferencesState();
    }
    void buildPreferencesUi(){
        page("הגדרות");
        LinearLayout switches=settingsSection("איסוף והתראות");
        autoSwitch=settingSwitch(switches,"איסוף אוטומטי","auto",false,"מנסה לאסוף בכל יום בשעה שבחרת, גם כשהאפליקציה סגורה. אפשרויות הפתיחה וההדלקה פועלות בנפרד.");
        openSwitch=settingSwitch(switches,"איסוף בפתיחת האפליקציה","onOpen",true,"מ־10:00, פתיחת האפליקציה תפעיל איסוף אם עדיין לא נאסף היום.");
        collect=autoSwitch;
        bootSwitch=settingSwitch(switches,"איסוף בהפעלת הטלפון","onBoot",Schedule.bootEnabled(prefs()),"בהדלקת הטלפון מ־10:00 ואילך יתחיל איסוף ברקע אם טרם נאסף היום.");
        exactSetting=settingSwitch(switches,"תזמון מדויק","exact",true,"מבקש מאנדרואיד להתחיל בשעה שנבחרה. כשהמתג כבוי, הבדיקה עלולה להתאחר.");
        networkSetting=settingSwitch(switches,"בדיקות רקע ברשת ללא הגבלת נפח","wifi",false,"בדיקות מתוזמנות ימתינו לרשת שאנדרואיד מסמנת כלא מוגבלת, בדרך כלל Wi-Fi. אפשר לבדוק ידנית גם בסלולר.");
        validation=settingSwitch(switches,"בדיקת גישה לאינטרנט לפני האיסוף","requireValidated",false,"ממתין עד שאנדרואיד מאשרת שיש גישה לאינטרנט, גם אם המכשיר כבר מחובר לרשת.");

        offlineAlerts=settingSwitch(switches,"התראה על חוסר רשת","offlineAlert",true,"אם הבדיקה נעצרת בגלל חוסר אינטרנט, תופיע הודעה כשגם התראות המצב מופעלות.");
        notices=settingSwitch(switches,"התראות מצב","notify",true,"מציג הודעה שקטה בזמן בדיקה ועדכונים על שינוי ביתרה, בעיות חיבור ואיסוף שטרם אושר.");

        LinearLayout schedule=settingsSection("תזמון");
        timeValue=prefAction(schedule,"",()->{
            int old=chosenMinute();
            new TimePickerDialog(this,(picker,h,m)->{
                int minute=Math.max(600,h*60+m);
                if(h<10)Toast.makeText(this,"האיסוף נפתח ב־10:00",Toast.LENGTH_SHORT).show();
                prefs().edit().putInt("minute",minute).apply();Schedule.arm(this,true);refresh();
            },old/60,old%60,true).show();
        });
        retryHours=intervalRow(schedule,"בדיקה חוזרת אם טרם נאסף","retryHours",0,this::saveRetryHours);
        offlineHoursBar=intervalRow(schedule,"בדיקה חוזרת ללא אינטרנט","offlineHours",2,hours->{
            if(hours!=prefs().getInt("offlineHours",2))OfflineRetry.configure(this,hours);
        });
        LinearLayout background=settingsSection("הרשאות ומערכת");
        permission=prefAction(background,"מתן הרשאה לשעון מדויק","מאפשר לאנדרואיד להריץ את הבדיקה בשעה שנבחרה",()->{
            if(android.os.Build.VERSION.SDK_INT>=31) {
                try { startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,android.net.Uri.parse("package:"+getPackageName()))); }
                catch(ActivityNotFoundException e){Toast.makeText(this,"מסך ההרשאה אינו זמין במכשיר",Toast.LENGTH_LONG).show();}
            }
        });
        noticePermission=prefAction(background,"התראות חסומות במכשיר · פתיחת הגדרות","פותח את הגדרות ההתראות של האפליקציה",()->{
            special(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        });
        LinearLayout quick=settingsSection("גישה מהירה");
        prefAction(quick,"הוספת קיצור","תצוגה מקדימה של הווידג׳טים, קיצור הדרך והאריח",this::showGallery);
        battery=prefAction(background,"סוללה",()->{
            if(!exempt())special(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            else special(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        });
        LinearLayout help=settingsSection("עזרה");
        guideButton=prefAction(help,"מדריך שימוש","מציג שוב את ההדרכה מההפעלה הראשונה.",()->guide(0,true));
        String version=installedVersion();
        prefAction(help,"מה חדש · גרסה "+version,"מציג את השינויים בגרסה המותקנת.",()->
            detailDialog("מה חדש בגרסה "+version,NEWS,null,null,null,null));
    }
    LinearLayout settingsSection(String title){
        TextView heading=label(column,title,20,accent,true);
        heading.setPaddingRelative(dp(6),dp(18),0,dp(2));
        LinearLayout rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);
        settingsCard(rows,surface);
        return rows;
    }
    SeekBar intervalRow(LinearLayout parent,String title,String key,int fallback,java.util.function.IntConsumer save){
        Button row=prefAction(parent,"",()->{});
        SeekBar bar=new SeekBar(this);
        bar.setMax(12);bar.setKeyProgressIncrement(1);
        int initial=Math.max(0,Math.min(12,prefs().getInt(key,fallback)));
        bar.setProgress(initial);
        bar.setProgressTintList(ColorStateList.valueOf(accent));
        bar.setThumbTintList(ColorStateList.valueOf(accent));
        bar.setMinimumHeight(dp(48));
        parent.addView(bar,new LinearLayout.LayoutParams(-1,-2));
        bar.setVisibility(View.GONE);
        java.util.function.IntConsumer bind=value->{
            String frequency=value==0?"כבוי":value==1?"כל שעה":"כל "+value+" שעות";
            String help=key.equals("retryHours")?"אם האיסוף לא אושר, מנסה שוב באותו יום עד חצות.":"אם אין אינטרנט בזמן הבדיקה, מנסה שוב אחרי פרק הזמן שנבחר.";
            row.setText(settingCaption(title+" · "+frequency,help+" פעיל עם איסוף אוטומטי. לחיצה לשינוי המרווח."));
            bar.setContentDescription(row.getText());
        };
        bind.accept(initial);
        row.setOnClickListener(v->{
            boolean opening=bar.getVisibility()!=View.VISIBLE;
            bar.setVisibility(opening?View.VISIBLE:View.GONE);
            if(opening && !bar.isInTouchMode())bar.requestFocus();
        });
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            boolean tracking;
            public void onStartTrackingTouch(SeekBar seek){tracking=true;}
            public void onStopTrackingTouch(SeekBar seek){tracking=false;save.accept(seek.getProgress());}
            public void onProgressChanged(SeekBar seek,int value,boolean user){
                bind.accept(value);
                if(user && !tracking)save.accept(value);
            }
        });
        return bar;
    }
    void saveRetryHours(int value){
        if(value==prefs().getInt("retryHours",0))return;
        prefs().edit().putInt("retryHours",value).apply();
        Schedule.arm(this,true);refresh();
    }
    final Button[] grants=new Button[3];
    final String[] grantTitles={"התראות","תזמון מדויק","פעילות ברקע"};
    final String[] grantHelp={
        "מציגה את מצב הבדיקה, שינויי יתרה ובקשות התחברות.",
        "מאפשר להתחיל את האיסוף בשעה שקבעתם. יש להפעיל גם את מתג התזמון המדויק.",
        "החרגה מחיסכון בסוללה מצמצמת עיכובים בבדיקות. עשויה להגדיל את צריכת הסוללה."
    };
    void updateGuidePermissions(){
        if(screen!=Screen.GUIDE || guideStep!=PERMISSIONS || grants[grants.length-1]==null)return;
        boolean[] ok={android.os.Build.VERSION.SDK_INT<24 || getSystemService(NotificationManager.class).areNotificationsEnabled(),
            Schedule.permitted(this),exempt()};
        for(int i=0;i<grants.length;i++){
            String title=grantTitles[i]+(ok[i]?" · מאושר":" · לאישור");
            if(!grants[i].getText().toString().startsWith(title))grants[i].setText(settingCaption(title,grantHelp[i]));
            indicator(grants[i],ok[i]?1:2);
        }
    }
    void grantFromGuide(int i){
        String details=android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS;
        switch(i){
            case 0:
                boolean asked=prefs().getBoolean("noticeAsked",false);
                prefs().edit().putBoolean("noticeAsked",true).apply();
                if((!asked || (android.os.Build.VERSION.SDK_INT>=33 && shouldShowRequestPermissionRationale(android.Manifest.permission.POST_NOTIFICATIONS))) && requestNotice())return;
                if(android.os.Build.VERSION.SDK_INT>=26){
                    try{startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName()));return;}
                    catch(ActivityNotFoundException ignored){}
                }
                special(details);break;
            case 1:special(android.os.Build.VERSION.SDK_INT>=31 && !Schedule.permitted(this)?
                android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM:details);break;
            case 2:special(exempt()?details:android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);break;
        }
    }
    void moveGuide(int delta){
        if(screen!=Screen.GUIDE)return;
        int nextStep=guideStep+delta;
        if(nextStep<0)return;
        if(nextStep>=GUIDE.length){exitGuide();return;}
        guide(nextStep,replayGuide);
        column.setTranslationX(dp(30)*-delta);column.setAlpha(.55f);
        column.animate().translationX(0).alpha(1).setDuration(190).start();
    }
    final class GuideScroll extends ScrollView{
        float x,y;boolean horizontal,ignore,control;
        final int slop=ViewConfiguration.get(Home.this).getScaledTouchSlop();
        GuideScroll(){super(Home.this);setFillViewport(true);}
        boolean onControl(View v,int x,int y){
            if(!v.isShown())return false;
            android.graphics.Rect r=new android.graphics.Rect();
            if(!v.getGlobalVisibleRect(r) || !r.contains(x,y))return false;
            if(v instanceof GuideWheel || v.isClickable())return true;
            if(v instanceof ViewGroup){
                ViewGroup group=(ViewGroup)v;
                for(int i=0;i<group.getChildCount();i++)if(onControl(group.getChildAt(i),x,y))return true;
            }
            return false;
        }
        @Override public boolean dispatchTouchEvent(MotionEvent e){
            int action=e.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN){
                x=e.getRawX();y=e.getRawY();horizontal=false;ignore=false;
                control=onControl(column,(int)x,(int)y);
                if(guideStep==TIMING && control)ignore=true;
            }
            if(e.getPointerCount()>1)ignore=true;
            float dx=e.getRawX()-x,dy=e.getRawY()-y;
            if(action==MotionEvent.ACTION_MOVE && !horizontal && !ignore){
                if(Math.abs(dy)>slop && Math.abs(dy)>Math.abs(dx))ignore=true;
                else if(Math.abs(dx)>slop && Math.abs(dx)>1.4f*Math.abs(dy)){
                    horizontal=true;
                    MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
                    super.dispatchTouchEvent(cancel);cancel.recycle();
                }
            }
            if(horizontal){
                if(action==MotionEvent.ACTION_UP && !ignore && Math.abs(dx)>=dp(38))moveGuide(dx>0?1:-1);
                return true;
            }
            boolean tap=action==MotionEvent.ACTION_UP && !ignore && !control && Math.abs(dx)<=slop && Math.abs(dy)<=slop;
            boolean consumed=super.dispatchTouchEvent(e);
            if(tap && activeScroll==this)moveGuide(1);
            return consumed || action==MotionEvent.ACTION_DOWN || tap;
        }
    }
    TextView guideText(String text,int size,int color,boolean bold){
        TextView t=label(column,text,size,color,bold);
        t.setGravity(Gravity.CENTER);t.setPadding(dp(5),dp(4),dp(5),dp(4));
        t.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));return t;
    }
    android.graphics.Bitmap guideAtlas;
    void guide(int step,boolean replay){
        enter(Screen.GUIDE);guideStep=step;replayGuide=replay;
        page("מדריך שימוש");
        LinearLayout steps=strip(column);
        steps.setPadding(dp(24),dp(14),dp(24),dp(5));
        for(int i=0;i<GUIDE.length;i++){
            View bar=new View(this);
            bar.setBackground(design.shape(i<=step?accent:edge,0,dp(3)));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(5),1);
            lp.setMargins(dp(2),0,dp(2),0);steps.addView(bar,lp);
        }
        guideText("שלב "+(step+1)+" מתוך "+GUIDE.length,13,muted,false);
        if(guideAtlas==null)guideAtlas=android.graphics.BitmapFactory.decodeResource(getResources(),R.drawable.guide_art);
        if(guideAtlas!=null){
            int size=guideAtlas.getWidth()/3;
            ImageView art=new ImageView(this);
            art.setScaleType(ImageView.ScaleType.FIT_CENTER);
            art.setImageBitmap(android.graphics.Bitmap.createBitmap(guideAtlas,(GUIDE_ART[step]%3)*size,(GUIDE_ART[step]/3)*size,size,size));
            int height=getResources().getConfiguration().screenHeightDp;
            column.addView(art,new LinearLayout.LayoutParams(-1,dp(step==TIMING?Math.max(48,Math.min(132,height-510)):Math.max(90,Math.min(step==PERMISSIONS?135:250,height*(step==PERMISSIONS?19:33)/100)))));
        }
        guideText(GUIDE[step][0],24,ink,true);
        guideText(GUIDE[step][1],16,ink,false).setLineSpacing(dp(2),1f);
        if(step==SIGN_IN){
            collect=action(column,"התחברות ל־AliExpress","",true,()->{
                prefs().edit().putBoolean("guideSeen",true).apply();
                guideLogin=true;openLogin();
            });
        }else if(step==TIMING){
            addTimeWheels(column);
        }else if(step==INTRO){
            guideText("סימן קריאה בקיצור הדרך מזכיר שהאיסוף עדיין לא אושר.",14,muted,false);
        }else if(step==PERMISSIONS){
            for(int i=0;i<grants.length;i++){
                final int index=i;
                grants[i]=prefAction(column,"",()->grantFromGuide(index));
                grants[i].setBackground(rowBackground(surface));
                grants[i].setSingleLine(false);
            }
            collect=grants[0];updateGuidePermissions();
        }else collect=action(column,"הוספת קיצור","",true,this::showGallery);
        TextView hint=guideText(step==GUIDE.length-1?"נגיעה לסיום  ·  החליקו שמאלה לחזרה":"נגיעה להמשך  ·  החליקו ימינה או שמאלה",13,muted,false);
        hint.setPadding(0,dp(16),0,dp(8));
        hint.setOnClickListener(v->moveGuide(1));
        if(step==INTRO)collect=null;
        if(!column.isInTouchMode())(collect!=null?collect:hint).requestFocus();
    }
    void exitGuide(){
        boolean replay=replayGuide;
        prefs().edit().putBoolean("guideSeen",true).apply();
        if(replay){expandedGroups|=8;preferences();if(!column.isInTouchMode())guideButton.requestFocus();}
        else {
            dashboard();askFirstNotice();
            if(prefs().getBoolean("onOpen",true) && DailyTime.open(System.currentTimeMillis()) && !Actions.done(this) && Collector.current==null)run(false,"פתיחת האפליקציה");
        }
    }
    void indicator(Button b,int level){
        GradientDrawable dot=new GradientDrawable();dot.setShape(GradientDrawable.OVAL);
        dot.setColor(level==1?design.color(R.attr.coinSuccess):level==2?design.color(R.attr.coinWarning):muted);
        dot.setBounds(0,0,dp(10),dp(10));
        b.setCompoundDrawablePadding(dp(8));b.setCompoundDrawablesRelative(dot,null,null,null);
    }
    void bindPreferencesState(){
        SharedPreferences p=prefs();
        if(networkSetting==null || openSwitch==null || notices==null)return;
        if(battery!=null)battery.setText(settingCaption(exempt()?"סוללה · ההחרגה פעילה":"החרגה מחיסכון בסוללה","מקטינה את הסיכוי שאנדרואיד תעכב בדיקות ברקע. עלולה להגדיל את צריכת הסוללה."));
        openSwitch.setChecked(p.getBoolean("onOpen",true));
        if(bootSwitch!=null)bootSwitch.setChecked(Schedule.bootEnabled(p));

        boolean blocked=android.os.Build.VERSION.SDK_INT>=24 && !getSystemService(NotificationManager.class).areNotificationsEnabled();
        notices.setChecked(p.getBoolean("notify",true));
        noticePermission.setVisibility(blocked && (notices.isChecked() || p.getBoolean("offlineAlert",true))?View.VISIBLE:View.GONE);
        offlineAlerts.setChecked(p.getBoolean("offlineAlert",true));
        validation.setChecked(p.getBoolean("requireValidated",false));
        autoSwitch.setChecked(p.getBoolean("auto",false));
        timeValue.setText(settingCaption("שעת האיסוף · "+clock(chosenMinute()),"לחצו לבחירת שעה מ־10:00 ואילך."));

        boolean exact=p.getBoolean("exact",true);
        exactSetting.setChecked(exact);
        permission.setVisibility(exact&&!Schedule.permitted(this)?View.VISIBLE:View.GONE);
        indicator(permission,2);
        indicator(battery,exempt()?1:2);
        networkSetting.setChecked(p.getBoolean("wifi",false));
    }
    void refresh(){
        if(screen==Screen.GUIDE){updateGuidePermissions();return;}
        if(screen==Screen.SETTINGS){bindPreferencesState();return;}
        if(screen!=Screen.HOME)return;
        SharedPreferences p=prefs();
        if(next==null)return;
        boolean busy=Collector.current!=null;
        Collector activeWallet=Collector.current;
        boolean refreshingWallet=activeWallet!=null && WALLET_REFRESH.equals(activeWallet.source);
        walletSpinner.setVisibility(refreshingWallet?View.VISIBLE:View.GONE);
        walletRefresh.setVisibility(refreshingWallet?View.INVISIBLE:View.VISIBLE);
        collectSpinner.setVisibility(busy?View.VISIBLE:View.GONE);
        stopCollection.setVisibility(busy?View.VISIBLE:View.GONE);
        if(busy)collectionPullArrow.setVisibility(View.GONE);
        long confirmed=p.getLong("confirmedAt",0);
        boolean opened=DailyTime.open(System.currentTimeMillis());
        boolean today=opened && Actions.done(this);
        pendingWarning.setVisibility(opened && !today?View.VISIBLE:View.GONE);
        updateWallet(p);
        int day=DailyTime.dayNumber(System.currentTimeMillis());
        int[] values=new int[3];
        int reward=p.getInt("reward",-1);
        for(int i=0;i<3;i++){
            int date=day+(opened?0:1)+i,slot=date%3;
            values[i]=p.getInt("forecastDate"+slot,-1)==date?p.getInt("forecastCoins"+slot,-1):-1;
            if(values[i]<0 && p.getInt("extraForecastDate",-1)==date)values[i]=p.getInt("extraForecastCoins",-1);
            if(i==0 && today)values[i]=reward;

        }
        for(int i=0;i<3;i++){
            java.util.Calendar localDay=java.util.Calendar.getInstance();

            localDay.add(java.util.Calendar.DATE,i);
            String name=i==0?(today?"✓ היום":"היום"):(i==1?"מחר":"מחרתיים");
            dayLabels[i].setTextColor(i==0?(today?design.color(R.attr.coinSuccess):accent):ink);
            android.text.SpannableString dates=new android.text.SpannableString(name+"\n"+LocalDates.day(localDay.getTimeInMillis()));
            dates.setSpan(new android.text.style.RelativeSizeSpan(.91f),name.length(),dates.length(),0);
            dayLabels[i].setText(dates);
            dayValues[i].setTextSize(values[i]<0?13:20);
            boolean missing=values[i]<0;
            dayValues[i].setText(missing?"טרם התקבל\n↻ רענון":String.valueOf(values[i]));
            if(forecastRefreshable[i]!=missing || forecastCells[i].getTag()==null){
                forecastCells[i].setTag(i);
                forecastRefreshable[i]=missing;
                int bg=i==0?design.color(R.attr.coinRaised):surface;
                forecastCells[i].setBackground(missing?design.selectable(bg,dp(15)):design.shape(bg,0,dp(15)));
                forecastCells[i].setOnClickListener(missing?v->refreshWallet():null);
                forecastCells[i].setClickable(missing);
                forecastCells[i].setFocusable(missing);
                forecastCells[i].setContentDescription(missing?name+" · רענון התחזית מהאתר":null);
            }

        }

        long checkedAt=p.getLong("checkedAt",0);
        CollectionState display=CollectionState.read(this);
        String title=display.title;
        if(!display.detail.isEmpty())title+="\n"+display.detail;
        if(display.retryAt>0)title+="\nניסיון חוזר · "+stamp(display.retryAt);
        if(busy && Collector.current.expected>=0 && !today)values[0]=Collector.current.expected;
        boolean offlinePending=p.getLong("offlineNext",0)>System.currentTimeMillis();

        long snapshotTime=System.currentTimeMillis();
        BonusTotals bonuses=BonusJournal.totals(p,snapshotTime);
        int earned=bonuses.earned;
        boolean scanned=DailyTime.confirmedToday(p.getLong("offersAt",0),snapshotTime) && BonusJournal.day(snapshotTime).equals(p.getString("offersDay",""));
        boolean complete=scanned && p.getBoolean("offersComplete",false);
        boolean scanning=busy && Collector.current.countingOffers;
        java.text.DateFormat clockFormat=android.text.format.DateFormat.getTimeFormat(this);
        bonusAvailable.setText(scanning?"סורק את רשימת הבונוסים…":!scanned?"ממתין לסריקת בונוסים":
            !complete && bonuses.rounds==0?"הסריקה לא הושלמה":(complete?"":"סריקה חלקית · ")+bonuses.detectedLine());
        bonusCollected.setText(bonuses.receivedLine());
        bonusCollected.setTextColor(earned>0?design.color(R.attr.coinSuccess):muted);
        earnedBadge.setText((scanning?"סורק…":"בונוסים")+(earned>0?"  ‎+"+earned:""));
        earnedBadge.setContentDescription(earnedBadge.getText()+" · פירוט בונוסים");
        earnedBadge.setTextColor(earned>0?design.color(R.attr.coinSuccess):accent);
        heroStatus.setText(title);
        boolean confirmedRound=DailyTime.confirmedToday(confirmed,snapshotTime);
        int daily=confirmedRound?reward:-1;
        long collected=WalletDays.collected(p,snapshotTime,daily,earned);
        boolean showTotal=collected>0 || confirmedRound;
        long amount=showTotal?(collected>0?collected:-1):values[0];
        String digits=amount<0?"—":String.valueOf(amount);
        float room=getResources().getConfiguration().screenWidthDp;
        heroValue.setTextSize(Math.min(40f,Math.max(16f,(room*.28f)/(Math.max(2,digits.length())*.72f*getResources().getConfiguration().fontScale))));
        heroValue.setText(digits);
        heroUnit.setText(amount<0?"הכמות טרם התקבלה":showTotal?"מטבעות נאספו "+WalletChange.since(snapshotTime):"מטבעות צפויים באיסוף הבא");
        long extra=collected-Math.max(0,daily)-earned;
        String breakdown=daily>0 && (earned>0 || extra>0)?daily+" באיסוף היומי":"";
        if(earned>0)breakdown+=(breakdown.isEmpty()?"":" · ")+earned+" בבונוסים";
        if(extra>0 && !breakdown.isEmpty())breakdown+=" · "+extra+" נוספים";
        if(confirmedRound)breakdown+=(breakdown.isEmpty()?"":"\n")+"האיסוף אושר ב־"+clockFormat.format(new java.util.Date(confirmed));
        heroDetail.setText(breakdown);
        heroDetail.setVisibility(breakdown.isEmpty()?View.GONE:View.VISIBLE);

        boolean refreshOnly=!busy && (
            (display.mode==CollectionState.Mode.DONE && complete && bonuses.rounds==0)
            || (display.mode==CollectionState.Mode.BEFORE_OPEN && !Actions.done(this)));
        boolean transferFocus=refreshOnly && collect.hasFocus();
        collect.setVisibility(refreshOnly?View.GONE:View.VISIBLE);
        hero.setClickable(!refreshOnly);
        if(transferFocus)walletRefresh.requestFocus();
        if(!refreshOnly)collect.setText(display.action());
        String state=p.getString("account","unknown");
        accountChip.setText(display.mode==CollectionState.Mode.OFFLINE?"ממתין לרשת":
                state.equals("out")?"התחברות":state.equals("verify")?"נדרש אימות":state.equals("in")?"מחובר":"חשבון");
        indicator(accountChip,display.mode==CollectionState.Mode.OFFLINE || state.equals("out") || state.equals("verify")?2:state.equals("in")?1:0);
        long due=p.getLong("next",0),scheduled=p.getLong("scheduledAt",0);
        boolean timed=p.getBoolean("auto",false) && due>0;
        next.setText(timed?clockFormat.format(new java.util.Date(due)):"כבוי");
        lastCheck.setText(checkedAt>0?clockFormat.format(new java.util.Date(checkedAt)):"—");
        String result=p.getString("scheduledResult","");
        String lastScheduled=scheduled>0?"תזמון אחרון · "+stamp(scheduled)+"\n"+result:"טרם תועדה בדיקה מתוזמנת";
        if(p.getBoolean("missedSchedule",false) && !result.equals("הבדיקה התחילה"))
            lastScheduled="התזמון הוחמץ · בוצעה בדיקת השלמה\n"+lastScheduled;
        scheduledSummary.setText((timed?"הבדיקה הבאה · "+stamp(due)+"\n":"")+lastScheduled+(checkedAt>0?"\nבדיקה אחרונה · "+stamp(checkedAt)+"\n"+p.getString("checkResult",""):""));
        retrySummary.setVisibility(offlinePending?View.VISIBLE:View.GONE);
        if(offlinePending)retrySummary.setText("ניסיון חוזר · "+stamp(p.getLong("offlineNext",0))+"\n"+p.getString("offlineReason","חיבור לרשת"));

    }
    void accountDetails(){
        SharedPreferences p=prefs();
        CollectionState state=CollectionState.read(this);
        String network=OfflineRetry.reason(this);
        String account=p.getString("account","unknown");
        String status=account.equals("in")?"מחובר":account.equals("out")?"נדרשת התחברות":account.equals("verify")?"נדרש אימות":"טרם אומת";
        long due=p.getLong("next",0),checked=p.getLong("checkedAt",0);
        detailDialog("חשבון AliExpress",status+"\n"+(network==null?"חיבור רשת זמין":network)
                +"\n"+(due>0?"בדיקה מתוזמנת · "+stamp(due):"התזמון כבוי")
                +(checked>0?"\nבדיקה אחרונה · "+stamp(checked):""),
                account.equals("verify")?"השלמת אימות":"התחברות בחלון חדש",this::openAccount,
                state.mode==CollectionState.Mode.RUNNING?"פרטי בדיקה":"בדוק חשבון",this::checkAccountOnly);
    }
    private String exportText;
    private void exportLog(String text){
        exportText=text;
        Intent create=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("text/plain").putExtra(Intent.EXTRA_TITLE,"coin-pocket-"+System.currentTimeMillis()+".txt");
        try{startActivityForResult(create,569);}
        catch(ActivityNotFoundException e){exportText=null;Toast.makeText(this,"אין יישום לשמירת קובץ",Toast.LENGTH_SHORT).show();}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=569)return;
        String value=exportText;exportText=null;
        if(result!=RESULT_OK || data==null || data.getData()==null)return;
        if(value==null){Toast.makeText(this,"יש לבחור שוב בייצוא",Toast.LENGTH_SHORT).show();return;}
        try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){
            if(out==null)throw new java.io.IOException();
            out.write(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            Toast.makeText(this,"היומן נשמר",Toast.LENGTH_SHORT).show();
        }catch(Exception e){Toast.makeText(this,"שמירת היומן נכשלה",Toast.LENGTH_SHORT).show();}
    }
    void showCheckDetails(){
        Collector task=Collector.current;
        Dialog dialog=new Dialog(this);
        LinearLayout box=new LinearLayout(this){
            @Override protected void onMeasure(int w,int h){
                int cap=(int)(getResources().getDisplayMetrics().heightPixels*.84f);
                if(MeasureSpec.getMode(h)!=MeasureSpec.UNSPECIFIED)cap=Math.min(cap,MeasureSpec.getSize(h));
                super.onMeasure(w,MeasureSpec.makeMeasureSpec(cap,MeasureSpec.AT_MOST));
            }
        };
        box.setOrientation(LinearLayout.VERTICAL);box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setPadding(dp(12),dp(8),dp(12),dp(4));
        box.setBackground(design.shape(surface,0,dp(24)));
        View handle=new View(this);handle.setBackground(design.shape(edge,0,dp(3)));
        LinearLayout.LayoutParams grip=new LinearLayout.LayoutParams(dp(36),dp(4));
        grip.gravity=Gravity.CENTER_HORIZONTAL;box.addView(handle,grip);
        LinearLayout header=strip(box);
        TextView heading=label(header,"פרטי בדיקה",18,ink,true);stretch(heading);
        heading.setCompoundDrawablesRelative(icon(R.drawable.line_scroll,accent,20),null,null,null);
        heading.setCompoundDrawablePadding(dp(6));
        ImageButton copy=detailTools(header,dialog);
        ScrollView scroll=new ScrollView(this);
        box.addView(scroll,new LinearLayout.LayoutParams(-1,-2,1));
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);scroll.addView(body);
        TextView status=label(body,"",15,ink,true);
        TextView timer=label(body,"",13,muted,false);
        ProgressBar loading=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        loading.setProgressTintList(ColorStateList.valueOf(accent));
        loading.setProgressBackgroundTintList(ColorStateList.valueOf(edge));
        body.addView(loading,new LinearLayout.LayoutParams(-1,dp(10)));
        LinearLayout stats=strip(body);
        TextView elapsed=stat(stats,"זמן בדיקה",R.drawable.line_clock);
        TextView attempts=stat(stats,"ניסיון",R.drawable.line_signal);
        TextView percent=stat(stats,"טעינה",R.drawable.browser_refresh);
        LinearLayout content=fold(body,"תצוגת העמוד",R.drawable.line_globe);
        TextView summary=label(content,"",14,ink,false);
        TextView read=label(content,"",14,muted,false);
        read.setTextIsSelectable(true);
        boolean[] mainOnly={false},full={false};
        TextView caption=label(content,"",14,accent,true);
        Button windowButton=quiet(content,"הצגת החלון הראשי",0,()->{mainOnly[0]=!mainOnly[0];});
        windowButton.setVisibility(View.GONE);
        ImageView picture=new ImageView(this);
        picture.setContentDescription("צילום חי של עמוד המטבעות");
        picture.setScaleType(ImageView.ScaleType.FIT_CENTER);
        content.addView(picture,new LinearLayout.LayoutParams(-1,dp(230)));
        picture.setVisibility(View.GONE);
        // Attach the active task to the dialog without changing its viewport. The preview is read-only.
        FrameLayout live=new FrameLayout(this){
            @Override public boolean onInterceptTouchEvent(MotionEvent event){return true;}
        };
        live.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        live.setVisibility(View.GONE);content.addView(live,new LinearLayout.LayoutParams(-1,dp(230)));
        LinearLayout journal=fold(body,"יומן טכני",R.drawable.line_scroll);
        TextView trace=new TextView(this);trace.setTypeface(design.font);
        quiet(journal,"הצגת יומן מלא",0,()->{
            full[0]=!full[0];
            ((Button)journal.getChildAt(0)).setText(full[0]?"יומן מקוצר":"הצגת יומן מלא");
            boolean active=task!=null && Collector.current==task;
            trace.setText(active?(full[0]?task.technical():task.brief()):
                prefs().getString(full[0]?"checkDetails":"briefDetails",prefs().getString("checkDetails","")));
        });
        trace.setTextColor(ink);trace.setTextSize(13);trace.setGravity(Gravity.START);journal.addView(trace);
        LinearLayout gallery=new LinearLayout(this);
        gallery.setOrientation(LinearLayout.VERTICAL);
        content.addView(gallery);
        trace.setLineSpacing(dp(4),1f);trace.setTextIsSelectable(true);
        LinearLayout buttons=strip(box);
        copy.setOnClickListener(v->copyDetails("פרטי בדיקה",timer.getText()+"\n"+status.getText()+"\n"+
            summary.getText()+"\n"+read.getText()+"\n"+trace.getText()));
        Button export=quiet(buttons,"ייצוא מלא",R.drawable.ui_export,()->exportLog(timer.getText()+"\n"+status.getText()+"\n"+
            (task!=null && Collector.current==task?task.technical():prefs().getString("checkDetails",""))));
        stretch(export);
        dialog.setContentView(box);
        Window window=dialog.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        dialog.show();
        window.setLayout(Math.min(dp(460),getResources().getDisplayMetrics().widthPixels),-2);
        Runnable update=new Runnable(){
            long nextPicture;
            boolean lastMain;
            WebView lastWindow;
            int length=-1;
            public void run(){
                if(!dialog.isShowing() || isDestroyed())return;
                if(!Collector.shots.equals(gallery.getTag())){
                    gallery.removeAllViews();
                    for(java.util.Map.Entry<String,android.graphics.Bitmap> entry:Collector.shots.entrySet()){
                        label(gallery,entry.getKey(),14,accent,true);
                        ImageView shot=new ImageView(Home.this);
                        shot.setContentDescription(entry.getKey());
                        shot.setImageBitmap(entry.getValue());
                        shot.setScaleType(ImageView.ScaleType.FIT_CENTER);
                        gallery.addView(shot,new LinearLayout.LayoutParams(-1,dp(260)));
                    }
                    gallery.setTag(new java.util.LinkedHashMap<>(Collector.shots));
                }
                boolean active=task!=null && Collector.current==task;
                if(!active){
                    live.removeAllViews();live.setVisibility(View.GONE);
                    picture.setImageDrawable(null);picture.setVisibility(View.GONE);
                    long checked=prefs().getLong("checkedAt",0),confirmed=prefs().getLong("confirmedAt",0);
                    timer.setText(checked>0?"סיום · "+stamp(checked):"");
                    status.setText(prefs().getString("checkResult",""));
                    summary.setText(Actions.done(Home.this) && confirmed>0?"אישור איסוף · "+stamp(confirmed):"");
                    read.setText("");
                    loading.setVisibility(View.GONE);stats.setVisibility(View.GONE);
                    timer.setVisibility(View.VISIBLE);
                    caption.setText(Collector.shots.isEmpty()?"אין צילומים זמינים":"צילומי הבדיקה");
                    windowButton.setVisibility(View.GONE);
                    trace.setText(prefs().getString(full[0]?"checkDetails":"briefDetails",prefs().getString("checkDetails","טרם בוצעה בדיקה")));
                    return;
                }
                timer.setText("זמן בדיקה "+task.elapsedText()+" · ניסיון "+task.scans);
                timer.setVisibility(View.GONE);
                elapsed.setText(task.elapsedText());attempts.setText(String.valueOf(task.scans));
                WebView target=task.sponsoredWindow!=null?task.sponsoredWindow:task.web;
                int progress=target==null?0:target.getProgress();
                loading.setProgress(progress);percent.setText(progress+"%");
                status.setText(task.stage());
                summary.setText("התחלה · "+stamp(task.started)+"\n"+task.windows()+"\nרענוני התאוששות "+task.stalledReloads+" · טעינות למשימות "+task.journal.reloads+
                    "\nיתרה כרגע · "+(task.liveCount<0?"טרם זוהתה":task.liveCount+" מטבעות"));
                read.setText(task.pageLines.isEmpty()?"אין כרגע טקסט מטבעות להצגה":"נקרא מהאתר\n"+task.pageLines);
                long now=android.os.SystemClock.elapsedRealtime();
                boolean child=task.sponsoredWindow!=null;
                if(lastWindow!=task.sponsoredWindow)mainOnly[0]=false;
                boolean main=mainOnly[0] || !child;
                windowButton.setVisibility(child?View.VISIBLE:View.GONE);
                windowButton.setText(main?"הצגת חלון המשימה":"הצגת החלון הראשי");
                caption.setText(main?"חלון ראשי":task.safeTask()?"חלון משימה · "+task.bonusTitle:"ממתין לתצוגת משימה מזוהה");
                if(!main)read.setText(task.taskInfo);
                if(content.getVisibility()!=View.VISIBLE){nextPicture=0;picture.setImageDrawable(null);picture.setVisibility(View.GONE);}
                else if((lastWindow!=task.sponsoredWindow || main!=lastMain || now>=nextPicture ||
                        (!main && !task.safeTask()) || (main && !task.previewAllowed))){
                    lastMain=main;lastWindow=task.sponsoredWindow;
                    nextPicture=now+3500;
                    android.graphics.Bitmap shot=null;
                    try{shot=task.preview(main);}catch(RuntimeException ignored){}
                    picture.setImageBitmap(shot);picture.setVisibility(shot==null?View.GONE:View.VISIBLE);
                }
                WebView popup=task.sponsoredWindow;
                boolean attach=content.getVisibility()==View.VISIBLE && !main && task.safeTask() && popup.getWidth()>0 && popup.getHeight()>0;
                if(attach && popup.getParent()==null){
                    popup.setFocusable(false);
                    popup.setPivotX(0);popup.setPivotY(0);
                    live.addView(popup,new FrameLayout.LayoutParams(popup.getWidth(),popup.getHeight(),Gravity.LEFT|Gravity.TOP));
                }
                if(attach && popup.getParent()==live){
                    live.setVisibility(View.VISIBLE);picture.setVisibility(View.GONE);
                    float scale=Math.min((float)Math.max(1,content.getWidth())/popup.getWidth(),(float)dp(230)/popup.getHeight());
                    popup.setScaleX(scale);popup.setScaleY(scale);
                    popup.setTranslationX((content.getWidth()-scale*popup.getWidth())/2f);
                }else{
                    live.removeAllViews();live.setVisibility(View.GONE);
                }
                if(length!=task.checkInLog.length()){
                    length=task.checkInLog.length();
                    boolean follow=scroll.getScrollY()>0 && !scroll.canScrollVertically(1);
                    trace.setText(full[0]?task.technical():task.brief());
                    if(follow)scroll.post(()->scroll.scrollTo(0,body.getHeight()));
                }
                timer.postDelayed(this,1000);
            }
        };
        dialog.setOnDismissListener(d->{timer.removeCallbacks(update);live.removeAllViews();picture.setImageDrawable(null);});
        update.run();
    }
    ImageButton detailTools(LinearLayout header,Dialog dialog){
        ImageButton copy=browserAction(header,R.drawable.ui_copy,"העתקת פרטים",()->{});
        copy.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(48)));
        copy.setBackground(design.selectable(surface,dp(24)));
        Button close=quiet(header,"×",0,dialog::dismiss);
        close.setTextSize(23);close.setContentDescription("סגירה");
        close.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(48)));
        return copy;
    }
    void copyDetails(String title,String text){
        getSystemService(android.content.ClipboardManager.class).setPrimaryClip(ClipData.newPlainText(title,title+"\n"+text));
        if(android.os.Build.VERSION.SDK_INT<33)Toast.makeText(this,"הפרטים הועתקו",Toast.LENGTH_SHORT).show();
    }
    void detailDialog(String title,String details,String primary,Runnable click,String secondary,Runnable second){
        Dialog dialog=new Dialog(this);
        LinearLayout content=new LinearLayout(this);frame(content);
        content.setPadding(dp(20),dp(20),dp(20),dp(16));
        GradientDrawable background=design.shape(surface,0,dp(24));
        background.setStroke(dp(1),edge);content.setBackground(background);
        LinearLayout header=strip(content);
        TextView heading=label(header,title,18,ink,true);stretch(heading);
        ImageButton copy=detailTools(header,dialog);
        copy.setOnClickListener(v->copyDetails(title,details));
        ScrollView scroll=new ScrollView(this);
        content.addView(scroll,new LinearLayout.LayoutParams(-1,-2,1));
        LinearLayout inner=new LinearLayout(this);inner.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(inner);
        TextView body=label(inner,details,15,ink,false);
        body.setLineSpacing(dp(4),1f);
        body.setTextIsSelectable(true);
        body.setPadding(0,dp(8),0,dp(12));
        if(primary!=null)action(inner,primary,"",true,()->{dialog.dismiss();click.run();});
        if(secondary!=null)action(inner,secondary,"",false,()->{dialog.dismiss();second.run();});
        dialog.setContentView(content);
        dialog.show();
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        dialog.getWindow().setLayout(Math.min(dp(440),getResources().getDisplayMetrics().widthPixels-dp(32)),-2);
    }
    Dialog accountWindow;
    boolean closingSite;
    void openAccount(){
        if(accountWindow!=null)return;
        if(parkedSite!=null){parkedSite.destroy();parkedSite=null;}
        openLogin();
        if(!"verify".equals(prefs().getString("account","unknown"))){
            WebView child=accountPopup();
            if(child!=null)child.loadUrl("https://login.aliexpress.com/");
        }
    }
    WebView accountPopup(){
        if(accountWindow!=null || isFinishing() || isDestroyed())return null;
        WebView child=new WebView(this);
        configureAccountWindow(child);
        child.getSettings().setSupportMultipleWindows(false);
        child.setWebViewClient(accountClient());
        Dialog window=new Dialog(this,android.R.style.Theme_Material_Light_NoActionBar);
        LinearLayout root=new LinearLayout(this);frame(root);
        LinearLayout bar=strip(root);
        TextView host=label(bar,"AliExpress",14,ink,true);stretch(host);
        host.setTextDirection(View.TEXT_DIRECTION_LTR);
        host.setSingleLine(true);host.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        child.setTag(host);
        browserAction(bar,R.drawable.browser_back,"חזרה",()->{if(child.canGoBack())child.goBack();else window.dismiss();});
        browserAction(bar,R.drawable.browser_refresh,"רענון",child::reload);
        browserAction(bar,R.drawable.browser_done,"סיום ובדיקת חיבור",()->{window.dismiss();closeLogin();});
        Button close=quiet(bar,"×",0,window::dismiss);
        close.setTextSize(23);close.setContentDescription("סגירה");
        close.setLayoutParams(new LinearLayout.LayoutParams(dp(44),dp(48)));
        root.addView(child,new LinearLayout.LayoutParams(-1,0,1));
        window.setContentView(root);
        window.setOnDismissListener(ignored->{
            accountWindow=null;
            CookieManager.getInstance().flush();
            child.stopLoading();root.removeView(child);child.destroy();
            if(!closingSite && !isFinishing() && !isDestroyed() && login!=null){
                login.loadUrl(Collector.PAGE);
            }
        });
        accountWindow=window;window.show();
        return child;
    }

    void displaySiteHost(String url){
        if(siteHost==null)return;
        String host=Collector.allowed(url)?android.net.Uri.parse(url).getHost():null;
        boolean secure=host!=null && url.equals(login.getUrl()) && login.getCertificate()!=null && login.getProgress()==100;
        siteHost.setCompoundDrawables(secure?icon(R.drawable.browser_lock,accent,13):null,null,null,null);
        siteHost.setText(host==null?"…":host);
        siteHost.setContentDescription((host==null?"":host+" · ")+"חזרה לראש העמוד");
    }
    void loadProgress(int value){
        siteProgress.setProgress(value);
        siteProgress.setVisibility(value>=100?View.INVISIBLE:View.VISIBLE);
    }
    void setBarHidden(boolean hide,boolean animate){
        hide=hide && expandedSite;
        if(siteHeader==null || (barHidden==hide && animate))return;
        if(barMotion!=null){barMotion.cancel();barMotion=null;}
        barHidden=hide;
        scrollTravel=0;
        final LinearLayout header=siteHeader;
        final LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)header.getLayoutParams();
        int end=hide?-header.getHeight():0;
        if(!animate || end==lp.topMargin){
            lp.topMargin=end;header.setLayoutParams(lp);return;
        }
        barMotion=android.animation.ValueAnimator.ofInt(lp.topMargin,end);
        barMotion.setDuration(170);
        barMotion.setInterpolator(new android.view.animation.DecelerateInterpolator());
        barMotion.addUpdateListener(a->{
            lp.topMargin=(Integer)a.getAnimatedValue();
            header.setLayoutParams(lp);
        });
        barMotion.start();
    }
    void watchSiteScroll(WebView page){
        page.setOnScrollChangeListener((v,x,y,oldX,oldY)->{
            if(!expandedSite || login!=v || y==oldY)return;
            // Resizing the viewport at the bottom can itself lower scrollY.
            if(barMotion!=null && barMotion.isRunning())return;
            if(y<=0){setBarHidden(false,true);scrollTravel=0;return;}
            int dy=y-oldY;
            if((dy<0)!=(scrollTravel<0))scrollTravel=0;
            scrollTravel+=dy;
            if(scrollTravel>=dp(24) && y>dp(24))setBarHidden(true,true);
            else if(scrollTravel<=-dp(10))setBarHidden(false,true);
        });
        // Inner scrolling lists do not always change the outer WebView scrollY.
        // Use screen coordinates so changing the header height cannot reverse the gesture.
        page.setOnTouchListener((v,event)->{
            int action=event.getActionMasked();
            if(!expandedSite || login!=v)return false;
            float x=event.getRawX(),y=event.getRawY();
            if(action==MotionEvent.ACTION_DOWN || event.getPointerCount()!=1){
                gestureX=x;gestureY=y;
            }else if(action==MotionEvent.ACTION_MOVE){
                float travel=gestureY-y;
                if(Math.abs(travel)>Math.abs(x-gestureX)*1.4f &&
                    (travel>=dp(32) || travel<=-dp(12))){
                    setBarHidden(travel>0,true);
                    gestureX=x;gestureY=y;
                }
            }
            return false;
        });
    }
    void expandSite(boolean expanded){
        expandedSite=expanded;
        setBarHidden(false,false);
        siteExpand.setImageResource(expanded?R.drawable.browser_collapse:R.drawable.browser_expand);
        String description=expanded?"הצגת סרגל הניווט":"הרחבת האתר";
        siteExpand.setContentDescription(description);
        if(android.os.Build.VERSION.SDK_INT>=26)siteExpand.setTooltipText(description);
        final View nav=siteNav,line=siteDivider;
        nav.animate().cancel();
        if(expanded){
            nav.animate().alpha(0f).translationY(nav.getHeight()).setDuration(160).withEndAction(()->{
                if(nav==siteNav && expandedSite){nav.setVisibility(View.GONE);line.setVisibility(View.GONE);}
            }).start();
        }else{
            nav.setVisibility(View.VISIBLE);line.setVisibility(View.VISIBLE);
            nav.animate().alpha(1f).translationY(0f).setDuration(160).start();
        }
    }
    void configureAccountWindow(WebView view){
        Collector.configure(view);
        CookieManager.getInstance().setAcceptThirdPartyCookies(view,true);
        view.getSettings().setSupportMultipleWindows(true);
        view.setWebChromeClient(new WebChromeClient(){
            @Override public void onProgressChanged(WebView page,int value){
                if(page==login){loadProgress(value);if(value==100)displaySiteHost(page.getUrl());}
            }
            @Override public boolean onCreateWindow(WebView opener,boolean dialog,boolean userGesture,android.os.Message result){
                if(!userGesture || opener!=login || !Collector.allowed(opener.getUrl()))return false;
                WebView child=accountPopup();
                if(child==null)return false;
                ((WebView.WebViewTransport)result.obj).setWebView(child);result.sendToTarget();
                return true;
            }
            @Override public void onCloseWindow(WebView closing){
                if(closing!=login && accountWindow!=null && closing.getTag() instanceof TextView)accountWindow.dismiss();
            }
        });
    }

    int siteReloads, sitePoll;
    String siteWallet;
    final PageRecovery siteLoading=new PageRecovery();
    int lastSiteCount=-1;
    long siteOpened;
    void watchCoins(WebView page,int token,long blankSince){
        if(login!=page || token!=sitePoll || !Collector.coinPage(page.getUrl()))return;
        if(siteWallet==null){
            try(java.io.BufferedReader in=new java.io.BufferedReader(new java.io.InputStreamReader(getAssets().open("wallet.js"),"UTF-8"))){
                StringBuilder js=new StringBuilder(); String line;
                while((line=in.readLine())!=null)js.append(line).append('\n');
                siteWallet=Collector.inspection(this,js.toString());
            }catch(java.io.IOException ignored){return;}
        }
        String url=page.getUrl();
        page.evaluateJavascript(siteWallet,json->{
            if(login!=page || token!=sitePoll || !url.equals(page.getUrl()))return;
            long now=android.os.SystemClock.elapsedRealtime();
            long since=0;
            try{
                org.json.JSONObject read=new org.json.JSONObject(json==null?"":json);
                siteLoading.observe(now,page.getProgress(),read.optInt("frames",-1));
                if(read.optBoolean("blank")){
                    since=blankSince==0?now:blankSince;
                    if(now-since>=PageRecovery.LOAD_GRACE_MS && siteLoading.remaining(now)==0 && siteReloads<5){
                        siteReloads++;
                        Collector.capture(page,"לשונית האתר · לפני רענון "+siteReloads);
                        page.reload();return;
                    }
                }
                org.json.JSONObject data=read.optJSONObject("wallet");
                int count=data==null?-1:data.optInt("balance",-1);
                if(count>=0){
                    // A parked tab may still show the balance from before a background credit.
                    boolean fresh=siteOpened>=prefs().getLong("balanceAt",0) ||
                        (lastSiteCount>=0 && count!=lastSiteCount) || count==prefs().getInt("balance",-1);
                    lastSiteCount=count;
                    if(fresh){
                        if(count>0 && siteOpened>=prefs().getLong("accountAt",0))Collector.accountOnline(getApplicationContext());
                        Collector running=Collector.current;
                        if(running!=null)running.fromSite(data);
                        else Collector.saveSnapshot(getApplicationContext(),data,count);
                    }
                }
            }catch(org.json.JSONException ignored){}
            long next=since;
            page.postDelayed(()->watchCoins(page,token,next),2000);
        });
    }

    WebViewClient accountClient(){
        return new Collector.Guard(){
            boolean failed, retriedCoins;
            void accountFallback(WebView view){
                recordFailure();
                if(view.getTag() instanceof TextView && !retriedCoins){
                    retriedCoins=true;
                    view.post(()->{
                        if(accountWindow!=null && view.getParent()!=null){
                            Toast.makeText(Home.this,"עמוד הכניסה לא נטען · פותח את עמוד המטבעות",Toast.LENGTH_SHORT).show();
                            view.loadUrl(Collector.PAGE);
                        }
                    });
                }
            }
            boolean blocked(WebView view,String url){
                if(url==null)return true;
                if(url.startsWith("intent:")){
                    try{
                        Intent parsed=Intent.parseUri(url,Intent.URI_INTENT_SCHEME);
                        String fallback=parsed.getStringExtra("browser_fallback_url");
                        if(!Collector.allowed(fallback))fallback=parsed.getDataString();
                        if(Collector.allowed(fallback) && !fallback.equals(view.getUrl())){
                            view.loadUrl(fallback);return true;
                        }
                    }catch(java.net.URISyntaxException | RuntimeException ignored){}
                }
                if(Collector.allowed(url) || "about:blank".equals(url))return false;
                String host=android.net.Uri.parse(url).getHost();
                if(view==login && accountWindow==null && Collector.allowed(view.getUrl()) &&
                        ("out".equals(prefs().getString("account","")) || "login.aliexpress.com".equals(android.net.Uri.parse(view.getUrl()).getHost()))){
                    Toast.makeText(Home.this,"הקישור לא נתמך · אפשר לפתוח חלון כניסה דרך כפתור החשבון",Toast.LENGTH_LONG).show();
                    return true;
                }
                Toast.makeText(Home.this,"המעבר מדף ההתחברות נחסם"+(host==null?"":" · "+host),Toast.LENGTH_LONG).show();
                return true;
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view,String url){return blocked(view,url);}
            @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){
                return request.isForMainFrame() && blocked(view,request.getUrl().toString());
            }
            @Override public void onPageStarted(WebView view,String url,android.graphics.Bitmap icon){failed=false;
                if(view.getTag() instanceof TextView)((TextView)view.getTag()).setText(
                    Collector.allowed(url)?android.net.Uri.parse(url).getHost():"…");
                if(view==login){
                    setBarHidden(false,false);
                    displaySiteHost(url);loadProgress(1);
                    siteOpened=System.currentTimeMillis();
                    lastSiteCount=-1;
                    siteLoading.loading(android.os.SystemClock.elapsedRealtime());
                    int token=++sitePoll;
                    view.postDelayed(()->watchCoins(view,token,0),2000);
                }
            }
            @Override public void onReceivedError(WebView view,android.webkit.WebResourceRequest req,android.webkit.WebResourceError error){
                if(req.isForMainFrame())accountFallback(view);
            }
            @Override public void onReceivedHttpError(WebView view,android.webkit.WebResourceRequest req,android.webkit.WebResourceResponse response){
                if(req.isForMainFrame() && response.getStatusCode()>=400)accountFallback(view);
            }
            void recordFailure(){failed=true;prefs().edit().putBoolean("siteOpenFailed",true).apply();}
            @Override public void doUpdateVisitedHistory(WebView view,String url,boolean reload){browserButtons();}
            @Override public void onPageFinished(WebView view,String url){
                if(view==login){browserButtons();loadProgress(100);}
                if(!failed && Collector.allowed(url)){CookieManager.getInstance().flush();prefs().edit().putBoolean("siteOpenFailed",false).apply();}
            }
        };
    }

    ImageButton browserAction(LinearLayout toolbar,int icon,String title,Runnable click){
        ImageButton button=new ImageButton(this);
        button.setContentDescription(title);
        if(android.os.Build.VERSION.SDK_INT>=26)button.setTooltipText(title);
        button.setImageResource(icon);
        int[][] states={{-android.R.attr.state_enabled},{}};
        button.setImageTintList(new ColorStateList(states,new int[]{night?0xff78727a:0xffa89ca0,accent}));
        button.setScaleType(ImageView.ScaleType.CENTER);
        StateListDrawable bg=new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_focused},shape(surface,accent));
        bg.addState(new int[]{},new ColorDrawable(surface));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(night?0x44ff939d:0x22aa172c),bg,null));
        button.setOnClickListener(v->click.run());
        int width=Math.min(dp(48),Math.max(dp(32),(dp(getResources().getConfiguration().screenWidthDp)-dp(104))/6));
        button.setPadding(0,0,0,0);
        toolbar.addView(button,new LinearLayout.LayoutParams(width,dp(48)));
        return button;
    }

    void openLogin() {
        if(login!=null)return;
        keyTimer.removeCallbacks(checkAfterSite);
        enter(Screen.SITE);
        LinearLayout box=new LinearLayout(this);frame(box);displayTab(box,1);
        expandedSite=false;barHidden=false;scrollTravel=0;
        siteHeader=new LinearLayout(this);siteHeader.setOrientation(LinearLayout.VERTICAL);
        box.addView(siteHeader,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout toolbar=new LinearLayout(this);toolbar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);toolbar.setBackgroundColor(surface);siteHeader.addView(toolbar);
        browserBack=browserAction(toolbar,R.drawable.browser_back,"חזרה",()->{if(login.canGoBack())login.goBack();});
        browserForward=browserAction(toolbar,R.drawable.browser_forward,"קדימה",()->{if(login.canGoForward())login.goForward();});
        siteHost=new TextView(this);
        siteHost.setGravity(Gravity.CENTER);siteHost.setSingleLine(true);
        siteHost.setCompoundDrawablePadding(dp(3));
        siteHost.setTextDirection(View.TEXT_DIRECTION_LTR);
        siteHost.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        siteHost.setTypeface(design.font);siteHost.setTextColor(ink);siteHost.setTextSize(12);
        siteHost.setPadding(dp(4),0,dp(4),0);
        siteHost.setBackground(design.selectable(design.color(R.attr.coinRaised),dp(17)));
        siteHost.setFocusable(true);
        siteHost.setOnClickListener(v->{if(login!=null){login.pageUp(true);login.scrollTo(0,0);}});
        toolbar.addView(siteHost,new LinearLayout.LayoutParams(0,dp(34),1));
        browserAction(toolbar,R.drawable.browser_refresh,"רענון",()->login.reload());
        siteExpand=browserAction(toolbar,R.drawable.browser_expand,"הרחבת האתר",()->expandSite(!expandedSite));
        browserAction(toolbar,R.drawable.browser_done,"סיום ובדיקה",this::closeLogin);
        themeButton(toolbar,true);
        siteProgress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        siteProgress.setIndeterminate(false);siteProgress.setMax(100);
        siteProgress.setProgressTintList(ColorStateList.valueOf(accent));
        siteProgress.setProgressBackgroundTintList(ColorStateList.valueOf(edge));
        siteHeader.addView(siteProgress,new LinearLayout.LayoutParams(-1,dp(2)));
        loadProgress(1);
        if(parkedSite!=null && (prefs().getBoolean("siteOpenFailed",false) || CollectionState.read(this).needsAccount())){
            parkedSite.destroy();parkedSite=null;
        }
        if(parkedSite!=null){
            login=parkedSite;parkedSite=null;box.addView(login,new LinearLayout.LayoutParams(-1,0,1));
            watchSiteScroll(login);login.onResume();browserButtons();
            WebView restored=login;watchCoins(login,++sitePoll,0);
            loadProgress(restored.getProgress());
            return;
        }
        siteReloads=0;login=new WebView(this);watchSiteScroll(login);configureAccountWindow(login);login.setWebViewClient(accountClient());
        box.addView(login,new LinearLayout.LayoutParams(-1,0,1));String state=prefs().getString("account","unknown");
        String url=state.equals("verify") && Collector.allowed(Collector.recovery)?Collector.recovery:Collector.PAGE;
        // Start on Coins so the site creates its own sign-in session and return URL.
        browserButtons();login.loadUrl(url);login.requestFocus();
    }
    void closeLogin() {
        CookieManager.getInstance().flush();

        if(guideLogin){
            exitGuide();
            if(Collector.current==null)checkAfterSite.run();
            return;
        }
        dashboard();checkAfterSite.run();
    }
    public void onBackPressed(){if(screen==Screen.HISTORY && historySection!=0){selectHistory(0);return;}if(login!=null){if(expandedSite)expandSite(false);else if(login.canGoBack())login.goBack();else if(guideLogin)guide(SIGN_IN,replayGuide);else dashboard();return;}if(guideStep>=0){if(guideStep>0)guide(guideStep-1,replayGuide);else exitGuide();return;}if(screen==Screen.SETTINGS || screen==Screen.HISTORY){dashboard();return;}super.onBackPressed();}
    void focusPrimary(){
        if(screen==Screen.HOME && collect!=null && collect.getVisibility()==View.GONE)walletRefresh.requestFocus();
        else if(collect!=null)collect.requestFocus();
    }
    public boolean dispatchKeyEvent(KeyEvent e) {
        if(accountWindow!=null)return super.dispatchKeyEvent(e);
        if(screen==Screen.GUIDE && (e.getKeyCode()==KeyEvent.KEYCODE_DPAD_LEFT || e.getKeyCode()==KeyEvent.KEYCODE_DPAD_RIGHT)){
            if(e.getAction()==KeyEvent.ACTION_DOWN && e.getRepeatCount()==0)moveGuide(e.getKeyCode()==KeyEvent.KEYCODE_DPAD_LEFT?1:-1);
            return true;
        }
        if(screen==Screen.HISTORY && column!=null && column.getParent() instanceof ScrollView && (e.getKeyCode()==KeyEvent.KEYCODE_2 || e.getKeyCode()==KeyEvent.KEYCODE_8)){
            if(e.getAction()==KeyEvent.ACTION_DOWN)((ScrollView)column.getParent()).smoothScrollBy(0,dp(e.getKeyCode()==KeyEvent.KEYCODE_2?-90:90));
            return true;
        }
        if(screen==Screen.HOME && e.getKeyCode()==KeyEvent.KEYCODE_5){
            if(e.getAction()==KeyEvent.ACTION_DOWN && e.getRepeatCount()==0){
                heldFive=false;keyTimer.postDelayed(longFive,ViewConfiguration.getLongPressTimeout());
            }else if(e.getAction()==KeyEvent.ACTION_UP){
                keyTimer.removeCallbacks(longFive);
                if(!heldFive && !e.isCanceled()){View v=getCurrentFocus();if(v!=null)v.performClick();else focusPrimary();}
                heldFive=false;
            }
            return true;
        }
        if(screen==Screen.SETTINGS && login==null && ((retryHours!=null && retryHours.hasFocus()) || (offlineHoursBar!=null && offlineHoursBar.hasFocus())) &&
                (e.getKeyCode()==KeyEvent.KEYCODE_4 || e.getKeyCode()==KeyEvent.KEYCODE_6)){
            if(e.getAction()==KeyEvent.ACTION_DOWN){
                int delta=e.getKeyCode()==KeyEvent.KEYCODE_6?1:-1;
                SeekBar bar=offlineHoursBar.hasFocus()?offlineHoursBar:retryHours;
                int value=Math.max(0,Math.min(12,bar.getProgress()+delta));
                bar.setProgress(value);
                if(bar==offlineHoursBar)OfflineRetry.configure(this,value);else saveRetryHours(value);
            }
            return true;
        }
        if(login==null && (e.getKeyCode()==KeyEvent.KEYCODE_2 || e.getKeyCode()==KeyEvent.KEYCODE_8 || e.getKeyCode()==KeyEvent.KEYCODE_5)){
            if(e.getAction()==KeyEvent.ACTION_DOWN){
                View v=getCurrentFocus();
                if(v==null){if(collect!=null)focusPrimary();else if(screen==Screen.GUIDE)moveGuide(1);}
                else if(e.getKeyCode()==KeyEvent.KEYCODE_5){if(e.getRepeatCount()==0)v.performClick();}
                else {View next=v.focusSearch(e.getKeyCode()==KeyEvent.KEYCODE_2?View.FOCUS_UP:View.FOCUS_DOWN);if(next!=null)next.requestFocus();}
            }return true;
        }return super.dispatchKeyEvent(e);
    }
}
