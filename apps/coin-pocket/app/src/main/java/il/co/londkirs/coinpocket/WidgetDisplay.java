package il.co.londkirs.coinpocket;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.os.*;
import android.view.View;
import android.widget.RemoteViews;
import java.util.*;

final class WidgetDisplay {
    final Context context;
    final SharedPreferences prefs;
    final long now=System.currentTimeMillis();
    final CollectionState state;
    final WidgetStatus status;
    final boolean busy,pending;
    final int reward;
    final int icon,background;
    final String action,caption;
    final boolean preview,simulated;
    final boolean confirmed;
    final int available;
    WidgetDisplay(Context c){this(c,null,false);}
    WidgetDisplay(Context c,WidgetStatus sample,boolean preview){this(c,sample,preview,false);}
    WidgetDisplay(Context c,WidgetStatus sample,boolean preview,boolean sampleBonus){
        this.preview=preview;simulated=sample!=null;
        context=c;
        prefs=Collector.prefs(c);
        state=CollectionState.read(c);
        busy=sample!=null?sample==WidgetStatus.BUSY:state.mode==CollectionState.Mode.RUNNING;
        boolean open=DailyTime.open(now);
        pending=sample!=null?sample==WidgetStatus.READY:DailyTime.collectionDue(now,prefs.getLong("confirmedAt",0));
        boolean uncertain=state.needsAccount() || state.mode==CollectionState.Mode.UNCONFIRMED ||
            state.mode==CollectionState.Mode.LOAD_ERROR || state.mode==CollectionState.Mode.OFFLINE;
        confirmed=simulated?sample==WidgetStatus.DONE:DailyTime.confirmedToday(prefs.getLong("confirmedAt",0),now);
        status=simulated?sample:busy?WidgetStatus.BUSY:uncertain?WidgetStatus.UNKNOWN:
            WidgetStatus.of(open,confirmed,false,false);
        int day=DailyTime.dayNumber(now)+(pending?0:1);
        int slot=day%3;
        int expected=prefs.getInt("forecastDate"+slot,-1)==day?prefs.getInt("forecastCoins"+slot,-1):-1;
        if(expected<0 && prefs.getInt("extraForecastDate",-1)==day)expected=prefs.getInt("extraForecastCoins",-1);
        reward=simulated && expected<=0?50:expected;
        // A zero or stale scan is never an invitation to run bonus tasks.
        available=simulated?(sampleBonus?10:0):confirmed && !busy && !uncertain &&
            prefs.getBoolean("offersComplete",false)?BonusJournal.totals(prefs,now).potential:0;
        action=status==WidgetStatus.READY?"אסוף עכשיו":available>0?"אסוף בונוסים":
            status==WidgetStatus.UNKNOWN?(!simulated && state.needsAccount()?"התחברות":"בדוק עכשיו"):"";
        caption=status.title;
        
        switch(status){
            case DONE: icon=R.drawable.coin_done;background=R.drawable.panel_done;break;
            case READY: icon=R.drawable.coin_ready;background=R.drawable.panel_ready;break;
            case WAIT: icon=R.drawable.coin_wait;background=R.drawable.panel_wait;break;
            case BUSY: icon=R.drawable.coin_busy;background=R.drawable.panel_busy;break;
            default: icon=R.drawable.coin_unknown;background=R.drawable.panel_unknown;
        }
    }
    private PendingIntent open(String target,int code){
        Intent i=new Intent(context,Home.class).setAction(target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(context,code,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    private static void show(RemoteViews v,int id,boolean on){
        v.setViewVisibility(id,on?View.VISIBLE:View.GONE);
    }
    private int px(int dp){return Math.round(dp*context.getResources().getDisplayMetrics().density);}
    private String heading(boolean tiny,boolean full){
        switch(status){
            case READY:return tiny?"זמין כעת":full?"האיסוף זמין · עד הסבב הבא":"זמין · עד האיפוס";
            case BUSY:return tiny?"בבדיקה":full?"בבדיקה · הסבב הבא ב־10:00":"בבדיקה · 10:00";
            case UNKNOWN:return tiny?"לא ידוע":full?"מצב לא ידוע · הסבב הבא ב־10:00":"לא ידוע · 10:00";
            case DONE:return tiny?"✓ 10:00":full?"✓  האיסוף הבא ב־10:00":"✓ הבא ב־10:00";
            default:return tiny?"ב־10:00":full?"האיסוף הבא ב־10:00":"איסוף ב־10:00";
        }
    }
    private String button(boolean tiny,boolean full){
        if(status==WidgetStatus.READY)return (tiny?"אסוף":action)+(reward>0 && !tiny?" · "+reward:"");
        if(available>0)return (tiny?"בונוסים":action)+(tiny?"":" · עד "+available);
        return tiny && status==WidgetStatus.UNKNOWN?"בדיקה":action;
    }
    private void wallet(RemoteViews v,int size,int width,int height){
        if(!preview)WalletDays.seed(prefs);
        int date=WalletChange.day(now);
        long[] today=WalletDays.read(prefs,date),before=WalletDays.read(prefs,date-1);
        long coins=prefs.getInt("balance",-1);
        long[] last={coins,WalletChange.agorot(prefs.getString("worth","")),coins,prefs.getInt("streak",-1)};
        int[] values={R.id.val0,R.id.val1,R.id.val2,R.id.val3};
        int[] deltas={R.id.delta0,R.id.delta1,R.id.delta2,R.id.delta3};
        int[] cells={R.id.stat0,R.id.stat1,R.id.stat2,R.id.stat3};
        PendingIntent home=preview?null:open("coins.WALLET",39);
        for(int i=0;i<4;i++){
            long value=today[i];
            if(value<0 && (i!=1 || today[0]<0 || today[0]==coins))value=last[i];
            v.setTextViewText(values[i],WalletChange.value(i,value));
            String change=WalletChange.delta(i,today[i],before[i]);
            v.setTextViewText(deltas[i],change);
            v.setTextColor(deltas[i],change.startsWith("+")?0xffa2ffd7:change.startsWith("−")?0xffffb4b7:0xffe5ded9);
            show(v,deltas[i],size>=3 && WalletChange.showBadge(today[i],before[i]));
            if(!preview)v.setOnClickPendingIntent(cells[i],home);
        }
        int daily=confirmed?prefs.getInt("reward",-1):0;
        long total=simulated?(confirmed?111:0):WalletDays.collected(prefs,now,daily,BonusJournal.roundEarned(prefs,now));
        String summary=total>0?(confirmed?"✓  ":"")+"נאספו "+total+" מטבעות בסבב":
            confirmed?"✓  האיסוף היומי אושר":"";
        if(status==WidgetStatus.READY)summary="האיסוף היומי טרם אושר";
        if(status==WidgetStatus.BUSY)summary="הבדיקה מתבצעת · לחצו לפרטים";
        if(status==WidgetStatus.UNKNOWN)summary=simulated?"טרם התקבל אישור":state.title;
        boolean footer=!summary.isEmpty() && height>=(size==4?235:150);
        show(v,R.id.footer_rule,footer);show(v,R.id.freshness,footer);
        v.setTextViewText(R.id.freshness,summary);
        // Keep value, label and change together even when the launcher gives excess height.
        int spare=Math.max(0,(height-10)/(size==4?4:3)-73)/2;
        v.setViewPadding(R.id.stats0,0,px(spare),0,px(spare));
        if(size==4)v.setViewPadding(R.id.stats1,0,px(spare),0,px(spare));
        if(Build.VERSION.SDK_INT<26){
            for(int i=0;i<4;i++){
                v.setTextViewTextSize(values[i],1,Math.min(16,width/(size==4?10:21)));
                v.setTextViewTextSize(deltas[i],1,10);
            }
            for(int id:new int[]{R.id.unit0,R.id.unit1,R.id.unit2,R.id.unit3,R.id.freshness})v.setTextViewTextSize(id,1,10);
        }
    }
    RemoteViews render(int width,int height){
        int size=WidgetStatus.layout(width,height);
        boolean tiny=size==0,full=size>=2;
        int layout=size==4?R.layout.tall_widget:full?R.layout.wide_widget:tiny?R.layout.collect_widget:R.layout.medium_widget;
        RemoteViews v=new RemoteViews(context.getPackageName(),layout);
        v.setInt(R.id.panel,"setBackgroundResource",background);
        boolean compact=size==1 && height>=80;
        boolean active=!action.isEmpty();
        String heading=heading(tiny,full);
        if(available>0 && full && reward>0)heading="הבא ב־10:00 · "+reward+" מטבעות";
        v.setTextViewText(R.id.caption,heading);
        long left=simulated?32572000L:Math.max(0,DailyTime.nextBoundary(now)-now);
        if(Build.VERSION.SDK_INT>=24){
            v.setChronometerCountDown(R.id.countdown,true);
            v.setChronometer(R.id.countdown,SystemClock.elapsedRealtime()+left,"%s",true);
        }else{
            show(v,R.id.countdown,false);show(v,R.id.fallback_time,true);
            v.setTextViewText(R.id.fallback_time,status==WidgetStatus.READY?"זמין כעת":"10:00");
        }
        String points=reward>0?reward+(tiny?"":full?" מטבעות צפויים":" מטבעות"):tiny?"—":"ממתין לתחזית";
        v.setTextViewText(R.id.points,points);
        show(v,R.id.points,!active);
        v.setTextViewText(R.id.widget_action,button(tiny,full));
        show(v,R.id.widget_action,active);
        int cap=size==4?380:full?285:190;
        int margin=Math.max(0,(height-cap)/2);
        {
            int y=px(margin+(tiny?3:5)),x=px(tiny?3:5);
            v.setViewPadding(R.id.panel,x,y,x,y);
            height-=margin*2;
        }
        int slot=(int)((height-(tiny?6:10))*(size==4?.122f:full?.171f:compact?.25f:.32f));
        int inset=Math.max(0,(slot-34)/2);
        v.setViewPadding(R.id.action_slot,0,px(inset),0,px(inset));
        if(full)wallet(v,size,width,height);
        if(size==1){
            show(v,R.id.compact_rule,compact);show(v,R.id.compact_wallet,compact);
            v.setTextViewText(R.id.compact_wallet,"יתרה "+WalletChange.value(0,prefs.getInt("balance",-1))+
                " · רצף "+WalletChange.value(3,prefs.getInt("streak",-1)));
            if(!preview)v.setOnClickPendingIntent(R.id.compact_wallet,open("coins.WALLET",39));
        }
        if(Build.VERSION.SDK_INT<26){
            for(int id:new int[]{R.id.caption,R.id.points,R.id.widget_action})
                v.setTextViewTextSize(id,1,tiny?9:full?12:10);
            v.setTextViewTextSize(R.id.countdown,1,Math.min(width/5,Math.min(30,height/5)));
            if(size==1)v.setTextViewTextSize(R.id.compact_wallet,1,10);
        }
        if(preview)return v;
        PendingIntent click=busy?open("coins.ATTEMPT",38):state.needsAccount()?Actions.loginIntent(context):
            !active?open("coins.WALLET",39):PendingIntent.getBroadcast(context,6,new Intent(context,CoinWidget.class)
                .setAction(Actions.TAP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        v.setOnClickPendingIntent(R.id.panel,click);
        v.setOnClickPendingIntent(R.id.widget_action,click);
        return v;
    }
    boolean publish(){
        AppWidgetManager manager=AppWidgetManager.getInstance(context);
        Class<?>[] providers={CoinWidget.class,MediumWidget.class,WideWidget.class};
        int[] widths={52,116,260};
        boolean any=false;
        for(int i=0;i<providers.length;i++){
            for(int id:manager.getAppWidgetIds(new ComponentName(context,providers[i]))){
                any=true;
                Bundle b=manager.getAppWidgetOptions(id);
                int w=b.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
                int h=b.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
                if(context.getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE){
                    w=b.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH);
                    h=b.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT);
                }
                manager.updateAppWidget(id,render(w>0?w:widths[i],h>0?h:i==2?120:58));
            }
        }
        return any;
    }
}
