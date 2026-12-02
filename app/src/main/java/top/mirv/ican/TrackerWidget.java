package top.mirv.ican;
import android.appwidget.*;
import android.content.*;
import android.os.Bundle;
abstract class TrackerWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){
        for(int id:ids)HomeWidgets.update(c,m,id,HomeWidgets.key(getClass()));HomeWidgets.schedule(c);
    }
    @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle options){HomeWidgets.update(c,m,id,HomeWidgets.key(getClass()));}
    @Override public void onDeleted(Context c,int[] ids){
        for(int id:ids)Meds.prefs(c).edit().remove(HomeWidgets.pref(id)).apply();
        HomeWidgets.schedule(c);
    }
    @Override public void onDisabled(Context c){HomeWidgets.schedule(c);}
}
