package top.mirv.ican;
import android.app.*;
import android.content.*;
import android.os.Build;
import android.net.Uri;
import java.time.*;
import java.util.*;
final class Quick {
    static final String LOG="top.mirv.ican.LOG", ALARM="top.mirv.ican.ALARM", CHANGE="top.mirv.ican.CHANGE";
    static final String REMIND="medications", SHORTCUTS="quick_actions";
    static NotificationManager nm(Context c){return c.getSystemService(NotificationManager.class);}
    static void channels(Context c){
        NotificationChannel m=new NotificationChannel(REMIND,"Напоминания о лекарствах",NotificationManager.IMPORTANCE_HIGH);
        m.setDescription("Запланированный приём и повтор, пока не отмечен");
        m.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
        nm(c).createNotificationChannel(m);
        NotificationChannel q=new NotificationChannel(SHORTCUTS,"Быстрые отметки",NotificationManager.IMPORTANCE_LOW);
        q.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);nm(c).createNotificationChannel(q);
    }
    static PendingIntent action(Context c,String key,long due){
        Actions.Item item=Actions.get(c,key);
        if(item!=null&&item.input())return PendingIntent.getActivity(c,0,new Intent(c,EntryActivity.class).setData(Uri.parse("ican://entry/"+key)).putExtra("key",key).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Intent i=new Intent(c,QuickReceiver.class).setAction(LOG).setData(Uri.parse("ican://log/"+key+"/"+due)).putExtra("key",key).putExtra("due",due);
        return PendingIntent.getBroadcast(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    static PendingIntent open(Context c){return PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
    static boolean enabled(Context c){return nm(c).areNotificationsEnabled();}
    static String label(Context c,String key){if(!Actions.available(c,key))return "—";Actions.Item i=Actions.get(c,key);if(i!=null)return "+ "+i.icon()+" "+(i.key().equals("smoke")||i.key().equals("coffee")?"":i.name());return "💊 "+Actions.title(c,key);}
    static void log(Context c,String key,long due){
        boolean changed=false;
        Actions.Item item=Actions.get(c,key);if(item!=null){changed=Actions.log(c,item);}
        else try{Meds.Med m=Meds.get(c,Long.parseLong(key));if(m!=null){long target=due==0?m.today():due;if(Meds.dayKey(target)==LocalDate.now().toEpochDay()){changed=Meds.mark(c,m,target);nm(c).cancel("med:"+m.id(),1);schedule(c,m);}}}catch(NumberFormatException ignored){}
        refresh(c);android.widget.Toast.makeText(c,changed?"Записано":"Уже отмечено или недоступно",android.widget.Toast.LENGTH_SHORT).show();
    }
    static void refresh(Context c){
        Widget.refresh(c); shortcuts(c);MainActivity.notifyChange();
    }
    static void shortcuts(Context c){
        channels(c);String selected=Meds.prefs(c).getString("shortcuts","");
        if(selected.isEmpty()||!enabled(c)){nm(c).cancel(10);return;}
        Notification.Builder b=new Notification.Builder(c,SHORTCUTS).setSmallIcon(R.drawable.ic_notify).setContentTitle("iCan • Быстрые отметки").setContentIntent(open(c)).setOngoing(true).setOnlyAlertOnce(true).setVisibility(Notification.VISIBILITY_PRIVATE);
        int n=0;for(String key:selected.split(",")){if(n==3)break;if(label(c,key).equals("—"))continue;
            b.addAction(new Notification.Action.Builder(null,label(c,key),action(c,key,0)).build());n++;}
        if(n==0){nm(c).cancel(10);return;}nm(c).notify(10,b.build());
    }
    static PendingIntent alarm(Context c,long id){
        return PendingIntent.getBroadcast(c,0,new Intent(c,QuickReceiver.class).setAction(ALARM).setData(Uri.parse("ican://alarm/"+id)).putExtra("id",id),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    static void cancel(Context c,long id){c.getSystemService(AlarmManager.class).cancel(alarm(c,id));nm(c).cancel("med:"+id,1);}
    static void scheduleAll(Context c){channels(c);for(Meds.Med m:Meds.all(c))schedule(c,m);shortcuts(c);}
    static void schedule(Context c,Meds.Med m){
        long now=System.currentTimeMillis(),due=m.today(),next=m.due(LocalDate.now().plusDays(1));
        long when=due;
        if(Meds.taken(c,m,due))when=next;
        else if(now>=due){long step=m.repeat()*60000L;when=due+((now-due)/step+1)*step;if(when>=next||when>=LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())when=next;}
        AlarmManager a=c.getSystemService(AlarmManager.class);
        if(Build.VERSION.SDK_INT<31||a.canScheduleExactAlarms())a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,alarm(c,m.id()));
        else a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,alarm(c,m.id()));
    }
    static void onAlarm(Context c,long id){
        Meds.Med m=Meds.get(c,id);if(m==null)return;long due=m.today(),now=System.currentTimeMillis();
        if(now>=due&&!Meds.taken(c,m,due)&&enabled(c)){
            channels(c);
            Notification n=new Notification.Builder(c,REMIND).setSmallIcon(R.drawable.ic_notify).setContentTitle("Пора принять лекарство").setContentText(m.name()+" — "+m.dose()).setContentIntent(open(c)).setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(false)
              .addAction(new Notification.Action.Builder(null,"Принято",action(c,Long.toString(m.id()),due)).build()).build();
            nm(c).notify("med:"+id,1,n);
        }schedule(c,m);
    }
}
