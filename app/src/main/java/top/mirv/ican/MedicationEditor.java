package top.mirv.ican;

import android.app.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.util.*;

final class MedicationEditor {
    private final MainActivity a;
    private final Meds.Med old;
    private final List<Course.Stage> stages=new ArrayList<>();
    private LocalDate start;
    private EditText name,repeat;
    private LinearLayout list;
    private Spinner mode;
    private Button date;
    private AlertDialog editor;
    private boolean ready;
    MedicationEditor(MainActivity a,Meds.Med old){
        this.a=a;this.old=old;
        start=old==null||old.latest().start().equals(Course.LEGACY)?LocalDate.now():old.latest().start();
        if(old!=null)stages.addAll(old.latest().stages());
    }
    int modeFor(){
        if(stages.isEmpty())return 0;
        if(stages.size()>1||stages.get(0).days()!=0)return 3;
        List<Integer> t=stages.get(0).minutes();if(t.size()==1)return 0;
        int step=t.get(1)-t.get(0);for(int i=2;i<t.size();i++)if(t.get(i)-t.get(i-1)!=step)return 1;
        return 2;
    }
    void show(){
        LinearLayout l=a.form();
        name=a.field(l,"Название",old==null?"":old.name(),false);
        repeat=a.field(l,"Повтор между приёмами, мин.",old==null?"30":Integer.toString(old.repeat()),true);
        date=a.button("Начало: "+start,()->new DatePickerDialog(a,(v,y,m,d)->{start=LocalDate.of(y,m+1,d);date.setText("Начало: "+start);draw();},start.getYear(),start.getMonthValue()-1,start.getDayOfMonth()).show(),false);l.addView(date);
        mode=new Spinner(a);mode.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,new String[]{"Ежедневно","Список часов","Через интервалы","Многоэтапный курс"}));
        l.addView(mode);int initial=modeFor();mode.setSelection(initial);
        list=a.vertical();l.addView(list);
        mode.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(android.widget.AdapterView<?> p){}
            public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){if(ready)draw();}
        });
        if(old!=null){TextView hint=new TextView(a);hint.setText("Если прошедшие приёмы текущего дня курса не меняются, новое расписание вступит в силу сегодня. Иначе — завтра. Ночные приёмы предыдущего дня сохраняются.");l.addView(hint);}
        AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle(old==null?"Добавить лекарство":"Настройка лекарства").setView(a.scrollForm(l)).setNegativeButton("Отмена",null).setPositiveButton("Предпросмотр",null);
        if(old!=null)b.setNeutralButton("Удалить",(di,w)->new AlertDialog.Builder(a).setTitle("Удалить расписание?").setMessage("Фактические записи останутся в журнале.").setNegativeButton("Отмена",null).setPositiveButton("Удалить",(x,z)->{Quick.cancel(a,old.id());Meds.delete(a,old.id());Quick.refresh(a);a.render();}).show());
        editor=b.create();editor.setOnShowListener(v->editor.getButton(-1).setOnClickListener(w->preview()));editor.show();ready=true;draw();
    }
    static String clock(int m){return String.format(Locale.ROOT,"%02d:%02d",(m%1440)/60,m%60)+(m>=1440?" (+1)":"");}
    static String clocks(List<Integer> times){List<String> s=new ArrayList<>();for(int m:times)s.add(clock(m));return String.join(", ",s);}
    static int minute(String text){
        String[] parts=text.trim().split(":",-1);if(parts.length!=2||!parts[0].matches("[0-9]{1,2}")||!parts[1].matches("[0-9]{2}"))throw new IllegalArgumentException("Введите время в формате ЧЧ:ММ");
        int h=Integer.parseInt(parts[0]),m=Integer.parseInt(parts[1]);if(h>23||m>59)throw new IllegalArgumentException("Некорректное время");return h*60+m;
    }
    static List<Integer> parseTimes(String text){List<Integer> t=new ArrayList<>();for(String raw:text.split(",",-1)){String s=raw.trim();boolean tomorrow=s.endsWith("(+1)");if(tomorrow)s=s.substring(0,s.length()-4).trim();t.add(minute(s)+(tomorrow?1440:0));}return t;}
    int integer(EditText e,int min,int max){double x=a.value(e,min,max);if(x!=Math.rint(x))throw new IllegalArgumentException("Требуется целое число");return (int)x;}
    void draw(){
        list.removeAllViews();int selected=mode.getSelectedItemPosition();boolean multi=selected==3;
        for(int i=0;i<stages.size();i++){
            final int index=i;Course.Stage s=stages.get(i);
            String text=(multi?"Этап "+(i+1)+" · "+(s.days()==0?"Бессрочно":s.days()+" дн.")+"\n":"")+s.dose()+" · "+s.minutes().size()+" приём.\n"+clocks(s.minutes());
            list.addView(a.button(text,()->stage(index),false));
            if(multi){LinearLayout row=new LinearLayout(a);
                if(i>0)row.addView(a.button("↑",()->{Collections.swap(stages,index,index-1);draw();},false));
                if(i+1<stages.size())row.addView(a.button("↓",()->{Collections.swap(stages,index,index+1);draw();},false));
                row.addView(a.button("Удалить",()->{stages.remove(index);draw();},false));list.addView(row);}
        }
        if(multi||stages.isEmpty())list.addView(a.button(multi?"+ Этап":"Настроить приёмы",()->stage(-1),true));
        if(!multi&&stages.size()>1){list.addView(a.button("Оставить только первый этап",()->{while(stages.size()>1)stages.remove(stages.size()-1);draw();},false));}
    }
    void stage(int index){
        Course.Stage prev=index<0?null:stages.get(index);int selected=mode.getSelectedItemPosition();boolean multi=selected==3;
        LinearLayout l=a.form();EditText dose=a.field(l,"Доза (как назначено)",prev==null?"":prev.dose(),false);
        EditText days=multi?a.field(l,"Дней (0 — бессрочно)",prev==null?"1":Integer.toString(prev.days()),true):null;
        Spinner type=new Spinner(a);type.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,new String[]{"Список часов","Через интервалы"}));if(multi){l.addView(type);type.setSelection(0);}
        LinearLayout inputs=a.vertical();l.addView(inputs);
        EditText times=a.field(inputs,selected==0?"Время (ЧЧ:ММ)":"Время через запятую (ЧЧ:ММ, после полуночи: 01:00 (+1))",prev==null?"07:00":clocks(prev.minutes()),false);
        EditText first=a.field(inputs,"Первый приём (ЧЧ:ММ)",prev==null?"07:00":clock(prev.minutes().get(0)),false);
        int delta=prev!=null&&prev.minutes().size()>1?prev.minutes().get(1)-prev.minutes().get(0):120;
        EditText interval=a.field(inputs,"Интервал, минут",Integer.toString(delta),true);
        EditText count=a.field(inputs,"Приёмов в день",prev==null?"2":Integer.toString(prev.minutes().size()),true);
        Runnable visibility=()->{boolean ranged=selected==2||(multi&&type.getSelectedItemPosition()==1);times.setVisibility(ranged?View.GONE:View.VISIBLE);((View)times.getParent()).setVisibility(ranged?View.GONE:View.VISIBLE);for(EditText e:new EditText[]{first,interval,count})((View)e.getParent()).setVisibility(ranged?View.VISIBLE:View.GONE);};
        type.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){}public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){visibility.run();}});visibility.run();
        AlertDialog d=new AlertDialog.Builder(a).setTitle("Приёмы").setView(a.scrollForm(l)).setNegativeButton("Отмена",null).setPositiveButton("Готово",null).create();
        d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{try{
            int duration=multi?integer(days,0,36500):0;String q=dose.getText().toString().trim();
            boolean ranged=selected==2||(multi&&type.getSelectedItemPosition()==1);
            Course.Stage s=ranged?Course.Stage.interval(duration,q,minute(first.getText().toString()),integer(interval,1,1440),integer(count,1,1440)):new Course.Stage(duration,q,parseTimes(times.getText().toString()));
            if(selected==0&&s.minutes().size()!=1)throw new IllegalArgumentException("Для ежедневного режима укажите один час");
            if(index<0)stages.add(s);else stages.set(index,s);d.dismiss();draw();
        }catch(IllegalArgumentException ex){error(ex);}}));d.show();
    }
    void error(Exception e){Toast.makeText(a,e.getMessage()==null?"Проверьте значения":e.getMessage(),Toast.LENGTH_LONG).show();}
    void preview(){
        try{
            String n=name.getText().toString().trim();if(n.isEmpty())throw new IllegalArgumentException("Укажите название");
            int r=integer(repeat,5,1440);LocalDate today=LocalDate.now();
            if(start.getYear()<1900||start.getYear()>2200)throw new IllegalArgumentException("Дата начала вне диапазона");
            if(mode.getSelectedItemPosition()!=3&&(stages.size()!=1||stages.get(0).days()!=0))throw new IllegalArgumentException("Настройте один бессрочный этап");
            if(mode.getSelectedItemPosition()==0&&stages.get(0).minutes().size()!=1)throw new IllegalArgumentException("Укажите один час");
            if(mode.getSelectedItemPosition()==2){List<Integer> t=stages.get(0).minutes();if(t.size()>2)for(int i=2;i<t.size();i++)if(t.get(i)-t.get(i-1)!=t.get(1)-t.get(0))throw new IllegalArgumentException("Настройте одинаковый интервал");}
            List<Course.Plan> plans=old==null?Collections.singletonList(new Course.Plan(today,start,stages)):Course.revise(old.plans(),today,start,stages,System.currentTimeMillis(),ZoneId.systemDefault());
            Course.Plan plan=plans.get(plans.size()-1);
            StringBuilder b=new StringBuilder("Начало курса: "+start+"\nРасписание действует с "+plan.effective()+"\n\n");

            LocalDate cursor=start;
            for(int i=0;i<stages.size();i++){Course.Stage s=stages.get(i);b.append("Этап ").append(i+1).append(": ").append(cursor).append(" — ").append(s.days()==0?"бессрочно":cursor.plusDays(s.days()-1).toString()).append("\n").append(s.dose()).append(" · ").append(s.minutes().size()).append(" в день\n").append(clocks(s.minutes())).append("\n");if(s.minutes().get(s.minutes().size()-1)>=1440)b.append("(+1) — на следующий календарный день. Последний приём этапа: ").append(s.days()==0?"на следующий день после каждого начала":cursor.plusDays(s.days()).toString()).append("\n");b.append("\n");if(s.days()!=0)cursor=cursor.plusDays(s.days());}
            long id=old==null?System.currentTimeMillis():old.id();Meds.Med med=new Meds.Med(id,n,r,plans);
            if(old!=null){
                StringBuilder summary=new StringBuilder(plan.effective().isAfter(today)?"Сегодня без изменений:\n":"Сегодня после изменения:\n");
                summary.append("Всего по расписанию на календарный день: ").append(Course.calendarSlots(plans,today).size()).append("\n");
                summary.append(Meds.history(a,med,today,System.currentTimeMillis())).append("\n");
                boolean carry=Course.calendarSlots(plans,today).stream().anyMatch(slot->slot.day().isBefore(today));
                if(carry)summary.append("Ночные приёмы предыдущего дня курса сохранены. Проверьте общее число приёмов и интервалы по назначенной схеме.\n\n");
                b.insert(b.indexOf("\n\n")+2,summary);
            }
            new AlertDialog.Builder(a).setTitle("Календарь курса").setMessage(b.toString()).setNegativeButton("Назад",null).setPositiveButton("Сохранить",(d,w)->{
                if(!LocalDate.now().equals(today)){error(new IllegalArgumentException("Дата изменилась. Повторите предпросмотр."));return;}
                if(old!=null){
                    try{
                        Meds.Med current=Meds.get(a,id);
                        if(current==null||!current.plans().equals(old.plans())||!Course.revise(current.plans(),today,start,stages,System.currentTimeMillis(),ZoneId.systemDefault()).equals(plans)){
                            error(new IllegalArgumentException("Расписание изменилось. Повторите предпросмотр."));return;
                        }
                    }catch(IllegalArgumentException ex){error(ex);return;}
                    Quick.cancel(a,id);
                }
                Meds.put(a,med);a.medicationSaved(id);Quick.scheduleAll(a);editor.dismiss();a.render();a.permission();
            }).show();
        }catch(IllegalArgumentException ex){error(ex);}
    }
}
