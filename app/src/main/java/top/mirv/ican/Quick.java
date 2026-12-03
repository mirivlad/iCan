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
        if(item==null&&due==0)try{
            Meds.Med m=Meds.get(c,Long.parseLong(key));if(m==null)return open(c);
            Meds.Status state=Meds.status(c,m,System.currentTimeMillis());
            if(!state.due())return open(c);due=state.active().key();
        }catch(NumberFormatException e){return open(c);}
        if(item!=null&&item.input())return PendingIntent.getActivity(c,0,new Intent(c,EntryActivity.class).setData(Uri.parse("ican://entry/"+key)).putExtra("key",key).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Intent i=new Intent(c,QuickReceiver.class).setAction(LOG).setData(Uri.parse("ican://log/"+key+"/"+due)).putExtra("key",key).putExtra("due",due);
        return PendingIntent.getBroadcast(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    static PendingIntent open(Context c){return PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
    static boolean enabled(Context c){return nm(c).areNotificationsEnabled();}
    static String label(Context c,String key){if(!Actions.available(c,key))return "—";Actions.Item i=Actions.get(c,key);if(i!=null)return "+ "+i.icon()+" "+(i.key().equals("smoke")||i.key().equals("coffee")?"":i.name());return "💊 "+Actions.title(c,key);}
    static int todayCount(Context c,String kind){
        int boundary=Meds.prefs(c).getInt("boundary",5);ZoneId zone=ZoneId.systemDefault();
        LocalDate day=Day.date(System.currentTimeMillis(),boundary,zone);
        try(Store s=new Store(c)){return s.count(kind,Day.start(day,boundary,zone),Day.start(day.plusDays(1),boundary,zone));}
    }
    static boolean counter(String key){return key.equals("smoke")||key.equals("coffee");}
    static String counterLabel(Context c,String key){
        return counter(key)&&Actions.available(c,key)?"+ "+Actions.icon(c,key)+" "+todayCount(c,key):label(c,key);
    }
    static String feedback(Context c,String key,boolean changed){
        if(!changed)return "Не записано: уже отмечено или недоступно";
        return "✓ "+Actions.title(c,key)+" — записано"+(counter(key)?" · сегодня "+todayCount(c,key):"");
    }
    static boolean log(Context c,String key,long due){
        boolean changed=false;
        Actions.Item item=Actions.get(c,key);if(item!=null){changed=Actions.log(c,item);}
        else try{Meds.Med m=Meds.get(c,Long.parseLong(key));if(m!=null&&due!=0){
            changed=Meds.mark(c,m,due);if(changed){nm(c).cancel("med:"+m.id(),1);schedule(c,m);}
        }}catch(NumberFormatException ignored){}
        String status=feedback(c,key,changed);
        // Keep confirmation visible in the shade, not just in a transient Toast.
        Meds.prefs(c).edit().putString("quick_status",status).putLong("quick_status_at",System.currentTimeMillis()).apply();
        refresh(c);android.widget.Toast.makeText(c,status,android.widget.Toast.LENGTH_SHORT).show();
        return changed;
    }
    static void refresh(Context c){
        Widget.refresh(c); shortcuts(c);MainActivity.notifyChange();
    }
    static void shortcuts(Context c){
        channels(c);android.content.SharedPreferences prefs=Meds.prefs(c);String selected=prefs.getString("shortcuts","");
        if(selected.isEmpty()||!enabled(c)){nm(c).cancel(10);return;}
        long at=prefs.getLong("quick_status_at",0);
        String status=prefs.getString("quick_status","");
        String summary=status.isEmpty()?"Нажми, чтобы записать событие":status+" · "+java.time.format.DateTimeFormatter.ofPattern("HH:mm").format(Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()));
        Notification.Builder b=new Notification.Builder(c,SHORTCUTS).setSmallIcon(R.drawable.ic_notify).setContentTitle("iCan • Быстрые отметки").setContentText(summary).setStyle(new Notification.BigTextStyle().bigText(summary)).setContentIntent(open(c)).setOngoing(true).setOnlyAlertOnce(true).setVisibility(Notification.VISIBILITY_PRIVATE);
        if(at>0)b.setWhen(at).setShowWhen(true);else b.setShowWhen(false);
        int n=0;for(String key:selected.split(",")){if(n==3)break;if(label(c,key).equals("—"))continue;
            b.addAction(new Notification.Action.Builder(null,counterLabel(c,key),action(c,key,0)).build());n++;}
        if(n==0){nm(c).cancel(10);return;}nm(c).notify(10,b.build());
    }
    static PendingIntent alarm(Context c,long id){
        return PendingIntent.getBroadcast(c,0,new Intent(c,QuickReceiver.class).setAction(ALARM).setData(Uri.parse("ican://alarm/"+id)).putExtra("id",id),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    static void cancel(Context c,long id){c.getSystemService(AlarmManager.class).cancel(alarm(c,id));nm(c).cancel("med:"+id,1);}
    static void scheduleAll(Context c){channels(c);for(Meds.Med m:Meds.all(c)){reconcile(c,m);schedule(c,m);}shortcuts(c);Widget.refresh(c);}
    static void reconcile(Context c,Meds.Med m){
        long now=System.currentTimeMillis();Meds.Status state=Meds.status(c,m,now);
        for(android.service.notification.StatusBarNotification n:nm(c).getActiveNotifications()){
            if(("med:"+m.id()).equals(n.getTag())&&(!state.due()||n.getNotification().extras.getLong("slot",-1)!=state.active().key()))nm(c).cancel("med:"+m.id(),1);
        }
        // Opening the app at the scheduled minute must not cancel the first reminder.
        if(state.due()&&now-state.active().due(ZoneId.systemDefault())<60000L)notifyDose(c,m,state.active(),true);
    }
    static void reconcileAll(Context c){for(Meds.Med m:Meds.all(c))reconcile(c,m);}
    static void notifyDose(Context c,Meds.Med m,Course.Slot slot,boolean quietRepeat){
        if(!enabled(c))return;channels(c);android.os.Bundle extras=new android.os.Bundle();extras.putLong("slot",slot.key());
        Notification n=new Notification.Builder(c,REMIND).setSmallIcon(R.drawable.ic_notify).setContentTitle("Пора принять лекарство")
          .setContentText(m.name()+" — "+slot.dose()+" · "+slot.clock()).setContentIntent(open(c)).setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(false)
          .setOnlyAlertOnce(quietRepeat).addExtras(extras)
          .addAction(new Notification.Action.Builder(null,"Принято",action(c,Long.toString(m.id()),slot.key())).build()).build();
        nm(c).notify("med:"+m.id(),1,n);
    }
    static void schedule(Context c,Meds.Med m){
        long now=System.currentTimeMillis();ZoneId zone=ZoneId.systemDefault();
        Meds.Status state=Meds.status(c,m,now);Course.Slot next=state.next(),active=state.active();
        long when=next==null?Long.MAX_VALUE:next.due(zone);
        if(state.due()&&next!=null&&active.day().equals(next.day())){
            long due=active.due(zone),step=m.repeat()*60000L;
            long repeat=due+((now-due)/step+1)*step;
            if(repeat<when)when=repeat;
        }
        AlarmManager a=c.getSystemService(AlarmManager.class);
        if(when==Long.MAX_VALUE){a.cancel(alarm(c,m.id()));return;}
        try{
            if(Build.VERSION.SDK_INT<31||a.canScheduleExactAlarms())a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,alarm(c,m.id()));
            else a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,alarm(c,m.id()));
        }catch(SecurityException ex){a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,alarm(c,m.id()));}
    }
    static void onAlarm(Context c,long id){
        Meds.Med m=Meds.get(c,id);if(m==null)return;long now=System.currentTimeMillis();
        Meds.Status state=Meds.status(c,m,now);Course.Slot slot=state.active();
        if(state.due()){
            // A delayed alarm for a previous date must not notify outside today's schedule.
            long elapsed=now-slot.due(ZoneId.systemDefault());
            boolean hasLaterToday=state.next()!=null&&state.next().day().equals(slot.day());
            if(elapsed<Math.min(m.repeat()*60000L,3600000L)||hasLaterToday)notifyDose(c,m,slot,false);
            else reconcile(c,m);
        }else nm(c).cancel("med:"+id,1);
        schedule(c,m);refresh(c);
    }
}
