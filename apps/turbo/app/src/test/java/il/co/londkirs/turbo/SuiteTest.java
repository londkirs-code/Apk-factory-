package il.co.londkirs.turbo;
import android.view.*;
import android.widget.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.android.controller.ActivityController;
import static org.junit.Assert.*;
import java.io.*;
import java.util.*;

@RunWith(RobolectricTestRunner.class)
@org.robolectric.annotation.SQLiteMode(org.robolectric.annotation.SQLiteMode.Mode.LEGACY)
@Config(sdk=33, qualifiers="he-rIL-w360dp-h480dp-mdpi")
public class SuiteTest {
 ActivityController<Home> controller;
 Home h;
 @Before public void setup(){controller=Robolectric.buildActivity(Home.class).setup();h=controller.get();}
 @After public void close(){if(h!=null)controller.pause().stop().destroy();if(Journal.instance!=null){Journal.instance.close();Journal.instance=null;}}
 boolean contains(View v,String s){
  if(v instanceof TextView)return ((TextView)v).getText().toString().contains(s);
  if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++)if(contains(((ViewGroup)v).getChildAt(i),s))return true;
  return false;
 }
 @Test public void permissionsAndRam(){
  h.intro(3);assertTrue(contains(h.page,"מתוך 3")||contains(h.page,"הגישות הבסיסיות"));
  h.ready();assertTrue(contains(h.page,"זיכרון RAM פנוי"));assertTrue(contains(h.page,"אחסון"));
  h.boostTools();h.lists();h.limits();h.settingsSearch();h.manage();h.capabilities();h.activityLog();h.saver();
 }
 @Test public void backupDoesNotContainFiles()throws Exception{
  h.p.edit().putString("trash:12","personal-path").putInt("font",110).putBoolean("lock:test.demo",true).apply();
  String json=SettingsIO.backup(h.p);assertFalse(json.contains("personal-path"));
  Map<String,Object> map=SettingsIO.read(new ByteArrayInputStream(json.getBytes("UTF-8")));
  assertEquals(110,map.get("font"));assertEquals(true,map.get("lock:test.demo"));
 }
 @Test(expected=IOException.class) public void invalidMode()throws Exception{
  SettingsIO.read(new ByteArrayInputStream("{\"schema\":\"turbo-2\",\"mode\":88}".getBytes("UTF-8")));
 }
 @Test public void batteryEstimate(){
  long t=System.currentTimeMillis();List<long[]> rows=new ArrayList<>();
  for(int j=0;j<=12;j++)rows.add(new long[]{t-(12-j)*60000,62-j,0,0,0,0});
  assertEquals(50*60000L,Journal.estimate(rows,false));assertEquals(-1,Journal.estimate(rows,true));
  rows.get(11)[5]=1;assertEquals(-1,Journal.estimate(rows,false));
 }
 @Test public void noTargetsNoSuccess(){
  Engine.Report report=Engine.run(h,Collections.emptyList(),false,false,false,"test");
  assertEquals(0,report.stopped+report.requested+report.caches);assertFalse(Journal.get(h).events(false).isEmpty());
 }
 @Test public void scopedScan(){
  h.scan=new Fileset();h.adjustScan();h.mediaHub();h.exclusions();h.results();h.fileList("test",new ArrayList<>());
  assertEquals(View.GONE,h.moveButton.getVisibility());
 }
 @Test public void launcherArtwork(){
  android.graphics.drawable.Drawable mark=h.getDrawable(R.drawable.logo);
  assertNotNull(mark);
  assertTrue(mark.getIntrinsicWidth()>0);
  assertEquals(mark.getIntrinsicWidth(),mark.getIntrinsicHeight());
  assertEquals(R.mipmap.turbo,h.getApplicationInfo().icon);
  assertTrue(h.getDrawable(R.mipmap.turbo) instanceof android.graphics.drawable.AdaptiveIconDrawable);
 }
 @Test public void warningsRespectMetricDirection(){
  assertEquals(0xffe9a007,Pulse.tone(78,false,false));
  assertEquals(0xfff36b20,Pulse.tone(89,false,false));
  assertEquals(0xff00a77c,Pulse.tone(85,true,false));
  for(boolean dark:new boolean[]{true,false}){
   assertEquals(Pulse.tone(95,false,dark),Pulse.tone(10,true,dark));
   assertNotEquals(Pulse.tone(95,false,dark),Pulse.tone(94,false,dark));
   assertNotEquals(Pulse.tone(10,true,dark),Pulse.tone(11,true,dark));
   assertNotEquals(Pulse.tone(0,true,dark),Pulse.tone(-1,true,dark));
  }
 }
}
