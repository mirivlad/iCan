package top.mirv.ican;
import java.time.*;
import java.util.*;
final class CourseTest {
    static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
    static void bad(Runnable r){try{r.run();throw new AssertionError("Invalid input accepted");}catch(IllegalArgumentException expected){}}
    public static void main(String[] args){
        LocalDate start=LocalDate.of(2026,12,3);
        List<Course.Stage> stages=Arrays.asList(Course.Stage.interval(3,"A",420,120,6),Course.Stage.interval(9,"B",420,150,5),Course.Stage.interval(4,"C",420,180,4),Course.Stage.interval(4,"D",420,300,3),Course.Stage.interval(5,"E",420,120,2));
        List<Course.Plan> plans=Collections.singletonList(new Course.Plan(start,start,stages));
        check(Course.slots(plans,start.minusDays(1)).isEmpty(),"Future course");
        int[] counts={6,6,6,5,5,5,5,5,5,5,5,5,4,4,4,4,3,3,3,3,2,2,2,2,2};
        Set<Long> keys=new HashSet<>();
        for(int i=0;i<counts.length;i++){List<Course.Slot> slots=Course.slots(plans,start.plusDays(i));check(slots.size()==counts[i],"Day "+i);for(Course.Slot s:slots)check(keys.add(s.key()),"Unique identity");}
        check(Course.nextDay(plans,start.minusDays(15)).day().equals(start),"Jump to future course");
        check(Course.nextDay(plans,start.plusDays(24))==null,"Course finishes");
        check(Course.slots(plans,start.plusDays(25)).isEmpty(),"No doses after end");
        List<Course.Plan> revised=Course.revise(plans,start.plusDays(2),start,Collections.singletonList(Course.Stage.interval(0,"X",480,120,3)));
        check(Course.slots(revised,start.plusDays(2)).equals(Course.slots(plans,start.plusDays(2))),"Today's slots unchanged");
        check(Course.slots(revised,start.plusDays(3)).size()==3,"Tomorrow uses new plan");
        check(Course.slots(revised,start.plusYears(5)).size()==3,"Indefinite course");
        check(Course.slots(plans,start).get(0).key()==Course.slots(plans,start).get(0).key(),"Stable key");
        Course.Slot slot=Course.slots(plans,start).get(0);
        check(slot.due(ZoneOffset.UTC)!=slot.due(ZoneId.of("Europe/Amsterdam")),"Local clock follows zone");
        check(slot.key()>1000000000L,"Does not overlap legacy day key");
        check(!new Course.Slot(LocalDate.of(2026,3,29),0,150,"X").valid(ZoneId.of("Europe/Amsterdam")),"Nonexistent DST clock");
        Course.Stage overnight=Course.Stage.interval(3,"X",900,120,6);
        List<Course.Plan> night=Collections.singletonList(new Course.Plan(start,start,Collections.singletonList(overnight)));
        check(overnight.minutes().equals(Arrays.asList(900,1020,1140,1260,1380,1500)),"Cross midnight");
        check(Course.calendarSlots(night,start).size()==5,"Partial first calendar day");
        check(Course.calendarSlots(night,start.plusDays(1)).size()==6,"Six calendar slots on second day");
        Course.Slot spill=Course.calendarSlots(night,start.plusDays(1)).get(0);
        check(spill.clock().equals("01:00")&&spill.day().equals(start)&&spill.calendarDay().equals(start.plusDays(1)),"Overnight slot identity");
        check(Course.calendarSlots(night,start.plusDays(3)).size()==1,"Final overnight slot retained");
        check(Course.calendarSlots(night,start.plusDays(4)).isEmpty(),"Course completed after spill");
        bad(()->Course.Stage.interval(1,"A",1380,720,3));
        bad(()->new Course.Plan(start,start,Arrays.asList(overnight,Course.Stage.interval(1,"Y",30,120,2))));
        bad(()->new Course.Stage(1,"A",Arrays.asList(420,420)));
        bad(()->new Course.Stage(1,"A",Arrays.asList(600,420)));
        bad(()->new Course.Plan(start,start,Arrays.asList(new Course.Stage(0,"A",Arrays.asList(420)),stages.get(0))));
        System.out.println("CourseTest passed");
    }
}
