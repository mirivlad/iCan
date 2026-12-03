package top.mirv.ican;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.time.*;

/** Runs in a disposable emulator with synthetic state; no extra runtime dependencies. */
public final class DashboardInstrumentation extends Instrumentation {
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
    View find(View v,String desc){if(desc.contentEquals(v.getContentDescription()==null?"":v.getContentDescription()))return v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View f=find(g.getChildAt(i),desc);if(f!=null)return f;}}return null;}
    DashboardLayout grid(View v){if(v instanceof DashboardLayout)return (DashboardLayout)v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){DashboardLayout f=grid(g.getChildAt(i));if(f!=null)return f;}}return null;}
    void click(MainActivity a,String desc){View v=find(a.getWindow().getDecorView(),desc);check(v!=null,"Missing "+desc);check(v.performClick(),"Click "+desc);}
    void widgetTests(Context c){
        android.appwidget.AppWidgetManager manager=android.appwidget.AppWidgetManager.getInstance(c);
        List<android.appwidget.AppWidgetProviderInfo> providers=manager.getInstalledProviders();
        for(Class<?> type:HomeWidgets.PROVIDERS){
            android.appwidget.AppWidgetProviderInfo info=null;
            for(android.appwidget.AppWidgetProviderInfo p:providers)if(p.provider.equals(new ComponentName(c,type)))info=p;
            check(info!=null,"Widget registered: "+type.getSimpleName());
            check(info.initialLayout!=0&&info.previewImage!=0,"Widget preview");
            check((info.configure!=null)==(type==MedicineWidget.class),"Widget config");
            if(type==MedicineWidget.class){check(info.minResizeWidth<=56*c.getResources().getDisplayMetrics().density,"Medicine compact width");check(info.targetCellWidth==1,"Medicine single cell");}
        }
        long now=System.currentTimeMillis();int id=12345;
        Meds.Med med=new Meds.Med(7654321,"Test medicine","1 tablet",9,0,30);
        Meds.put(c,med);Meds.prefs(c).edit().putLong(HomeWidgets.pref(id),med.id()).commit();
        check(HomeWidgets.state(c,"smoke",id,now).value().equals("0"),"Smoke starts at zero");
        check(HomeWidgets.state(c,"smoke",id,now).action().isBroadcast(),"Smoke direct action");
        check(HomeWidgets.state(c,"sleep",id,now).action().isActivity(),"Sleep entry action");
        check(HomeWidgets.state(c,"bp",id,now).action().isActivity(),"Pressure entry action");
        try(Store st=new Store(c)){st.add("smoke",null,null,null,"");st.add("sleep",6.5,null,null,"");st.add("bp",120.0,80.0,70.0,"");}
        now=System.currentTimeMillis();
        check(HomeWidgets.state(c,"smoke",id,now).value().equals("1"),"Smoke count");
        check(HomeWidgets.state(c,"sleep",id,now).value().startsWith(HomeWidgets.num(6.5)),"Sleep sum");
        check(HomeWidgets.state(c,"bp",id,now).value().equals("120/80"),"Pressure value");
        check(HomeWidgets.state(c,"bp",id,now).detail().contains("70"),"Pulse value");
        ZoneId zone=ZoneId.systemDefault();LocalDate today=LocalDate.now();long scheduled=today.atTime(9,5).atZone(zone).toInstant().toEpochMilli();
        Course.Slot slot=Course.slots(med.plans(),today).get(0);
        long beforeDose=today.atTime(8,0).atZone(zone).toInstant().toEpochMilli();
        check(HomeWidgets.state(c,"medicine",id,beforeDose).background()==R.drawable.widget_neutral,"Medicine neutral before dose");
        check(!Meds.markAt(c,med,slot.key(),beforeDose),"No early medication mark");
        check(HomeWidgets.state(c,"medicine",id,scheduled).background()==R.drawable.widget_pending,"Medicine red when due");
        check(HomeWidgets.state(c,"medicine",id,scheduled).value().equals("0/1"),"Pending progress");
        check(Meds.markAt(c,med,slot.key(),scheduled),"First medication mark");
        check(!Meds.markAt(c,med,slot.key(),scheduled),"No duplicate medication mark");
        check(HomeWidgets.state(c,"medicine",id,scheduled).background()==R.drawable.widget_taken,"Medicine green");
        check(HomeWidgets.state(c,"medicine",id,scheduled).value().equals("1/1"),"Taken progress");
        long tomorrow=Instant.ofEpochMilli(now).atZone(zone).plusDays(1).toInstant().toEpochMilli();
        check(HomeWidgets.state(c,"medicine",id,scheduled+86400000L).value().equals("0/1"),"Medicine resets on next calendar day");
        check(HomeWidgets.state(c,"smoke",id,tomorrow).value().equals("0"),"Counter resets");
        java.time.ZoneId utc=java.time.ZoneOffset.UTC;
        long before=java.time.Instant.parse("2026-01-02T03:00:00Z").toEpochMilli();
        check(HomeWidgets.nextRollover(before,5,utc)==java.time.Instant.parse("2026-01-02T05:00:00Z").toEpochMilli(),"Custom day rollover");
        check(HomeWidgets.nextRollover(before,0,utc)==java.time.Instant.parse("2026-01-03T00:00:00Z").toEpochMilli(),"Midnight rollover");
        final long stamp=now;
        runOnMainSync(()->{
            for(String key:new String[]{"smoke","sleep","bp","medicine"}){
                View v=HomeWidgets.views(c,key,id,stamp).apply(c,new FrameLayout(c));
                check(v.findViewById(R.id.widget_root)!=null,"RemoteViews inflated "+key);
                TextView text=v.findViewById(R.id.widget_value);check(text!=null&&text.getText().length()>0,"Widget text");
                int width=key.equals("bp")?144:56;
                v.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(72,View.MeasureSpec.EXACTLY));
                v.layout(0,0,width,72);check(v.getMeasuredWidth()>0,"Widget measured");
            }
        });
        Meds.delete(c,med.id());check(HomeWidgets.state(c,"medicine",id,now).background()==R.drawable.widget_neutral,"Deleted medicine safe");
        Meds.prefs(c).edit().remove(HomeWidgets.pref(id)).commit();
        android.util.Log.i("iCanTests","ICAN_WIDGET_TESTS_PASSED");
    }
    void courseTests(Context c){
        LocalDate day=LocalDate.now();ZoneId zone=ZoneId.systemDefault();
        List<Course.Stage> stages=Arrays.asList(Course.Stage.interval(3,"A",420,120,6),Course.Stage.interval(9,"B",420,150,5),Course.Stage.interval(4,"C",420,180,4),Course.Stage.interval(4,"D",420,300,3),Course.Stage.interval(5,"E",420,120,2));
        Meds.Med med=new Meds.Med(7654322,"Course",30,Collections.singletonList(new Course.Plan(day,day,stages)));Meds.put(c,med);
        med=Meds.get(c,med.id());check(med.plans().get(0).stages().equals(stages),"Course JSON roundtrip");
        List<Course.Slot> slots=Course.slots(med.plans(),day);
        long first=slots.get(0).due(zone)+60000L, second=slots.get(1).due(zone)+60000L,third=slots.get(2).due(zone)+60000L;
        check(Meds.markAt(c,med,slots.get(0).key(),first),"First distinct slot");
        check(!Meds.markAt(c,med,slots.get(0).key(),second),"Stale action rejected");
        check(Meds.markAt(c,med,slots.get(1).key(),second),"Second distinct slot");
        check(Meds.status(c,med,third).taken()==2,"Two doses recorded");
        check(!Meds.markAt(c,med,slots.get(3).key(),third),"Future slot rejected");
        check(Meds.status(c,med,slots.get(3).due(zone)+60000L).missed()==1,"Missed dose");
        check(Meds.history(c,med,day,slots.get(3).due(zone)+60000L).contains("Пропущено"),"Missed history");
        List<Course.Plan> revision=Course.revise(med.plans(),day,day,Collections.singletonList(Course.Stage.interval(0,"Changed",480,120,3)),third,zone);
        Meds.Med revised=new Meds.Med(med.id(),med.name(),30,revision);Meds.put(c,revised);
        check(Meds.status(c,revised,third).taken()==2,"Today's history preserved after edit");
        check(Course.slots(revised.plans(),day.plusDays(1)).size()==3,"Next day applies edit");
        Meds.Med legacy=new Meds.Med(7654323,"Legacy","old",9,0,30);
        try(Store st=new Store(c)){check(st.markMed(legacy.id(),day.toEpochDay(),"legacy dose"),"Legacy journal fixture");}
        check(Meds.status(c,legacy,first).taken()==1,"Legacy daily mark migration");
        check(!Meds.markAt(c,legacy,Course.slots(legacy.plans(),day).get(0).key(),second),"Legacy duplicate blocked");
        Course.Stage overnight=Course.Stage.interval(1,"X",900,120,6);
        Meds.Med night=new Meds.Med(7654324,"Night",30,Collections.singletonList(new Course.Plan(day,day,Collections.singletonList(overnight))));
        Meds.put(c,night);night=Meds.get(c,night.id());
        long late=day.atTime(23,5).atZone(zone).toInstant().toEpochMilli();
        Course.Slot spill=Course.slots(night.plans(),day).get(5);
        check(Meds.status(c,night,late).next().key()==spill.key(),"Next alarm crosses midnight");
        check(!Meds.markAt(c,night,spill.key(),late),"No early overnight dose");
        long after=spill.due(zone)+60000L;
        check(Meds.status(c,night,after).active().key()==spill.key(),"Overnight slot active");
        check(Meds.markAt(c,night,spill.key(),after),"Overnight dose recorded");
        check(!Meds.markAt(c,night,spill.key(),after),"No duplicate overnight dose");
        check(Meds.status(c,night,after).taken()==1,"Next calendar day count");
        check(Meds.status(c,night,after).next()==null,"Final overnight dose ends course");
        List<Course.Plan> corrected=Course.revise(night.plans(),day.plusDays(1),day,Collections.singletonList(Course.Stage.interval(3,"X",420,120,6)),day.plusDays(1).atTime(7,38).atZone(zone).toInstant().toEpochMilli(),zone);
        Meds.put(c,new Meds.Med(night.id(),night.name(),30,corrected));
        Meds.Med fixed=Meds.get(c,night.id());
        long morning=day.plusDays(1).atTime(7,38).atZone(zone).toInstant().toEpochMilli();
        Meds.Status morningState=Meds.status(c,fixed,morning);
        check(morningState.taken()==1&&morningState.total()==7,"Night mark survives current day revision");
        check(morningState.due()&&morningState.active().clock().equals("07:00"),"Morning dose is markable");
        check(Meds.markAt(c,fixed,morningState.active().key(),morning),"Mark morning dose independently");
        check(Meds.status(c,fixed,morning).taken()==2,"Both marks preserved");
        check(!Meds.markAt(c,fixed,morningState.active().key(),morning),"No duplicate morning dose");
        Meds.delete(c,night.id());
        Meds.delete(c,revised.id());android.util.Log.i("iCanTests","ICAN_COURSE_TESTS_PASSED");
    }
    @Override public void onStart(){
        try{
            Context c=getTargetContext();Meds.prefs(c).edit().clear().putBoolean("auto_update",false).commit();
            Intent i=new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);MainActivity a=(MainActivity)startActivitySync(i);waitForIdleSync();
            runOnMainSync(()->{
                DashboardLayout g=grid(a.getWindow().getDecorView());check(g!=null,"Dashboard exists");check(g.getWidth()>0,"Dashboard measured");
                check(g.boxes.get("smoke").height()==g.boxes.get("coffee").height(),"Same row height");
                check(g.boxes.get("coffee").right==g.getWidth(),"Full row width");
                check(g.tiles.get("smoke").getChildAt(0).performLongClick(),"Long press enters editor");
            });waitForIdleSync();
            runOnMainSync(()->{
                DashboardLayout g=grid(a.getWindow().getDecorView());check(g.edit,"Editing");
                check(g.model.resize("smoke",2,1),"Resize draft");g.requestLayout();
                check(Actions.span(c,"smoke")==3,"Width not saved prematurely");
                click(a,"Убрать Кофе с экрана");check(Actions.homeVisible(c,"coffee"),"Hide not saved prematurely");
                click(a,"Отменить изменения");
            });waitForIdleSync();
            runOnMainSync(()->{
                DashboardLayout g=grid(a.getWindow().getDecorView());check(!g.edit&&g.model.keys.contains("coffee")&&g.model.width("smoke")==3,"Cancel restores original");
                click(a,"Редактировать экран");
            });waitForIdleSync();
            runOnMainSync(()->{
                DashboardLayout g=grid(a.getWindow().getDecorView());check(g.model.resize("smoke",4,1),"Resize");
                check(g.model.move("coffee","smoke"),"Swap");
                check(g.model.rows().get(0).equals(Arrays.asList("coffee","smoke")),"Exact swap");
                check(g.model.width("coffee")==4&&g.model.width("smoke")==2,"Slot sizes preserved");
                check(g.model.height("coffee")==1,"Slot height preserved");
                g.requestLayout();click(a,"Убрать Кофе с экрана");
                click(a,"Сохранить раскладку");
            });waitForIdleSync();
            runOnMainSync(()->{
                DashboardLayout g=grid(a.getWindow().getDecorView());check(!g.edit&&!g.model.keys.contains("coffee"),"Save hide");
                check(g.model.width("smoke")==6&&g.model.height("smoke")==0,"Remaining slot fills its row");
                check(Actions.available(c,"coffee"),"Hidden tracker still enabled");
                for(String k:g.model.keys){check(g.boxes.get(k).width()>0&&g.boxes.get(k).height()>0,"Nonempty "+k);}
                a.finish();
            });
            widgetTests(c);courseTests(c);Bundle result=new Bundle();result.putString("stream","\nICAN_UI_TESTS_PASSED\nICAN_WIDGET_TESTS_PASSED\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable t){Bundle result=new Bundle();result.putString("stream","\nICAN_UI_TESTS_FAILED: "+android.util.Log.getStackTraceString(t)+"\n");finish(Activity.RESULT_CANCELED,result);}
    }
}
