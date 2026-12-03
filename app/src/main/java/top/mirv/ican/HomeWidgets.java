package top.mirv.ican;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.net.Uri;
import android.os.Build;
import android.widget.RemoteViews;
import java.time.*;
import java.util.*;

final class HomeWidgets {
    static final String ROLLOVER="top.mirv.ican.WIDGET_ROLLOVER";
    static final Class<?>[] PROVIDERS={SmokeWidget.class,SleepWidget.class,PressureWidget.class,MedicineWidget.class};
    static String pref(int id){return "medicine_widget_"+id;}
    record State(String title,String value,String detail,int background,PendingIntent action){}
    static String num(double n){return n==Math.rint(n)?Long.toString((long)n):String.format(Locale.getDefault(),"%.1f",n);}
    static State state(Context c,String key,int id,long now){
        ZoneId zone=ZoneId.systemDefault();
        int boundary=Meds.prefs(c).getInt("boundary",5);
        LocalDate day=Day.date(now,boundary,zone);
        long from=Day.start(day,boundary,zone),until=Day.start(day.plusDays(1),boundary,zone);
        if(key.equals("medicine")){
            long medId=Meds.prefs(c).getLong(pref(id),-1);
            Meds.Med med=Meds.get(c,medId);
            if(med==null)return new State("Лекарство","—","Выбрать",R.drawable.widget_neutral,configure(c,id));
            Meds.Status state=Meds.status(c,med,now);
            int background=state.due()?R.drawable.widget_pending:state.taken()>0?R.drawable.widget_taken:R.drawable.widget_neutral;
            if(state.total()==0)background=R.drawable.widget_neutral;
            PendingIntent action=state.due()?Quick.action(c,Long.toString(med.id()),state.active().key()):Quick.open(c);
            return new State(med.name(),state.total()==0?"—":state.progress(),state.detail(),background,action);
        }
        Actions.Item item=Actions.get(c,key);
        String title=switch(key){case "smoke"->"Сигареты";case "sleep"->"Сон";default->"Давление";};
        if(item==null||!item.enabled())return new State(title,"—","Отключено",R.drawable.widget_neutral,Quick.open(c));
        try(Store s=new Store(c)){
            if(key.equals("smoke"))return new State(title,Integer.toString(s.count("smoke",from,until)),"Сегодня · +1",R.drawable.widget_bg,Quick.action(c,key,0));
            List<Store.Event> events=s.events("kind=? AND time>=? AND time<?",new String[]{key,Long.toString(from),Long.toString(until)},key.equals("bp")?"1":null);
            if(key.equals("sleep")){
                double hours=0;boolean has=false;for(Store.Event e:events)if(e.a()!=null){hours+=e.a();has=true;}
                return new State(title,has?num(hours)+" ч":"—","Добавить сон",R.drawable.widget_sleep_bg,Quick.action(c,key,0));
            }
            Store.Event e=events.isEmpty()?null:events.get(0);
            String value=e==null||e.a()==null||e.b()==null?"—":num(e.a())+"/"+num(e.b());
            String detail=e!=null&&e.c()!=null?"Пульс "+num(e.c())+" · сегодня":"Ввести измерение";
            return new State(title,value,detail,R.drawable.widget_pressure_bg,Quick.action(c,key,0));
        }
    }
    static PendingIntent configure(Context c,int id){
        Intent i=new Intent(c,MedicineWidgetConfig.class).setData(Uri.parse("ican://medicine-widget/"+id)).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c,id,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    static RemoteViews views(Context c,String key,int id,long now){
        int layout=switch(key){case "smoke"->R.layout.widget_smoke;case "sleep"->R.layout.widget_sleep;case "bp"->R.layout.widget_pressure;default->R.layout.widget_medicine;};
        State state=state(c,key,id,now);RemoteViews v=new RemoteViews(c.getPackageName(),layout);
        v.setTextViewText(R.id.widget_title,state.title());v.setTextViewText(R.id.widget_value,state.value());v.setTextViewText(R.id.widget_detail,state.detail());
        v.setInt(R.id.widget_root,"setBackgroundResource",state.background());
        v.setContentDescription(R.id.widget_root,state.title()+", "+(key.equals("medicine")&&state.value().equals("✓")?"Принято":key.equals("medicine")&&state.value().equals("✗")?"Не принято":state.value())+", "+state.detail());
        v.setOnClickPendingIntent(R.id.widget_root,state.action());return v;
    }
    static String key(Class<?> provider){if(provider==SmokeWidget.class)return "smoke";if(provider==SleepWidget.class)return "sleep";if(provider==PressureWidget.class)return "bp";return "medicine";}
    static void update(Context c,AppWidgetManager manager,int id,String key){manager.updateAppWidget(id,views(c,key,id,System.currentTimeMillis()));}
    static void refresh(Context c){
        AppWidgetManager manager=AppWidgetManager.getInstance(c);
        for(Class<?> type:PROVIDERS)for(int id:manager.getAppWidgetIds(new ComponentName(c,type)))update(c,manager,id,key(type));
        schedule(c);
    }
    static long nextRollover(long now,int boundary,ZoneId zone){
        LocalDate date=Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
        long midnight=date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli();
        long dayBoundary=Day.start(Day.date(now,boundary,zone).plusDays(1),boundary,zone);
        return Math.min(midnight,dayBoundary);
    }
    static void schedule(Context c){
        AppWidgetManager manager=AppWidgetManager.getInstance(c);boolean any=!Meds.all(c).isEmpty()||!Meds.prefs(c).getString("shortcuts","").isEmpty();
        for(Class<?> type:PROVIDERS)if(manager.getAppWidgetIds(new ComponentName(c,type)).length>0)any=true;
        if(manager.getAppWidgetIds(new ComponentName(c,Widget.class)).length>0)any=true;
        PendingIntent alarm=PendingIntent.getBroadcast(c,0,new Intent(c,QuickReceiver.class).setAction(ROLLOVER),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        AlarmManager am=c.getSystemService(AlarmManager.class);
        if(!any){am.cancel(alarm);return;}
        long next=nextRollover(System.currentTimeMillis(),Meds.prefs(c).getInt("boundary",5),ZoneId.systemDefault());
        try{
            if(Build.VERSION.SDK_INT<31||am.canScheduleExactAlarms())am.setExactAndAllowWhileIdle(AlarmManager.RTC,next,alarm);
            else am.setAndAllowWhileIdle(AlarmManager.RTC,next,alarm);
        }catch(SecurityException ex){am.setAndAllowWhileIdle(AlarmManager.RTC,next,alarm);}
    }
}
