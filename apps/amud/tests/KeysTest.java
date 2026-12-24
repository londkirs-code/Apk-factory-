package il.co.londkirs.amud;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import android.view.KeyEvent;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=19,manifest="AndroidManifest.xml",qualifiers="w240dp-h320dp-small")
public class KeysTest {
 Main m;
 void hit(int k){m.dispatchKeyEvent(new KeyEvent(0,k));m.dispatchKeyEvent(new KeyEvent(1,k));}
 @Test public void keys()throws Exception{
  m=Robolectric.buildActivity(Main.class).setup().get();
  assertNotNull(m.s);assertEquals(Main.GUIDE,m.tab);m.enter(false);
  m.open(29);
  m.scroll.measure(android.view.View.MeasureSpec.makeMeasureSpec(240,1073741824),android.view.View.MeasureSpec.makeMeasureSpec(220,1073741824));m.scroll.layout(0,0,240,220);
  assertTrue(m.scroll.getChildCount()>0);
  Study.put(m.s.state,"keypad",true);m.note();
  android.app.AlertDialog dialog=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
  for(int key:new int[]{8,9,7,14,11,23}){dialog.dispatchKeyEvent(new KeyEvent(0,key));dialog.dispatchKeyEvent(new KeyEvent(1,key));}
  assertEquals("ב ת",m.s.data(29,0).optString("note"));
  hit(8);hit(9);assertTrue(m.s.data(29,0).optBoolean("g"));assertTrue(m.s.data(29,0).optBoolean("r"));
  hit(10);assertEquals(1,m.s.total(29));hit(14);assertEquals(2,m.s.data(29,0).optInt("v"));
  hit(11);assertEquals(1,m.p);hit(13);assertEquals(0,m.p);hit(16);assertEquals(281,m.boardCells.size());hit(17);assertEquals(0,m.tab);
  for(int b=0;b<37;b++){m.open(b);assertEquals(b,m.b);m.go(3);m.go(2);m.go(4);}
  m.go(8);m.go(7);m.go(6);m.go(1);hit(18);assertTrue(org.robolectric.shadows.ShadowDialog.getLatestDialog().isShowing());
 }
}
