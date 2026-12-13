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
        Notification.Builder notice;
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel channel=new NotificationChannel(CHANNEL,"טעינת היסטוריית מטבעות",NotificationManager.IMPORTANCE_LOW);
            channel.setSound(null,null);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
            notice=new Notification.Builder(this,CHANNEL);
        }else notice=new Notification.Builder(this).setPriority(Notification.PRIORITY_LOW);
        PendingIntent stop=PendingIntent.getService(this,71,new Intent(this,LedgerService.class).setAction(STOP),
            PendingIntent.FLAG_IMMUTABLE);
        startForeground(71,notice.setSmallIcon(R.drawable.collect_glyph).setContentTitle("מטבעות אקספרס")
            .setContentText("טוען את היסטוריית האתר").setOngoing(true).addAction(0,"עצור",stop).build());
        active=new LedgerSync(getApplicationContext(),section,()->{
            if(active!=null && !active.running){
                Collector.prefs(this).edit().remove("ledgerRunning").apply();
                stopSelf();
            }
        });
        Collector.prefs(this).edit().putInt("ledgerRunning",section).apply();
        active.start();
        return START_NOT_STICKY;
    }

    @Override public void onDestroy(){
        if(active!=null)active.close();
        active=null;
        Collector.prefs(this).edit().remove("ledgerRunning").apply();
        super.onDestroy();
    }
}
