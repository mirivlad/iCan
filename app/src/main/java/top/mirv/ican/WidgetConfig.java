package top.mirv.ican;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.Bundle;
import java.util.*;
public final class WidgetConfig extends Activity {
    @Override public void onCreate(Bundle b){super.onCreate(b);setResult(RESULT_CANCELED);
        int id=getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID);if(id==AppWidgetManager.INVALID_APPWIDGET_ID){finish();return;}
        List<String> keys=Actions.keys(this);
        if(keys.isEmpty()){new AlertDialog.Builder(this).setMessage("Сначала включите шаблоны в настройках iCan").setPositiveButton("OK",(d,w)->finish()).setOnCancelListener(d->finish()).show();return;}
        String[] names=keys.stream().map(k->Quick.label(this,k)).toArray(String[]::new);
        new AlertDialog.Builder(this).setTitle("Что отмечать виджетом?").setItems(names,(d,i)->{Meds.prefs(this).edit().putString("widget_"+id,keys.get(i)).commit();Widget.update(this,AppWidgetManager.getInstance(this),id);setResult(RESULT_OK,new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id));finish();}).setOnCancelListener(d->finish()).show();
    }
}
