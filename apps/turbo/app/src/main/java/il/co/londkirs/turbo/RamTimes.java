package il.co.londkirs.turbo;

import android.app.Dialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.view.*;
import android.widget.*;
import java.util.*;
import static il.co.londkirs.turbo.Core.*;

/** Daily shortcuts, displayed in local time. No alarm or background cleanup. */
final class RamTimes {
 static String key(int id){return Plans.key(id)+"window";}
 static int from(Context c,int id){return num(c,key(id)+"From",-1);}
 static int until(Context c,int id){return num(c,key(id)+"Until",-1);}
 static boolean active(int start,int end,int minute){
  if(start<0||start>=1440||end<0||end>=1440||start==end)return false;
  return start<end?minute>=start&&minute<end:minute>=start||minute<end;
 }
 static String clock(int minutes){return String.format(Locale.US,"%02d:%02d",minutes/60,minutes%60);}
 static String range(Home h,int id){return h.ltr(clock(from(h,id))+" – "+clock(until(h,id)));}
 static void edit(Home h,int id,Runnable refresh){
  int start=from(h,id),end=until(h,id);
  boolean night=id==4||RamProfiles.kind(h,id)==RamProfiles.NIGHT;
  int[] times={start>=0?start:night?1320:480,end>=0?end:night?420:1080};
  h.sheet("קיצור לפי שעות · "+h.planName(id),l->{
   Dialog d=(Dialog)l.getTag();
   h.add(l,h.label("בשעות האלה יופיע סמל להפעלה בלחיצה אחת בבית ובמסך פינוי RAM. הפינוי מתחיל רק בלחיצה.",14,h.muted,false),-2,5);
   LinearLayout fields=h.box(true);h.add(l,fields,-2,10);
   TextView hint=h.centered("",13,h.muted,false);
   Runnable explain=()->hint.setText(times[0]==times[1]?"בחרו שעות שונות":times[0]>times[1]?"עד למחרת · בכל יום":"בכל יום");
   for(int j=0;j<2;j++){
    int n=j;LinearLayout column=h.box(false);column.setBackground(h.shape(h.soft,14));h.pad(column,4,9);h.share(fields,column);
    String label=n==0?"החל מ־":"עד";
    h.add(column,h.centered(label,13,h.muted,false),-2,0);
    TextView value=h.centered(h.ltr(clock(times[n])),24,h.blue,true);h.add(column,value,-2,2);
    h.click(column,()->new TimePickerDialog(h,(picker,hour,minute)->{
     times[n]=hour*60+minute;value.setText(h.ltr(clock(times[n])));explain.run();
    },times[n]/60,times[n]%60,true).show());
   }
   h.add(l,hint,-2,8);explain.run();
   LinearLayout actions=h.box(true);h.add(l,actions,-2,10);
   actions.addView(h.btn("שמירה",true,()->{
    if(times[0]==times[1]){h.toast("בחרו שעות שונות");return;}
    h.p.edit().putInt(key(id)+"From",times[0]).putInt(key(id)+"Until",times[1]).apply();
    d.dismiss();refresh.run();
   }));
   h.share(actions,new View(h));
   if(start>=0)actions.addView(h.btn("הסרת הקיצור",false,()->{
    h.p.edit().remove(key(id)+"From").remove(key(id)+"Until").apply();d.dismiss();refresh.run();
   }));
  });
 }
 static void attach(Home h){
  LinearLayout box=h.box(false);h.add(h.page,box,-2,0);
  Runnable tick=new Runnable(){
   public void run(){
    box.removeAllViews();
    Calendar now=Calendar.getInstance();int minute=now.get(Calendar.HOUR_OF_DAY)*60+now.get(Calendar.MINUTE);
    for(int i=0;i<Plans.count(h);i++){
     int id=i;
     if(!active(from(h,id),until(h,id),minute))continue;
     int why=RamBoard.check(h,id);
     boolean ready=why==RamBoard.OK;
     LinearLayout row=h.line(box,Plans.icons[num(h,Plans.key(id)+"icon",id%8)],h.planName(id),
      "קיצור לשעה זו · "+range(h,id),ready?"ϟ  פינוי עכשיו":RamBoard.reasons[why],ready?()->{
       Calendar current=Calendar.getInstance();
       if(active(from(h,id),until(h,id),current.get(Calendar.HOUR_OF_DAY)*60+current.get(Calendar.MINUTE)))h.startWithAccess(id,true);
      }:null);
     if(!ready)RamBoard.disable(h,row);
    }
    if(box.isAttachedToWindow())box.postDelayed(this,60020-System.currentTimeMillis()%60000);
   }
  };
  box.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
   public void onViewAttachedToWindow(View v){v.removeCallbacks(tick);tick.run();}
   public void onViewDetachedFromWindow(View v){v.removeCallbacks(tick);}
  });
  tick.run();
 }
}
