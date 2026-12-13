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
    final long collected;
    WidgetDisplay(Context c){this(c,null,false);}
    WidgetDisplay(Context c,WidgetStatus sample,boolean preview){
        this.preview=preview;simulated=sample!=null;
        context=c;
        prefs=Collector.prefs(c);
        state=CollectionState.read(c);
        busy=sample!=null?sample==WidgetStatus.BUSY:state.mode==CollectionState.Mode.RUNNING;
        boolean open=DailyTime.open(now);
        pending=sample!=null?sample==WidgetStatus.READY:DailyTime.collectionDue(now,prefs.getLong("confirmedAt",0));
        boolean uncertain=state.needsAccount() || state.mode==CollectionState.Mode.UNCONFIRMED ||
            state.mode==CollectionState.Mode.LOAD_ERROR || state.mode==CollectionState.Mode.OFFLINE;
        status=sample!=null?sample:WidgetStatus.of(open,DailyTime.confirmedToday(prefs.getLong("confirmedAt",0),now),busy,uncertain);
        int day=DailyTime.dayNumber(now)+(open?0:1);
        int slot=day%3;
        int expected=prefs.getInt("forecastDate"+slot,-1)==day?prefs.getInt("forecastCoins"+slot,-1):-1;
        collected=prefs.getLong("confirmedAt",0);
        reward=sample!=null?(sample==WidgetStatus.UNKNOWN || sample==WidgetStatus.BUSY?-1:sample==WidgetStatus.DONE?(prefs.getInt("reward",-1)>0?prefs.getInt("reward",50):50):expected>0?expected:50):status==WidgetStatus.DONE?prefs.getInt("reward",-1):expected;
        action=sample!=null?status.action:busy?"פרטים":state.needsAccount()?"התחברות":!open && !Actions.done(c)?"רענון":status.action;
        caption=status.title;
        if(pending){icon=R.drawable.coin_ready;background=R.drawable.panel_ready;return;}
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
    private String clock(long t){
        return android.text.format.DateFormat.getTimeFormat(context).format(new Date(t));
    }
    private String detail(boolean small){
        if(status==WidgetStatus.UNKNOWN){
            if(simulated)return small?"":"אין אישור";
            if(state.needsAccount())return small?"חשבון":state.title;
            if(state.mode==CollectionState.Mode.OFFLINE)return "אין רשת";
            return small?"":"אין אישור";
        }
        if(status==WidgetStatus.BUSY)return small?"":"בודק באתר";
        if(reward<0)return status==WidgetStatus.DONE?clock(collected):"";
        return reward+(small?"":" מטבעות");
    }
    private void wallet(RemoteViews v,int size,int height){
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
            show(v,deltas[i],size==3 && WalletChange.showBadge(today[i],before[i]));
            if(!preview)v.setOnClickPendingIntent(cells[i],home);
        }
        boolean scanned=BonusJournal.day(now).equals(prefs.getString("offersDay",""));
        BonusTotals totals=BonusJournal.totals(prefs,now);
        boolean complete=scanned && prefs.getBoolean("offersComplete",false);
        String offers=!scanned?"הבונוסים טרם נבדקו":totals.rounds>0?
            (complete?"בונוסים":"סריקה חלקית")+" · עד "+totals.potential+" מטבעות":
            complete?"אין בונוסים נוספים":"הסריקה לא הושלמה";
        v.setTextViewText(R.id.offers,offers);
        long at=prefs.getLong("balanceAt",0);
        String updated=at==0?"טרם התקבלה יתרה":BonusJournal.day(at).equals(BonusJournal.day(now))?"עודכן ב־"+clock(at):"יתרה קודמת";
        if(prefs.getBoolean("walletPending",false))updated="ממתין לעדכון יתרה";
        int earned=BonusJournal.roundEarned(prefs,now);
        v.setTextViewText(R.id.freshness,WalletChange.since(now)+" · "+updated+(earned>0? " · בונוסים +"+earned:""));
        show(v,R.id.offers,size==3 && height>=112);
        show(v,R.id.freshness,size==3 && height>=132);
    }
    RemoteViews render(int width,int height){
        int size=WidgetStatus.layout(width,height);
        RemoteViews v=new RemoteViews(context.getPackageName(),size>=2?R.layout.wide_widget:size==1?R.layout.medium_widget:R.layout.collect_widget);
        v.setInt(R.id.panel,"setBackgroundResource",background);
        boolean small=size==0;
        String title=caption;
        if(status==WidgetStatus.DONE && size>=2)title+=" · "+(simulated?"10:05":clock(collected));
        if(status==WidgetStatus.UNKNOWN && !small)title="מצב לא ידוע";
        if(status==WidgetStatus.WAIT && small)title="ב־10:00";
        if(small && status==WidgetStatus.DONE)title="נאסף";
        if(pending)title="טרם נאסף";
        if(size==1 && width<132 && status==WidgetStatus.WAIT)title="ב־10:00";
        v.setTextViewText(R.id.caption,title);
        String points=detail(small);
        if(size==1 && width<128 && reward>=0)points=String.valueOf(reward);
        if(size==1 && height<65 && reward>=0 && width>=128){
            title+=" · "+reward;points="";v.setTextViewText(R.id.caption,title);
        }
        v.setTextViewText(R.id.points,points);
        show(v,R.id.points,!points.isEmpty());
        v.setImageViewResource(R.id.symbol,icon);
        if(small)show(v,R.id.symbol,height>=80);
        if(size==1)show(v,R.id.symbol,width>=128);
        boolean timer=status==WidgetStatus.WAIT && Build.VERSION.SDK_INT>=24;
        show(v,R.id.countdown,timer);
        if(timer){
            v.setChronometerCountDown(R.id.countdown,true);
            v.setChronometer(R.id.countdown,SystemClock.elapsedRealtime()+(simulated?1800000L:DailyTime.nextBoundary(now)-now),"%s",true);
        }else v.setChronometer(R.id.countdown,SystemClock.elapsedRealtime(),null,false);
        String button=action;
        if(size<2){
            if(action.equals("בדוק בונוסים"))button="בונוסים";
            if(action.equals("אסוף עכשיו"))button="אסוף";
            if(action.equals("בדוק עכשיו"))button="בדיקה";
        }
        v.setTextViewText(R.id.widget_action,button);
        show(v,R.id.widget_action,size>=2 || (!timer && (!small || height>=56 || points.isEmpty())));
        if(size>=2)wallet(v,size,height);
        if(size==1){
            show(v,R.id.compact_wallet,height>=82);
            v.setTextViewText(R.id.compact_wallet,"יתרה "+WalletChange.value(0,prefs.getInt("balance",-1))+
                " · רצף "+WalletChange.value(3,prefs.getInt("streak",-1)));
            if(!preview)v.setOnClickPendingIntent(R.id.compact_wallet,open("coins.WALLET",39));
        }
        if(Build.VERSION.SDK_INT<26){
            if(size>=2){
                for(int id:new int[]{R.id.val0,R.id.val1,R.id.val2,R.id.val3,R.id.unit0,R.id.unit1,R.id.unit2,R.id.unit3,
                        R.id.delta0,R.id.delta1,R.id.delta2,R.id.delta3,R.id.offers,R.id.freshness})
                    v.setTextViewTextSize(id,android.util.TypedValue.COMPLEX_UNIT_DIP,height<92?9:11);
            }
            for(int id:new int[]{R.id.caption,R.id.points,R.id.widget_action,R.id.countdown})
                v.setTextViewTextSize(id,android.util.TypedValue.COMPLEX_UNIT_DIP,height<60?9:small?11:height>=110?14:12);
        }
        if(preview)return v;
        PendingIntent click=state.needsAccount()?Actions.loginIntent(context):busy?open("coins.ATTEMPT",38):
            PendingIntent.getBroadcast(context,6,new Intent(context,CoinWidget.class).setAction(Actions.TAP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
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
