package il.co.londkirs.turbo;

import android.view.*;
import android.widget.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.android.controller.ActivityController;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=33, qualifiers="he-rIL-w360dp-h480dp-mdpi")
public class InterfaceTest {
    private ActivityController<Home> controller;
    private Home home;
    @Before public void setup() {
        controller=Robolectric.buildActivity(Home.class).setup();
        home=controller.get();
    }
    @After public void close(){ if(home!=null)controller.pause().stop().destroy(); }
    private int count(View view, String label) {
        if(view instanceof TextView) return ((TextView)view).getText().toString().equals(label)?1:0;
        if(!(view instanceof ViewGroup))return 0;
        int total=0;
        ViewGroup group=(ViewGroup)view;
        for(int i=0;i<group.getChildCount();i++)total+=count(group.getChildAt(i),label);
        return total;
    }
    private void layout(int w,int h) {
        home.body.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                          View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
        home.body.layout(0,0,w,h);
        assertTrue(home.page.getMeasuredHeight()>0);
        assertEquals(View.LAYOUT_DIRECTION_RTL,home.body.getLayoutDirection());
    }
    @Test public void introductionAndPermissions(){
        home.intro(0);
        for(int i=0;i<3;i++){
            layout(360,450);
            assertEquals(i,home.step);
            assertEquals(0,count(home.page,"המשך")+count(home.page,"דילוג להרשאות")+count(home.page,"מעבר להרשאות"));
            assertTrue(home.page.getHeight()>=home.scroll.getHeight());
            home.guard=0;
            home.page.performClick();
        }
        assertEquals(3,home.step);
        assertEquals(1,count(home.page,"כניסה לטורבו"));
        assertEquals(1,count(home.page,"שירות נגישות"));
        layout(320,410);
        assertEquals(0,count(home.page,"סיום"));
        assertFalse(home.page.isClickable());
        home.morePermissions();layout(320,400);
        home.onBackPressed();assertEquals(3,home.step);
        home.ready();layout(360,450);
        assertEquals(5,home.nav.getChildCount());
    }
    @Test public void compactScreensAndNight(){
        for(int theme:new int[]{1,2}){
            home.p.edit().putInt("theme",theme).putInt("font",theme==1?100:130).apply();
            home.theme();
            for(int tab:new int[]{0,1,3,4}){home.open(tab);layout(320,410);}
            home.display();layout(320,410);
            home.automate();layout(320,410);
            home.editRule(2,true,0,20);layout(320,410);
            home.modes();layout(320,410);
            home.history();layout(320,410);
            home.data=new java.util.ArrayList<>();home.showApps();layout(320,410);
            assertEquals(View.GONE,home.batch.getVisibility());
            home.list("קבצים",new java.util.ArrayList<>());layout(320,410);
            assertEquals(View.GONE,home.moveButton.getVisibility());
        }
    }
    @Test public void defaultActionAndSavedChoice(){
        home.p.edit().remove("mode").apply();
        home.ready();
        assertEquals(1,count(home.header,"מהיר  ⌄"));
        home.p.edit().putInt("mode",0).apply();
        home.open(0);
        assertEquals(1,count(home.header,"עדין  ⌄"));
        home.permissions();
        assertEquals(1,count(home.page,"שירות נגישות"));
    }
    @Test public void restrictStopLabels(){
        assertTrue(StopSession.force("אלץ עצירה"));
        assertTrue(StopSession.force("FORCE STOP"));
        assertFalse(StopSession.force("OK"));
        assertFalse(StopSession.force("הסרה"));
        assertFalse(StopSession.warning("מחיקת נתונים?"));
        assertTrue(StopSession.warning("Force stop?"));
        assertTrue(StopSession.warning("אילוץ עצירה של האפליקציה"));
    }
    @Test public void planRoutingAndIsolation(){
        assertEquals(1,Plans.route(0,true,true,true));
        assertEquals(2,Plans.route(0,false,true,true));
        assertEquals(3,Plans.route(0,false,false,true));
        assertEquals(0,Plans.route(0,false,false,false));
        assertEquals(4,Plans.route(4,true,true,true));
        home.p.edit().putInt("custom",1).putInt("plan.home",8).putInt("plan.tile",3).putInt("plan.widget",1).putInt("plan.w17",4).apply();
        assertEquals(8,Plans.current(home,"notice"));
        assertEquals(3,Plans.current(home,"tile"));
        assertEquals(4,Widgets.plan(home,17));
        assertEquals(1,Widgets.plan(home,18));
        assertTrue(Plans.validId("example.test_1"));
        assertFalse(Plans.validId("example.test; exit"));
        assertFalse(Plans.validId("name /other"));
        assertTrue(Core.locked(home,home.getPackageName()));
    }
    @Test public void pressureDistinguishesUsage(){
        android.app.ActivityManager.MemoryInfo m=new android.app.ActivityManager.MemoryInfo();
        m.totalMem=3000L<<20;m.availMem=400L<<20;m.threshold=200L<<20;
        assertFalse(Plans.pressure(home,m));
        home.p.edit().putInt("ramMB",500).apply();assertTrue(Plans.pressure(home,m));
        m.availMem=900L<<20;m.lowMemory=true;assertTrue(Plans.pressure(home,m));
    }
    @Test public void accessibleSurfaces(){
        home.ready();assertEquals(1,count(home.page,"פינוי RAM"));
        home.plans();layout(320,430);
        home.surfaces();layout(320,430);
        home.shortcutOrder();layout(320,430);
        home.methods();layout(320,430);
        home.widgetList();layout(320,430);
        for(int i=0;i<8;i++){home.editPlan(i);layout(320,430);}
        home.widgetSettings(4,false);layout(320,430);
    }
    @Test public void personalExclusions(){
        String id="fake.example";home.p.edit().putInt("custom",1).putBoolean("plan:8:in:"+id,true).putBoolean("plan:8:out:"+id,true).apply();
        assertFalse(Plans.targets(home,8).contains(id));
        assertFalse(Plans.targets(home,8).contains(home.getPackageName()));
        assertEquals(60,Plans.recent(home,4));
        assertEquals(15,Plans.recent(home,0));
    }
}
