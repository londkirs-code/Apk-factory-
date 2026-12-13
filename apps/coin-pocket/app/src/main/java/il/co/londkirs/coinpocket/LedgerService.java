package il.co.londkirs.coinpocket;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

public final class LedgerService extends Service {
    static LedgerSync active;
    private static final String CHANNEL="ledger_scan";
    static final String OPEN="coins.LEDGER";
    static final int ID=71;
    private final android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());
    private Notification.Builder notice;
    private boolean queued;
    private final Runnable publish=()->{
        queued=false;
        if(active!=null && active.running && notice!=null)
            getSystemService(NotificationManager.class).notify(ID,progress());
    };
    private Notification progress(){
        String status=active.rows.isEmpty()?active.status:"נקראו "+active.rows.size()+" תנועות";
        return notice.setContentTitle("בדיקת היסטוריה · "+active.names[active.section])
            .setContentText(status).setStyle(new Notification.BigTextStyle().bigText(active.status+
                (active.rows.isEmpty() || active.status.contains("תנועות")?"":"\n"+status))).build();
    }
    private void changed(){
        if(active==null)return;
        if(active.running){
            if(!queued){queued=true;handler.postDelayed(publish,600);}
        }else{
            handler.removeCallbacks(publish);queued=false;
            Collector.prefs(this).edit().remove("ledgerRunning").apply();
            stopForeground(true);
            stopSelf();
        }
    }
    private static final String STOP="coins.STOP_HISTORY";

    @Override public IBinder onBind(Intent intent){return null;}

    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent==null || STOP.equals(intent.getAction())){
            if(active!=null)active.close();
            stopSelf();
            return START_NOT_STICKY;
        }
        if(active!=null && active.running)return START_NOT_STICKY;
        int section=intent.getIntExtra("section",-1);
        if(section<0 || section>3){stopSelf();return START_NOT_STICKY;}
        active=new LedgerSync(getApplicationContext(),section,this::changed);
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel channel=new NotificationChannel(CHANNEL,"טעינת היסטוריית מטבעות",NotificationManager.IMPORTANCE_LOW);
            channel.setSound(null,null);channel.enableVibration(false);channel.setShowBadge(false);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
            notice=new Notification.Builder(this,CHANNEL);
        }else notice=new Notification.Builder(this).setPriority(Notification.PRIORITY_LOW);
        PendingIntent stop=PendingIntent.getService(this,71,new Intent(this,LedgerService.class).setAction(STOP),
            PendingIntent.FLAG_IMMUTABLE);
        Intent target=new Intent(this,Home.class).setAction(OPEN).putExtra("section",section)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent open=PendingIntent.getActivity(this,ID,target,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        if(Build.VERSION.SDK_INT>=31)notice.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        notice.setSmallIcon(R.drawable.collect_glyph).setOnlyAlertOnce(true).setOngoing(true)
            .setDefaults(0).setSound(null).setVibrate(null).setContentIntent(open)
            .setWhen(active.startedAt).setUsesChronometer(true).setProgress(0,0,true)
            .addAction(0,"עצור",stop);
        startForeground(ID,progress());
        Collector.prefs(this).edit().putInt("ledgerRunning",section).apply();
        active.start();
        return START_NOT_STICKY;
    }

    @Override public void onDestroy(){
        if(active!=null)active.close();
        handler.removeCallbacks(publish);stopForeground(true);
        active=null;
        Collector.prefs(this).edit().remove("ledgerRunning").apply();
        super.onDestroy();
    }
}
