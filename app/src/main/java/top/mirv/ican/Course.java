package top.mirv.ican;
import java.time.*;
import java.util.*;

final class Course {
    static final LocalDate LEGACY = LocalDate.of(1970,1,1);
    record Stage(int days,String dose,List<Integer> minutes) {
        Stage {
            minutes=Collections.unmodifiableList(new ArrayList<>(minutes));
            if(days<0||days>36500||dose.trim().isEmpty()||minutes.isEmpty()||minutes.size()>1440)throw new IllegalArgumentException("Некорректный этап");
            int prev=-1;for(int m:minutes){if(m<=prev||m>=1440)throw new IllegalArgumentException("Время должно идти по возрастанию в пределах суток");prev=m;}
        }
        static Stage interval(int days,String dose,int first,int step,int count){
            if(first<0||first>=1440||step<1||step>1440||count<1||count>1440||first+(long)step*(count-1)>=1440)throw new IllegalArgumentException("Приёмы выходят за пределы суток");
            List<Integer> times=new ArrayList<>();for(int i=0;i<count;i++)times.add(first+i*step);return new Stage(days,dose,times);
        }
    }
    record Plan(LocalDate effective,LocalDate start,List<Stage> stages) {
        Plan {
            stages=Collections.unmodifiableList(new ArrayList<>(stages));
            if(stages.isEmpty()||stages.size()>100)throw new IllegalArgumentException("Добавьте этапы");
            for(int i=0;i<stages.size()-1;i++)if(stages.get(i).days()==0)throw new IllegalArgumentException("Только последний этап может быть бессрочным");
        }
        Stage stage(LocalDate date){
            long offset=date.toEpochDay()-start.toEpochDay();if(offset<0)return null;
            for(Stage s:stages){if(s.days()==0||offset<s.days())return s;offset-=s.days();}return null;
        }
    }
    record Slot(LocalDate day,int ordinal,int minute,String dose) {
        // Old journal keys were epoch days; the new range never overlaps them.
        long key(){return 1000000000L+day.toEpochDay()*2048L+ordinal;}
        boolean valid(ZoneId zone){return !zone.getRules().getValidOffsets(day.atStartOfDay().plusMinutes(minute)).isEmpty();}
        long due(ZoneId zone){return day.atStartOfDay().plusMinutes(minute).atZone(zone).toInstant().toEpochMilli();}
        String clock(){return String.format(Locale.ROOT,"%02d:%02d",minute/60,minute%60);}
    }
    static Plan plan(List<Plan> plans,LocalDate date){
        Plan p=null;for(Plan candidate:plans)if(!candidate.effective().isAfter(date))p=candidate;return p;
    }
    static List<Slot> slots(List<Plan> plans,LocalDate date){
        Plan p=plan(plans,date);Stage s=p==null?null:p.stage(date);List<Slot> out=new ArrayList<>();
        if(s!=null)for(int i=0;i<s.minutes().size();i++)out.add(new Slot(date,i,s.minutes().get(i),s.dose()));return out;
    }
    static Slot nextDay(List<Plan> plans,LocalDate after){
        LocalDate date=after.plusDays(1);
        // Jump directly over gaps and finished revisions, not day by day.
        for(int i=0;i<=plans.size();i++){
            Plan p=plan(plans,date);LocalDate candidate=date;
            if(p!=null&&candidate.isBefore(p.start()))candidate=p.start();
            Plan next=null;for(Plan q:plans)if(q.effective().isAfter(date)){next=q;break;}
            if(p!=null&&(next==null||candidate.isBefore(next.effective()))){
                List<Slot> slots=slots(plans,candidate);if(!slots.isEmpty())return slots.get(0);
            }
            if(next==null)return null;date=next.effective();
        }return null;
    }
    static List<Plan> revise(List<Plan> old,LocalDate today,LocalDate start,List<Stage> stages){
        LocalDate effective=today.plusDays(1);
        List<Plan> result=new ArrayList<>();for(Plan p:old)if(p.effective().isBefore(effective))result.add(p);
        if(result.isEmpty()||plan(result,today)==null||plan(result,today).stage(today)==null)effective=today;
        final LocalDate cutoff=effective;result.removeIf(p->!p.effective().isBefore(cutoff));
        result.add(new Plan(effective,start,stages));return result;
    }
}
