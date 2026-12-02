package top.mirv.ican;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.Bundle;
import java.util.*;
public final class MedicineWidgetConfig extends Activity {
    @Override public void onCreate(Bundle b){
        if(Meds.prefs(this).getString("theme","light").equals("dark"))setTheme(android.R.style.Theme_Material_Dialog_NoActionBar);
        super.onCreate(b);setResult(RESULT_CANCELED);
        int id=getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID);
        AppWidgetManager manager=AppWidgetManager.getInstance(this);
        AppWidgetProviderInfo info=manager.getAppWidgetInfo(id);
        if(info==null||!new ComponentName(this,MedicineWidget.class).equals(info.provider)){finish();return;}
        List<Meds.Med> meds=Meds.all(this);
        if(meds.isEmpty()){new AlertDialog.Builder(this).setTitle("Нет лекарств").setMessage("Добавьте расписание приёма в настройках iCan, затем добавьте виджет.").setPositiveButton("Открыть iCan",(d,w)->{startActivity(new Intent(this,MainActivity.class));finish();}).setNegativeButton("Отмена",(d,w)->finish()).setOnCancelListener(d->finish()).show();return;}
        String[] names=meds.stream().map(m->m.name()+" · "+m.dose()+" · "+m.clock()).toArray(String[]::new);
        new AlertDialog.Builder(this).setTitle("Какое лекарство отмечать?").setItems(names,(d,i)->{
            Meds.prefs(this).edit().putLong(HomeWidgets.pref(id),meds.get(i).id()).commit();
            HomeWidgets.update(this,manager,id,"medicine");HomeWidgets.schedule(this);
            setResult(RESULT_OK,new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id));finish();
        }).setNegativeButton("Отмена",(d,w)->finish()).setOnCancelListener(d->finish()).show();
    }
}
