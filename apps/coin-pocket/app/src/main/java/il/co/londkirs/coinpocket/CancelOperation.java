package il.co.londkirs.coinpocket;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

// Actions are unique per run. A delayed tap cannot stop a newer run of the same kind.
public final class CancelOperation extends BroadcastReceiver {
    static String action(String kind){
        return "il.co.londkirs.coinpocket.cancel."+kind+"."+java.util.UUID.randomUUID();
    }
    static PendingIntent button(Context context,String action){
        return PendingIntent.getBroadcast(context,0,
            new Intent(context,CancelOperation.class).setAction(action),PendingIntent.FLAG_IMMUTABLE);
    }
    @Override public void onReceive(Context context,Intent intent){
        String action=intent.getAction();
        Collector check=Collector.current;
        if(check!=null && check.cancelAction.equals(action)){
            check.stop();
            return;
        }
        LedgerSync scan=LedgerService.active;
        if(scan!=null && scan.running && scan.cancelAction.equals(action))scan.close();
    }
}
