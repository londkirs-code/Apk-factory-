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
import java.text.DateFormat;
import java.util.Date;

public class Home extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener {
    final int forest=0xff153e37, ink=0xff173c34, paper=0xfff6f7f2, gold=0xfff5cc84;
    LinearLayout column, card;
    TextView status, time;
    Button auto, collect;
    WebView login;
    int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    public void onCreate(Bundle state) { super.onCreate(state); dashboard(); }
    public void onResume() { super.onResume(); Collector.prefs(this).registerOnSharedPreferenceChangeListener(this); refresh(); }
    public void onPause() { Collector.prefs(this).unregisterOnSharedPreferenceChangeListener(this); super.onPause(); }
    public void onSharedPreferenceChanged(SharedPreferences prefs,String key) { refresh(); }
    GradientDrawable shape(int color,int stroke) {
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(16));
        if(stroke!=0) d.setStroke(dp(3),stroke);
        return d;
    }
    void frame(LinearLayout layout) {
        layout.setFitsSystemWindows(true);
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); layout.setOrientation(1);
        layout.setBackgroundColor(paper);
    }
    TextView label(LinearLayout parent,String text,int size,int color,boolean bold) {
        TextView t=new TextView(this); t.setText(text); t.setTextSize(size); t.setTextColor(color);
        if(bold) t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        t.setGravity(Gravity.START); parent.addView(t); return t;
    }
    Button action(LinearLayout parent,String title,boolean primary,Runnable click) {
        Button b=new Button(this); b.setText(title); b.setAllCaps(false); b.setTextSize(16);
        b.setTextColor(primary ? -1 : ink); b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        StateListDrawable bg=new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_pressed},shape(primary?0xff255d50:0xffcadecb,0));
        bg.addState(new int[]{android.R.attr.state_focused},shape(primary?forest:0xffffedd0,0xffbb7625));
        bg.addState(new int[]{},shape(primary?forest:-1,0));
        b.setBackgroundTintList(null); b.setBackground(bg); b.setMinHeight(dp(46)); b.setOnClickListener(v->click.run());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.topMargin=dp(8);parent.addView(b,lp);return b;
    }
    void dashboard() {
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(paper);scroll.setFitsSystemWindows(true);
        column=new LinearLayout(this);frame(column);column.setPadding(dp(16),dp(12),dp(16),dp(18));scroll.addView(column);setContentView(scroll);
        label(column,"כיס מטבעות",26,ink,true);
        card=new LinearLayout(this);card.setOrientation(1);card.setPadding(dp(16),dp(14),dp(16),dp(16));card.setBackground(shape(forest,0));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(12);column.addView(card,cp);
        label(card,"ALIEXPRESS   /   האיסוף היומי",13,gold,true);
        status=label(card,"",20,-1,true);status.setPadding(0,dp(8),0,dp(6));status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        time=label(card,"",13,0xffd4e5da,false);
        collect=action(column,"איסוף עכשיו",true,()->{
            if(Collector.current==null) { new Collector(this.getApplicationContext(),()->{ if(!isDestroyed()) refresh(); }).start(); refresh(); }
        });
        action(column,"כניסה לחשבון AliExpress",false,this::openLogin);
        auto=action(column,"",false,()->{
            boolean enabled=Collector.prefs(this).getBoolean("auto",false);
            if(!DailyJob.schedule(this,!enabled)) Toast.makeText(this,"התזמון לא נשמר",Toast.LENGTH_LONG).show();
            refresh();
        });
        action(column,"מה חדש · איסוף יומי",false,()->new AlertDialog.Builder(this).setTitle("מה חדש").setMessage("איסוף ידני או מתוזמן ברקע וממשק המותאם למקשי חצים, 2, 8 ואישור.").setPositiveButton("סגור",null).show());
        refresh();
    }
    void refresh() {
        if(status==null || login!=null)return;
        SharedPreferences p=Collector.prefs(this);
        status.setText(Collector.current==null?p.getString("status","מוכנים לאיסוף הראשון"):"בודק את עמוד המטבעות…");
        long last=p.getLong("last",0);time.setText(last==0?"בכניסה הראשונה יש להתחבר לחשבון":"בדיקה אחרונה · "+DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(last)));
        auto.setText(p.getBoolean("auto",false)?"איסוף ברקע   ·   פעיל":"איסוף ברקע   ·   כבוי");
    }
    void openLogin() {
        if(Collector.current!=null){Toast.makeText(this,"יש להמתין לסיום הבדיקה",Toast.LENGTH_SHORT).show();return;}
        LinearLayout box=new LinearLayout(this);frame(box);setContentView(box);box.setPadding(dp(6),0,dp(6),0);
        action(box,"חזרה לאיסוף",false,this::closeLogin);
        login=new WebView(this);Collector.configure(login);login.setWebViewClient(new Collector.Guard());
        box.addView(login,new LinearLayout.LayoutParams(-1,0,1));login.loadUrl(Collector.PAGE);login.requestFocus();
    }
    void closeLogin() {
        CookieManager.getInstance().flush();
        ((ViewGroup)login.getParent()).removeView(login);login.destroy();login=null;dashboard();
    }
    public void onBackPressed(){if(login!=null){closeLogin();return;}super.onBackPressed();}
    public boolean dispatchKeyEvent(KeyEvent e) {
        if(login==null && (e.getKeyCode()==KeyEvent.KEYCODE_2 || e.getKeyCode()==KeyEvent.KEYCODE_8 || e.getKeyCode()==KeyEvent.KEYCODE_5)){
            if(e.getAction()==KeyEvent.ACTION_DOWN){
                View v=getCurrentFocus();
                if(v==null)collect.requestFocus();
                else if(e.getKeyCode()==KeyEvent.KEYCODE_5){if(e.getRepeatCount()==0)v.performClick();}
                else {View next=v.focusSearch(e.getKeyCode()==KeyEvent.KEYCODE_2?View.FOCUS_UP:View.FOCUS_DOWN);if(next!=null)next.requestFocus();}
            }return true;
        }return super.dispatchKeyEvent(e);
    }
}
