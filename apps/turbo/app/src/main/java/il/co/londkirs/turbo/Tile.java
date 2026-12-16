package il.co.londkirs.turbo;
import android.app.*;
import android.app.usage.*;
import android.content.*;
import android.content.pm.*;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.text.SimpleDateFormat;
import static android.os.Build.VERSION.SDK_INT;
import static il.co.londkirs.turbo.Core.*;
public class Tile extends android.service.quicksettings.TileService {
 public static class Max extends Tile{}
 public static class Picker extends Tile{}
 public static class Scan extends Tile{}
 public static class Watch extends Tile{}
 public static class FloatControl extends Tile{}
 static final Class<?>[] types={Tile.class,Max.class,Picker.class,Scan.class,Watch.class,FloatControl.class};
 static final String[] labels={"פינוי RAM","פינוי מרבי","תוכניות","ניקוי אחסון","ניטור RAM","כפתור צף"};
 int index(){return Arrays.asList(types).indexOf(getClass());}
 public void onStartListening(){
  super.onStartListening();android.service.quicksettings.Tile t=getQsTile();if(t==null)return;
  int i=index();String amount=size(ram(this).availMem);String label=labels[i];
  t.setLabel(i<2&&SDK_INT<29?amount:label);t.setContentDescription(label+" · "+amount+" זמינים");
  if(SDK_INT>=29)t.setSubtitle(i<2?amount+" פנויים":i==2?Plans.title(this,Plans.current(this,"tile")):i==3?size(root().getUsableSpace()):"");
  t.setState((i==4&&!on(this,"watch")||i==5&&(!on(this,"float")||!on(this,"watch")))?1:2);t.updateTile();
 }
 public void onClick(){if(isLocked())unlockAndRun(this::launch);else launch();}
 void launch(){
  int i=index();String a=new String[]{"tile","plan:1","plans","scan","watchTile","floatTile"}[i];
  if(SDK_INT>=34)startActivityAndCollapse(trusted(this,a));else startActivityAndCollapse(home(this,a).putExtra("localToken",token()));
 }
 String token(){trusted(this,"tile");return prefs(this).getString("localToken","");}
}
