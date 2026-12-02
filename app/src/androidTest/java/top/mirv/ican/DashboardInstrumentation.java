package top.mirv.ican;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Runs in a disposable emulator with synthetic state; no extra runtime dependencies. */
public final class DashboardInstrumentation extends Instrumentation {
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
    View find(View v,String desc){if(desc.contentEquals(v.getContentDescription()==null?"":v.getContentDescription()))return v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View f=find(g.getChildAt(i),desc);if(f!=null)return f;}}return null;}
    DashboardLayout grid(View v){if(v instanceof DashboardLayout)return (DashboardLayout)v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){DashboardLayout f=grid(g.getChildAt(i));if(f!=null)return f;}}return null;}
    void click(MainActivity a,String desc){View v=find(a.getWindow().getDecorView(),desc);check(v!=null,"Missing "+desc);check(v.performClick(),"Click "+desc);}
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
            Bundle result=new Bundle();result.putString("stream","\nICAN_UI_TESTS_PASSED\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable t){Bundle result=new Bundle();result.putString("stream","\nICAN_UI_TESTS_FAILED: "+android.util.Log.getStackTraceString(t)+"\n");finish(Activity.RESULT_CANCELED,result);}
    }
}
