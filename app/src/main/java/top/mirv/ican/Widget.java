package top.mirv.ican;
import android.appwidget.*;
import android.content.*;
import android.widget.*;
public final class Widget extends AppWidgetProvider {
    static void refresh(Context c){AppWidgetManager mgr=AppWidgetManager.getInstance(c);for(int id:mgr.getAppWidgetIds(new ComponentName(c,Widget.class)))update(c,mgr,id);HomeWidgets.refresh(c);}
    static void update(Context c,AppWidgetManager mgr,int id){
        String key=Meds.prefs(c).getString("widget_"+id,"smoke");RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.quick_widget);
        String label=Quick.counterLabel(c,key);if(Actions.available(c,key))try{Meds.Med m=Meds.get(c,Long.parseLong(key));if(m!=null){Meds.Status state=Meds.status(c,m,System.currentTimeMillis());label=m.name()+" · "+state.progress()+" · "+state.detail();}}catch(NumberFormatException ignored){}
        v.setTextViewText(R.id.quick_button,label);v.setContentDescription(R.id.quick_button,label);v.setOnClickPendingIntent(R.id.quick_button,Actions.available(c,key)?Quick.action(c,key,0):Quick.open(c));mgr.updateAppWidget(id,v);
    }
    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){for(int id:ids)update(c,m,id);HomeWidgets.schedule(c);}
    @Override public void onDisabled(Context c){HomeWidgets.schedule(c);}
    @Override public void onDeleted(Context c,int[] ids){for(int id:ids)Meds.prefs(c).edit().remove("widget_"+id).apply();HomeWidgets.schedule(c);}
}
