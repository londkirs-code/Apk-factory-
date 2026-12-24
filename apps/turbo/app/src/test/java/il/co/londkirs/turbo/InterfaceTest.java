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
    @Test public void ramScreenAndPermissions(){
        home.intro(3);layout(320,420);
        assertEquals(1,count(home.page,"הצגה מעל יישומים"));
        home.ready();home.ramOptions();layout(320,420);
        assertEquals(1,count(home.page,"פס מצב צף"));
        assertEquals(1,count(home.page,"שמירה וייצוא"));
        home.p.edit().putBoolean("ramOverlay",false).apply();
        assertFalse(RamDisplay.enabled(home));
        android.view.View original=home.page;
        RamDisplay d=new RamDisplay(home,false,false,100000000L,8);
        home.displayRun=d;d.attach();d.update(5,home.getPackageName(),"דפדפן");
        layout(320,420);
        assertSame(original,home.page);
        assertSame(home.body,d.bar.getParent());
        assertTrue(d.barDetail.getText().toString().contains("נותרו 3"));
        assertEquals(63,RamDisplay.percentDone(5,8));
        assertEquals(100,RamDisplay.percentDone(8,8));
        assertEquals(0,RamDisplay.percentDone(0,0));
        home.open(0);assertTrue(d.disposed);
    }
    @Test public void scopedMassSelection(){
        java.util.List<PlanPicker.Entry> list=java.util.Arrays.asList(
          new PlanPicker.Entry("demo.user","u",false,false,10),
          new PlanPicker.Entry("demo.system","s",true,false,10),
          new PlanPicker.Entry("demo.protected","p",true,true,10));
        java.util.Set<String> set=new java.util.HashSet<>();
        set.add("other.app");PlanPicker.bulk(list,set,false,1);
        assertTrue(set.contains("demo.user"));assertEquals(2,set.size());
        PlanPicker.bulk(list,set,true,2);
        assertTrue(set.contains("demo.system"));assertFalse(set.contains("demo.user"));
        assertFalse(set.contains("demo.protected"));PlanPicker.bulk(list,set,true,0);
        assertEquals(java.util.Collections.singleton("other.app"),set);
        assertFalse(Core.optionalApp("com.android.systemui"));
        assertFalse(Core.optionalApp("com.android.settings"));
        assertTrue(Core.optionalApp("com.android.calculator2"));
    }
    @Test public void portablePlanDoesNotGrantPrivileges()throws Exception{
        home.p.edit().putBoolean("plan:6:manual",true).putBoolean("plan:6:fast",true).putBoolean("rootEnabled",true).apply();
        PlanFile original=PlanFile.from(home,6);original.included.add("absent.example");
        original.included.add(home.getPackageName());
        byte[] raw=original.bytes();
        String json=new String(raw,"UTF-8");
        assertFalse(json.contains("rootEnabled"));assertFalse(json.contains("fast"));
        PlanFile read=PlanFile.parse(home,new java.io.ByteArrayInputStream(raw));
        assertEquals(1,read.missing);assertEquals(1,read.blocked);
        int id=read.insert(home,false);assertEquals(8,id);
        assertTrue(Plans.targets(home,8).isEmpty());assertFalse(Core.on(home,"plan:8:fast"));
        assertTrue(Core.on(home,"plan:8:manual"));
    }
    @Test(expected=java.io.IOException.class) public void rejectInvalidPackageInPlan()throws Exception{
        PlanFile f=PlanFile.from(home,6);f.included.add("invalid data");
        PlanFile.parse(home,new java.io.ByteArrayInputStream(f.bytes()));
    }
    @Test public void selectionDialog(){
        home.ready();PlanPicker picker=new PlanPicker(home,0);
        picker.all.add(new PlanPicker.Entry("test.a","דוגמה",false,false,100));
        picker.all.add(new PlanPicker.Entry("test.b","שני",false,false,90));
        picker.show();picker.search.setText("שני");assertEquals(1,picker.shown.size());
        picker.dialog.dismiss();
    }

    @Test public void ramBoardInlineAndFooter(){
        home.ready();home.saveInt("method",4);home.ramBoard();layout(320,420);
        assertEquals(1,count(home.page,"יישומי מערכת"));
        assertEquals(1,count(home.page,"יישומי משתמש"));
        assertEquals(1,count(home.page,"פס מצב צף"));
        assertEquals(home.body,home.ramFooter.getParent());
        RamBoard b=home.board;
        PlanPicker p=new PlanPicker(home,b.plan);
        p.all.add(new PlanPicker.Entry("demo.user","יישום",false,false,10));
        p.all.add(new PlanPicker.Entry("demo.other","אחר",false,false,10));
        p.all.add(new PlanPicker.Entry("demo.system","מחשבון",true,false,10));
        p.all.add(new PlanPicker.Entry("demo.protected","מוגן",true,true,10));
        p.selection.add("demo.user");b.data=p;b.refresh();
        b.toggle(1,true);assertEquals(2,p.selection.size());
        assertFalse(p.selection.contains("demo.protected"));
        b.toggle(0,false);assertEquals(1,p.selection.size());
        b.toggle(0,true);assertEquals(2,p.selection.size());
        assertFalse(p.selection.contains("demo.other"));
        b.expand(1);assertEquals(1,count(home.page,"היפוך בחירה"));
        b.search.setText("מחשבון");assertEquals(1,p.shown.size());
        home.open(0);assertNull(home.ramFooter);
    }
    @Test public void permissionOrderAndDirectRoutes(){
        assertEquals(Home.ACCESS,Home.permissionNeeded(0,false,true,false));
        assertEquals(Home.FLOATING,Home.permissionNeeded(3,true,true,false));
        assertEquals(0,Home.permissionNeeded(3,true,false,false));
        assertEquals(0,Home.permissionNeeded(3,true,true,true));
        for(int route:new int[]{1,2,4})assertEquals(0,Home.permissionNeeded(route,false,true,false));
    }
    @Test public void noImplicitRunAndNoStaleResume(){
        home.ready();home.dispatch(new android.content.Intent("plan:1"));
        assertFalse(home.planning);assertNull(home.stops);
        android.os.Bundle r=new android.os.Bundle();
        r.putLong("since",android.os.SystemClock.elapsedRealtime()-310000);
        r.putStringArrayList("ids",new java.util.ArrayList<>(java.util.Collections.singletonList("demo.app")));
        home.continueRun(r);assertNull(home.waiting);assertFalse(home.planning);
        home.waiting=r;home.onBackPressed();assertNull(home.waiting);
    }

    @Test public void failedThirdAppIsRetriedLast(){
        RetryQueue q=new RetryQueue(java.util.Arrays.asList("one","two","three","four","one"));
        q.complete(q.take());q.complete(q.take());
        assertEquals(4,q.total);
        String third=q.take();assertEquals("three",third);
        assertTrue(q.defer(third));assertEquals(2,q.completed());
        assertEquals("four",q.take());q.complete("four");
        assertEquals(third,q.take());assertTrue(q.retry(third));
        assertFalse(q.defer(third));assertNull(q.take());
        assertEquals(4,q.completed());assertEquals(java.util.Collections.singletonList("three"),q.failed);
    }
    @Test public void retrySuccessAndExplicitStop(){
        RetryQueue q=new RetryQueue(java.util.Arrays.asList("x","y"));
        assertTrue(q.defer(q.take()));q.complete(q.take());q.complete(q.take());
        assertTrue(q.failed.isEmpty());assertEquals(2,q.completed());
        q=new RetryQueue(java.util.Arrays.asList("x","y"));q.defer(q.take());
        q.stop();assertNull(q.take());assertEquals(0,q.completed());
    }
    @Test public void indexKeysAndDiskBudget()throws Exception{
        String a=AppIndex.token("demo.user",11,"he");
        assertEquals(a,AppIndex.token("demo.user",11,"he"));
        assertNotEquals(a,AppIndex.token("demo.user",12,"he"));
        assertNotEquals(a,AppIndex.token("demo.user",11,"en"));
        java.io.File dir=AppIndex.folder(home);dir.mkdirs();
        java.io.File f=new java.io.File(dir,"oversize");
        try(java.io.RandomAccessFile out=new java.io.RandomAccessFile(f,"rw")){out.setLength(AppIndex.LIMIT+1);}
        AppIndex.trim(home,null);assertFalse(f.exists());
    }
    @Test public void summaryRetryOnlyForFailures(){
        home.ready();
        java.util.List<String[]> rows=java.util.Arrays.asList(new String[]{"A","עצירה אומתה"},new String[]{"B","עצירה לא אומתה"});
        home.planFinish(0,100,200,1,android.os.SystemClock.elapsedRealtime(),rows,true,2,java.util.Collections.singletonList("demo.b"),3);
        layout(320,420);
        assertEquals(1,count(home.page,"ניסיון חוזר לנכשלים בלבד"));
        assertEquals(1,count(home.page,"יישומים שנבחרו"));
    }

    @Test public void overlayRouteAndLegacyPermission(){
        for(int sdk:new int[]{24,26,29,33,34,35}){
            assertEquals(2032,RamDisplay.windowType(true,false,true,false,sdk));
            assertEquals(2032,RamDisplay.windowType(true,false,true,true,sdk));
            assertEquals(0,RamDisplay.windowType(false,false,true,true,sdk));
            assertEquals(0,RamDisplay.windowType(true,true,true,false,sdk));
            assertEquals(sdk>=26?2038:2002,RamDisplay.windowType(true,true,true,true,sdk));
            assertEquals(0,RamDisplay.windowType(true,false,false,false,sdk));
        }
    }
    @Test public void overlaySettingsAndPreview(){
        home.ready();home.ramOptions();layout(320,420);
        assertEquals(1,count(home.page,"סוג החלון"));
        assertEquals(1,count(home.page,"חלון נגישות · ברירת מחדל"));
        home.p.edit().putBoolean("ramCompat",true).apply();
        home.ramOptions();layout(320,420);
        assertEquals(1,count(home.page,"מצב תאימות · חלון רגיל"));
        RamDisplay d=new RamDisplay(home,true,true,100000000L,5);
        d.update(3,null,"טורבו");
        assertTrue(d.percent.getText().toString().contains("60%"));
        assertNull(home.stops);d.close();assertTrue(d.disposed);
    }
    @Test public void progressBarControlsAndPrivacy(){
        home.ready();home.p.edit().putBoolean("hideRam",true).apply();
        RamDisplay d=new RamDisplay(home,false,true,100000000L,8);
        d.update(5,null,"יישום לדוגמה");
        assertTrue(d.percent.getText().toString().contains("63%"));
        assertTrue(d.barDetail.getText().toString().contains("נותרו 3"));
        assertFalse(d.bar.isClickable());
        assertNull(d.bar.getParent());
        for(boolean keep:new boolean[]{true,false}){
            int flags=RamDisplay.statusFlags(keep);
            assertTrue((flags&android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)!=0);
            assertTrue((flags&android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)!=0);
        }
        home.displayRun=d;
        Status.owner=new java.lang.ref.WeakReference<>(home);
        Status.Cancel receiver=new Status.Cancel();
        android.content.Intent toggle=new android.content.Intent("togglePause");
        receiver.onReceive(home,toggle);assertTrue(home.runPaused);
        receiver.onReceive(home,toggle);assertFalse(home.runPaused);
        d.close();receiver.onReceive(home,toggle);assertFalse(home.runPaused);
    }
    @Test public void namedWidgetsStayIndependent(){
        home.ready();
        int day=RamProfiles.create(home,RamProfiles.DAY,"יום");
        int night=RamProfiles.create(home,RamProfiles.NIGHT,"לילה חדש");
        Widgets.assign(home,31,day);Widgets.assign(home,32,night);
        home.saveInt("plan.home",0);
        assertEquals(day,Widgets.plan(home,31));assertEquals(night,Widgets.plan(home,32));
        assertEquals(15,Plans.recent(home,day));assertEquals(0,Plans.recent(home,night));
        assertTrue(RamProfiles.dayGuard("com.whatsapp",-1));
        assertTrue(RamProfiles.dayGuard("demo.music",1));
        assertFalse(RamProfiles.dayGuard("demo.browser",-1));
        new Widgets.Personal().onDeleted(home,new int[]{31});
        assertFalse(home.p.contains("plan.w31"));assertEquals(night,Widgets.plan(home,32));
    }
    @Test public void dynamicRulesSurviveSelectionAndExport()throws Exception{
        home.ready();
        int id=RamProfiles.create(home,RamProfiles.EXCEPT,"כל השאר");
        PlanPicker p=new PlanPicker(home,id);
        p.prior.add("demo.excluded");p.selection.add("demo.extra");p.persist();
        assertTrue(home.p.getBoolean(Plans.key(id)+"out:demo.excluded",false));
        assertFalse(home.p.getBoolean(Plans.key(id)+"manual",false));
        PlanFile file=PlanFile.from(home,id);
        PlanFile read=PlanFile.parse(home,new java.io.ByteArrayInputStream(file.bytes()));
        int copy=read.insert(home,false);
        assertEquals(RamProfiles.EXCEPT,RamProfiles.kind(home,copy));
        assertTrue(home.p.getBoolean(Plans.key(copy)+"out:demo.excluded",false));
    }
    @Test public void profileRankingAndStats()throws Exception{
        java.util.Map<String,Long> m=new java.util.HashMap<>();
        m.put("b",5L);m.put("a",5L);m.put("c",7L);
        assertEquals(java.util.Arrays.asList("c","a"),new java.util.ArrayList<>(RamProfiles.ranked(m,2)));
        assertEquals(90061L,ProfileStats.seconds("1-01:01:01"));
        assertEquals(-1L,ProfileStats.seconds("bad"));
        String ps="UID RSS ELAPSED ARGS\n10108 120 01:01:01 app.one\n10108 50 05:00 app.one:remote\n110108 42 05:00 app.two\n";
        assertEquals("app.one 170 3661\n",ProfileStats.read(new java.io.BufferedReader(new java.io.StringReader(ps)),false,0));
        String tasks="* Recent #0: Task{abc U=0}\n realActivity=app.one/.Main\n* Recent #1: Task{abc U=10}\n realActivity=app.two/.Main";
        assertEquals("app.one 1 0\n",ProfileStats.read(new java.io.BufferedReader(new java.io.StringReader(tasks)),true,0));
    }
    @Test public void expandedSelectionHasNoPagination(){
        home.ready();home.saveInt("method",4);home.ramBoard();
        RamBoard b=home.board;PlanPicker p=new PlanPicker(home,b.plan);
        for(int i=0;i<21;i++)p.all.add(new PlanPicker.Entry("demo.app"+i,"יישום "+i,false,false,1));
        b.data=p;b.refresh();b.expand(0);
        assertEquals(21,b.rows.getChildCount());
        assertEquals(1,count(home.page,"פרופיל פינוי"));
        assertEquals(1,count(home.page,"＋ וידג׳ט"));
    }
    @Test public void inlineProfilesBeforeRun(){
        home.ready();home.saveInt("method",4);home.ramBoard();layout(320,420);
        assertEquals(1,count(home.page,"יום רגיל"));
        assertEquals(1,count(home.page,"לילה וטיסה"));
        assertEquals(1,count(home.page,"צריכת RAM גבוהה"));
        assertEquals(3,count(home.page,"!  נדרש Shizuku או Root"));
        assertEquals(Core.usage(home)?0:3,count(home.page,"!  נדרשים נתוני שימוש"));
        assertEquals(0,count(home.page,"החלפה  ⌄"));
        assertEquals(1,count(home.page,"עריכה"));
        home.board.quick(RamProfiles.DAY);
        int day=home.board.plan;
        assertEquals(RamProfiles.DAY,RamProfiles.kind(home,day));
        home.board.quick(RamProfiles.NIGHT);home.board.quick(RamProfiles.DAY);
        assertEquals(day,home.board.plan);assertEquals(10,Plans.count(home));
    }
    @Test public void dependencyLabelsMatchMethod(){
        assertEquals(RamBoard.STATS,RamBoard.requirement(9,3,true,false,false,true,true,33));
        assertEquals(RamBoard.OK,RamBoard.requirement(9,1,true,true,false,false,false,33));
        assertEquals(RamBoard.OK,RamBoard.requirement(8,2,true,false,true,false,false,33));
        assertEquals(RamBoard.USAGE,RamBoard.requirement(5,3,false,false,false,true,true,33));
        assertEquals(RamBoard.OS,RamBoard.requirement(1,4,true,false,false,true,true,34));
        assertEquals(RamBoard.ACCESS,RamBoard.requirement(2,0,true,false,false,false,true,33));
        assertEquals(RamBoard.OVERLAY,RamBoard.requirement(2,3,true,false,false,true,false,33));
        assertEquals(RamBoard.SHIZUKU,RamBoard.requirement(1,2,true,false,false,true,true,33));
    }
    @Test public void rulePrecedenceIsIndependentOfProfileSelection(){
        String id="app.example";
        java.util.Set<String> ids=new java.util.LinkedHashSet<>();
        RamRules.put(home,1,id,RamRules.INCLUDE);RamRules.apply(home,1,ids);
        assertTrue(ids.contains(id));assertEquals(0,RamRules.resolve(home,2,id));
        RamRules.put(home,-1,id,RamRules.KEEP);RamRules.apply(home,1,ids);
        assertTrue(ids.isEmpty());assertEquals(-1,RamRules.resolve(home,2,id));
        RamRules.put(home,1,id,RamRules.KEEP);RamRules.put(home,-1,id,RamRules.INCLUDE);
        RamRules.apply(home,1,ids);assertTrue(ids.contains(id));
        RamRules.put(home,-1,id,RamRules.DEFAULT);RamRules.apply(home,1,ids);
        assertTrue(ids.isEmpty());assertEquals(0,RamRules.resolve(home,2,id));
        RamRules.put(home,-1,home.getPackageName(),RamRules.INCLUDE);
        assertFalse(Plans.targets(home,6).contains(home.getPackageName()));
    }
    @Test public void rulesExportIsScoped()throws Exception{
        int id=RamProfiles.create(home,RamProfiles.ONLY,"אישי");
        RamRules.put(home,id,"demo.protected",RamRules.KEEP);
        RamRules.put(home,-1,"demo.private",RamRules.INCLUDE);
        PlanFile file=PlanFile.from(home,id);
        assertFalse(file.included.contains("demo.private"));
        assertFalse(file.force.contains("demo.private"));
        int copy=PlanFile.parse(home,new java.io.ByteArrayInputStream(file.bytes())).insert(home,false);
        assertEquals(RamRules.KEEP,RamRules.local(home,copy,"demo.protected"));
        assertEquals(RamRules.DEFAULT,RamRules.local(home,copy,"demo.private"));
    }
    @Test public void dailyShortcutsWrapMidnightAndStopAtEnd(){
        assertTrue(RamTimes.active(1320,420,1320));
        assertTrue(RamTimes.active(1320,420,0));
        assertTrue(RamTimes.active(1320,420,419));
        assertFalse(RamTimes.active(1320,420,420));
        assertFalse(RamTimes.active(1320,420,1319));
        assertTrue(RamTimes.active(480,600,480));
        assertFalse(RamTimes.active(480,600,600));
        assertFalse(RamTimes.active(600,600,600));
        assertFalse(RamTimes.active(-1,-1,60));
        assertEquals("07:05",RamTimes.clock(425));
    }
    @Test public void unavailableProfilesAreInert(){
        home.ready();home.saveInt("method",2);home.ramBoard();layout(320,420);
        int last=home.defaultPlan();
        View item=home.page.findViewWithTag("profile.-9");
        assertNotNull(item);assertFalse(item.isEnabled());assertFalse(item.isClickable());
        assertFalse(item.performClick());assertFalse(home.board.run.isEnabled());
        assertFalse(home.board.run.isClickable());
        assertFalse(home.board.run.performClick());
        home.startWithAccess(1,true);
        assertFalse(home.planning);assertNull(home.stops);assertNull(home.waiting);
        assertEquals(last,home.defaultPlan());
    }
    @Test public void previewDoesNotChangeLastRun(){
        home.ready();home.saveInt("method",4);
        home.rememberRun(1);home.ramBoard();
        assertEquals(1,home.board.plan);
        View day=home.page.findViewWithTag("profile.-1");
        assertTrue(day.isEnabled());assertTrue(day.performClick());
        int selected=home.board.plan;
        assertEquals(RamProfiles.DAY,RamProfiles.kind(home,selected));
        assertEquals(1,home.defaultPlan());
        home.rememberRun(selected);home.rememberRun(-1);home.ramBoard();
        assertEquals(selected,home.board.plan);
        assertEquals(selected,Plans.current(home,"widget"));
        assertEquals(1,count(home.ramFooter,home.planName(selected)));
    }
    @Test public void timeWindowIsIndependentAndDoesNotAutoRun(){
        home.ready();home.saveInt("method",4);
        int day=RamProfiles.create(home,RamProfiles.DAY,"בוקר");
        home.saveInt(RamTimes.key(day)+"From",360);home.saveInt(RamTimes.key(day)+"Until",690);
        assertEquals(360,RamTimes.from(home,day));
        assertEquals(-1,RamTimes.from(home,0));home.open(0);home.ramBoard();layout(320,420);
        assertEquals(690,RamTimes.until(home,day));
        assertFalse(home.planning);assertNull(home.stops);
    }
}
