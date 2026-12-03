package top.mirv.ican;
import android.content.*;
import org.json.*;
import java.util.*;
import java.time.*;

final class Meds {
    record Med(long id,String name,int repeat,List<Course.Plan> plans) {
        Med { plans=Collections.unmodifiableList(new ArrayList<>(plans)); }
        Med(long id,String name,String dose,int hour,int minute,int repeat){
            this(id,name,repeat,Collections.singletonList(new Course.Plan(Course.LEGACY,Course.LEGACY,Collections.singletonList(new Course.Stage(0,dose,Collections.singletonList(hour*60+minute))))));
        }
        Course.Plan latest(){return plans.get(plans.size()-1);}
        String dose(){return latest().stages().get(0).dose();}
        String clock(){int m=latest().stages().get(0).minutes().get(0);return String.format(Locale.ROOT,"%02d:%02d",m/60,m%60);}
        String summary(){return latest().stages().size()>1?"Курс · "+latest().stages().size()+" этап.":dose()+" · "+clock()+" · "+latest().stages().get(0).minutes().size()+" приём./день";}
    }
    record Status(LocalDate day,Course.Slot active,Course.Slot next,int taken,int total,int missed,boolean due) {
        String progress(){return taken+"/"+total;}
        String detail(){return due?active.clock()+" · пора":next!=null?next.clock()+(next.calendarDay().equals(day)?"":" · "+next.calendarDay().format(java.time.format.DateTimeFormatter.ofPattern("dd.MM"))):total>0?"На сегодня всё":"Курс не активен";}
    }
    static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("settings",0);}
    static List<Med> all(Context c){
        List<Med> result=new ArrayList<>();
        try{JSONArray arr=new JSONArray(prefs(c).getString("meds","[]"));
            for(int i=0;i<arr.length();i++){
                JSONObject o=arr.getJSONObject(i);
                if(!o.has("plans")){result.add(new Med(o.getLong("id"),o.getString("name"),o.getString("dose"),o.getInt("hour"),o.getInt("minute"),o.getInt("repeat")));continue;}
                List<Course.Plan> plans=new ArrayList<>();JSONArray p=o.getJSONArray("plans");
                for(int j=0;j<p.length();j++){JSONObject q=p.getJSONObject(j);List<Course.Stage> stages=new ArrayList<>();JSONArray a=q.getJSONArray("stages");
                    for(int k=0;k<a.length();k++){JSONObject s=a.getJSONObject(k);List<Integer> mins=new ArrayList<>();JSONArray t=s.getJSONArray("minutes");for(int l=0;l<t.length();l++)mins.add(t.getInt(l));stages.add(new Course.Stage(s.getInt("days"),s.getString("dose"),mins));}
                    plans.add(new Course.Plan(LocalDate.parse(q.getString("effective")),LocalDate.parse(q.getString("start")),stages));}
                result.add(new Med(o.getLong("id"),o.getString("name"),o.getInt("repeat"),plans));
            }
        }catch(JSONException e){throw new IllegalStateException(e);}
        return result;
    }
    static Med get(Context c,long id){for(Med m:all(c))if(m.id()==id)return m;return null;}
    static void put(Context c,Med m){List<Med> list=all(c);list.removeIf(x->x.id()==m.id());list.add(m);write(c,list);}
    static void delete(Context c,long id){List<Med> list=all(c);list.removeIf(x->x.id()==id);write(c,list);}
    static void write(Context c,List<Med> list){
        JSONArray arr=new JSONArray();try{for(Med m:list){JSONArray plans=new JSONArray();for(Course.Plan p:m.plans()){JSONArray stages=new JSONArray();for(Course.Stage s:p.stages())stages.put(new JSONObject().put("days",s.days()).put("dose",s.dose()).put("minutes",new JSONArray(s.minutes())));plans.put(new JSONObject().put("effective",p.effective().toString()).put("start",p.start().toString()).put("stages",stages));}
            arr.put(new JSONObject().put("id",m.id()).put("name",m.name()).put("repeat",m.repeat()).put("plans",plans));}}catch(JSONException e){throw new IllegalStateException(e);}
        prefs(c).edit().putString("meds",arr.toString()).commit();
    }
    static boolean taken(Store s,Med m,Course.Slot slot){return s.medTaken(m.id(),slot.key())||(slot.ordinal()==0&&s.medTaken(m.id(),slot.day().toEpochDay()));}
    static boolean taken(Context c,Med m,Course.Slot slot){try(Store s=new Store(c)){return taken(s,m,slot);}}
    static Status status(Context c,Med m,long now){
        ZoneId zone=ZoneId.systemDefault();LocalDate day=Instant.ofEpochMilli(now).atZone(zone).toLocalDate();List<Course.Slot> slots=Course.calendarSlots(m.plans(),day);
        Course.Slot active=null,next=null;int n=0,missed=0;
        try(Store s=new Store(c)){for(Course.Slot slot:slots){boolean done=taken(s,m,slot);if(done)n++;
            if(!slot.valid(zone)){if(!done&&slot.due(zone)<=now)missed++;continue;}
            if(slot.due(zone)<=now){if(active!=null&&!taken(s,m,active))missed++;active=slot;}
            else if(!done&&next==null)next=slot;}
            boolean due=active!=null&&!taken(s,m,active);
            if(next==null){
                // A late slot of today's course day may occur tomorrow, even on the last course day.
                for(Course.Slot candidate:Course.slots(m.plans(),day))if(candidate.valid(zone)&&candidate.due(zone)>now&&!taken(s,m,candidate)){next=candidate;break;}
                if(next==null){
                    Course.Slot first=Course.nextDay(m.plans(),day);
                    while(first!=null&&next==null){
                        LocalDate nextDate=first.day();
                        for(Course.Slot candidate:Course.slots(m.plans(),nextDate))if(candidate.valid(zone)&&candidate.due(zone)>now&&!taken(s,m,candidate)){next=candidate;break;}
                        if(next==null)first=Course.nextDay(m.plans(),nextDate);
                    }
                }
            }
            return new Status(day,active,next,n,slots.size(),missed,due);}
    }
    static boolean mark(Context c,Med m,long key){return markAt(c,m,key,System.currentTimeMillis());}
    static boolean markAt(Context c,Med m,long key,long now){
        synchronized(Meds.class){
            Status state=status(c,m,now);Course.Slot slot=state.active();
            if(!state.due()||slot==null||slot.key()!=key)return false;
            try(Store s=new Store(c)){if(taken(s,m,slot))return false;return s.markMedAt(m.id(),slot.key(),m.name()+" — "+slot.dose()+" ("+slot.clock()+")",now);}
        }
    }
    static String history(Context c,Med m,LocalDate date,long now){
        List<Course.Slot> slots=Course.calendarSlots(m.plans(),date);StringBuilder b=new StringBuilder();Course.Plan plan=Course.plan(m.plans(),date);
        boolean unknown=plan!=null&&plan.effective().equals(Course.LEGACY)&&date.isBefore(LocalDate.now());
        try(Store s=new Store(c)){for(int i=0;i<slots.size();i++){Course.Slot slot=slots.get(i);boolean passed=i+1<slots.size()?slots.get(i+1).due(ZoneId.systemDefault())<=now:date.isBefore(Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate());
            b.append(slot.clock()).append(" · ").append(slot.dose()).append(" · ").append(taken(s,m,slot)?"Принято":!slot.valid(ZoneId.systemDefault())?"Нет местного времени (перевод часов)":passed?(unknown?"Нет отметки (старое расписание)":"Пропущено"):slot.due(ZoneId.systemDefault())<=now?"Ожидает отметки":"Запланировано").append('\n');}}
        return b.length()==0?"Нет запланированных приёмов":b.toString();
    }
}
