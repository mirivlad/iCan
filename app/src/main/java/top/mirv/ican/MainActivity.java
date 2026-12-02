package top.mirv.ican;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class MainActivity extends Activity {
    private static final int EXPORT=41, IMPORT=42;
    private static java.lang.ref.WeakReference<MainActivity> active=new java.lang.ref.WeakReference<>(null);
    static void notifyChange(){MainActivity a=active.get();if(a!=null)a.runOnUiThread(()->{if(!a.isFinishing()&&!a.isDestroyed()&&a.tab<3)a.render();});}
    private final android.os.Handler timer=new android.os.Handler(android.os.Looper.getMainLooper());
    private TextView interval; private boolean editing; private int statsDays=7; private String statsMetric="all";
    private final Runnable tick=new Runnable(){public void run(){if(tab==0&&interval!=null)updateInterval();timer.postDelayed(this,30000);}};
    private static final int BG=0xfff1f5f4, INK=0xff172c2b, MUTED=0xff516965, ACCENT=0xff176c62;
    private Store store; private SharedPreferences prefs; private LinearLayout root, body; private int tab=0;
    private final DateTimeFormatter stamp=DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    @Override public void onCreate(Bundle state) {
        super.onCreate(state); store=new Store(this); prefs=getSharedPreferences("settings",MODE_PRIVATE);
        if(state!=null)tab=state.getInt("tab",0); render();
    }
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putInt("tab",tab);}
    @Override protected void onResume(){super.onResume();active=new java.lang.ref.WeakReference<>(this);if(store!=null){render();Quick.scheduleAll(this);timer.post(tick);Updater.check(this,false);}}
    @Override protected void onPause(){super.onPause();if(active.get()==this)active.clear();timer.removeCallbacks(tick);}
    void permission(){if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},50);}
    @Override public void onRequestPermissionsResult(int code,String[] perms,int[] results){super.onRequestPermissionsResult(code,perms,results);if(code==50){Quick.scheduleAll(this);render();}}
    @Override protected void onDestroy(){if(store!=null)store.close();super.onDestroy();}
    int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    int boundary(){return prefs.getInt("boundary",5);}
    int baseline(){return prefs.getInt("baseline",20);}
    double price(){return Finance.unit(prefs.getFloat("pack_price",prefs.getFloat("price",0)*20),prefs.getInt("pack_size",20));}
    int target(){return prefs.getInt("smoke_target",0);}
    boolean complete(LocalDate date){return prefs.getStringSet("confirmed_smoke_days",Collections.emptySet()).contains(date.toString());}
    void markComplete(LocalDate date,boolean done){Set<String> days=new HashSet<>(prefs.getStringSet("confirmed_smoke_days",Collections.emptySet()));if(done)days.add(date.toString());else days.remove(date.toString());prefs.edit().putStringSet("confirmed_smoke_days",days).apply();}
    LocalDate today(){return Day.date(System.currentTimeMillis(),boundary(),ZoneId.systemDefault());}
    long start(LocalDate d){return Day.start(d,boundary(),ZoneId.systemDefault());}
    String time(long millis){return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(stamp);}
    String money(double v){return String.format(new Locale("ru","RU"),"%.2f",v)+" "+prefs.getString("currency","₽");}
    String n(Double d){return d==null?"—":d==Math.rint(d)?Long.toString(d.longValue()):Double.toString(d);}
    GradientDrawable bg(int color,int radius){GradientDrawable b=new GradientDrawable();b.setColor(color);b.setCornerRadius(dp(radius));return b;}
    LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    void line(LinearLayout l,String s,int size,int color,boolean bold){TextView t=label(s,size,color,bold);t.setPadding(0,dp(3),0,dp(3));l.addView(t);}
    LinearLayout card(String title){LinearLayout c=vertical();c.setPadding(dp(16),dp(13),dp(16),dp(13));c.setBackground(bg(Color.WHITE,18));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(12);body.addView(c,p);if(!title.isEmpty())line(c,title,15,MUTED,true);return c;}
    Button button(String text,Runnable onClick,boolean primary){Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextSize(15);b.setTextColor(primary?Color.WHITE:ACCENT);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(primary?ACCENT:0xffe6f0ee));b.setMinHeight(dp(48));b.setOnClickListener(v->onClick.run());return b;}
    void action(LinearLayout c,String text,Runnable onClick,boolean primary){c.addView(button(text,onClick,primary),new LinearLayout.LayoutParams(-1,-2));}
    void pair(LinearLayout c,String a,Runnable ra,String b,Runnable rb){LinearLayout r=new LinearLayout(this);for(Button x:new Button[]{button(a,ra,false),button(b,rb,false)}){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(2),0,dp(2),0);r.addView(x,p);}c.addView(r);}
    void render(){
        root=vertical();root.setBackgroundColor(BG);
        if(android.os.Build.VERSION.SDK_INT>=30)root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets in=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(in.left,in.top,in.right,in.bottom);return i;});
        else root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
        LinearLayout headerRow=new LinearLayout(this);headerRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView header=label("iCan",30,INK,true);header.setPadding(dp(14),dp(3),dp(14),dp(3));headerRow.addView(header,new LinearLayout.LayoutParams(0,-2,1));
        if(tab==0){Button edit=button(editing?"✓":"✎",()->{editing=!editing;render();},editing);edit.setContentDescription(editing?"Завершить редактирование":"Редактировать экран");headerRow.addView(edit,new LinearLayout.LayoutParams(dp(54),dp(48)));}
        root.addView(headerRow);
        ScrollView scroll=new ScrollView(this);body=vertical();body.setPadding(dp(10),dp(2),dp(10),dp(6));scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(tab==0)overview();else if(tab==1)journal();else if(tab==2)stats();else settings();
        LinearLayout nav=new LinearLayout(this);nav.setBackgroundColor(Color.WHITE);
        String[] names={"⌂","☷","▥","⚙"};String[] accessible={"Обзор","Журнал","Статистика","Настройки"};
        for(int i=0;i<names.length;i++){final int index=i;Button b=button(names[i],()->{tab=index;editing=false;render();},i==tab);b.setTextSize(26);b.setContentDescription(accessible[i]);b.setPadding(dp(2),0,dp(2),0);nav.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));}
        root.addView(nav);setContentView(root);root.requestApplyInsets();
    }
    int count(String kind,LocalDate d){return store.count(kind,start(d),start(d.plusDays(1)));}
    void save(String k,Double a,Double b,Double c,String note){store.add(k,a,b,c,note);Toast.makeText(this,"Записано",Toast.LENGTH_SHORT).show();Quick.refresh(this);render();}
    void quick(String kind){save(kind,null,null,null,"");}
    void updateInterval(){
        if(interval==null)return;List<Store.Event> last=store.events("kind=?",new String[]{"smoke"},"1");
        if(last.isEmpty()){interval.setText("Последняя сигарета —");return;}
        long mins=Math.max(0,(System.currentTimeMillis()-last.get(0).time())/60000);
        interval.setText("Последняя: "+(mins>=60?(mins/60)+" ч ":"")+mins%60+" мин назад");
    }
    Button big(String text,String description,Runnable run,boolean primary){Button b=button(text,run,primary);b.setTextSize(30);b.setContentDescription(description);b.setMinHeight(dp(82));return b;}
    void quickPair(LinearLayout l,Button a,Button b,int h){LinearLayout r=new LinearLayout(this);for(Button x:new Button[]{a,b}){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(h),1);p.setMargins(dp(2),0,dp(2),0);r.addView(x,p);}l.addView(r);}
    void perform(String key){
        Actions.Item item=Actions.get(this,key);
        if(item!=null){if(item.input())startActivity(new Intent(this,EntryActivity.class).putExtra("key",key));else Quick.log(this,key,0);return;}
        try{Meds.Med m=Meds.get(this,Long.parseLong(key));if(m==null)return;
            if(Meds.taken(this,m,m.today())){Toast.makeText(this,"Уже принято сегодня",Toast.LENGTH_SHORT).show();return;}
            new AlertDialog.Builder(this).setTitle("Отметить приём?").setMessage(m.name()+" — "+m.dose()+" ("+m.clock()+")").setNegativeButton("Отмена",null).setPositiveButton("Принято",(d,w)->Quick.log(this,key,m.today())).show();
        }catch(NumberFormatException ignored){}
    }
    String latest(String kind){List<Store.Event> rows=store.events("kind=?",new String[]{kind},"1");if(rows.isEmpty())return "—";Store.Event e=rows.get(0);return switch(kind){case "bp"->n(e.a())+"/"+n(e.b())+(e.c()==null?"":" · "+n(e.c()));default->n(e.a());};}
    String tileValue(String key){
        Actions.Item i=Actions.get(this,key);
        if(i!=null){
            if(i.kind().equals("food")||i.kind().equals("water")){
                try(android.database.Cursor c=store.getReadableDatabase().rawQuery("SELECT count(*),coalesce(sum(a),0) FROM events WHERE kind=? AND (substr(note,-length(?))=?) AND time>=? AND time<?",new String[]{i.kind()," ["+key+"]"," ["+key+"]",Long.toString(start(today())),Long.toString(start(today().plusDays(1)))})){c.moveToFirst();return i.kind().equals("water")?n(c.getDouble(1))+" мл":Integer.toString(c.getInt(0));}
            }
            if(i.input())return switch(i.kind()){case "med"->"";case "bp"->latest("bp");case "pulse"->{List<Store.Event> v=store.events("(kind='pulse' AND a IS NOT NULL) OR (kind='bp' AND c IS NOT NULL)",null,"1");yield (v.isEmpty()?"—":n(v.get(0).kind().equals("bp")?v.get(0).c():v.get(0).a()))+" "+i.unit();}default->latest(i.kind())+" "+i.unit();};
            return Integer.toString(count(i.kind(),today()));
        }
        try{Meds.Med m=Meds.get(this,Long.parseLong(key));if(m!=null)return (Meds.taken(this,m,m.today())?"✓ ":"")+m.clock()+" · "+m.dose();}catch(NumberFormatException ignored){}
        return "";
    }
    LinearLayout tile(String key){
        LinearLayout l=vertical();l.setBackground(bg(Color.WHITE,16));l.setPadding(dp(4),dp(3),dp(4),dp(3));
        String title=Actions.title(this,key),value=tileValue(key);
        Button b=button("+ "+Actions.icon(this,key)+(value.isEmpty()?"":"  "+value),()->perform(key),true);
        b.setTextSize(Actions.span(this,key)==2?25:22);b.setMaxLines(2);b.setPadding(dp(2),0,dp(2),0);b.setContentDescription(title+", "+value);
        Actions.Item item=Actions.get(this,key);
        if(item==null){try{Meds.Med m=Meds.get(this,Long.parseLong(key));if(m!=null&&Meds.taken(this,m,m.today())){b.setText("✓ "+m.name());b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xffe6f0ee));b.setTextColor(ACCENT);}}catch(NumberFormatException ignored){}}
        l.addView(b,new LinearLayout.LayoutParams(-1,dp(72)));
        TextView t=label(title,14,INK,true);t.setGravity(Gravity.CENTER);t.setMaxLines(2);l.addView(t);
        if(editing){
            b.setEnabled(false);LinearLayout controls=new LinearLayout(this);
            Button handle=button("⠿",()->{},false);handle.setContentDescription("Перетащить "+title);handle.setOnTouchListener((v,e)->{if(e.getAction()==MotionEvent.ACTION_DOWN){v.startDragAndDrop(ClipData.newPlainText("action",key),new View.DragShadowBuilder(l),key,0);return true;}return false;});controls.addView(handle,new LinearLayout.LayoutParams(0,dp(42),1));
            Button width=button(Actions.span(this,key)==2?"½":"↔",()->{Actions.toggleSpan(this,key);render();},false);width.setContentDescription("Изменить ширину "+title);controls.addView(width,new LinearLayout.LayoutParams(0,dp(42),1));
            Button up=button("↑",()->{List<String> order=Actions.order(this);int pos=order.indexOf(key);if(pos>0){Actions.move(this,key,order.get(pos-1));render();}},false);up.setContentDescription("Переместить выше "+title);controls.addView(up,new LinearLayout.LayoutParams(0,dp(42),1));
            l.addView(controls);
            l.setOnDragListener((v,e)->{switch(e.getAction()){case DragEvent.ACTION_DRAG_STARTED:return e.getLocalState() instanceof String;case DragEvent.ACTION_DRAG_ENTERED:l.setAlpha(.65f);return true;case DragEvent.ACTION_DRAG_EXITED:case DragEvent.ACTION_DRAG_ENDED:l.setAlpha(1f);return true;case DragEvent.ACTION_DROP:Actions.move(this,(String)e.getLocalState(),key);render();return true;default:return true;}});
        }
        return l;
    }
    void overview(){
        interval=null;
        if(editing)line(body,"Перетащи ⠿ на другую кнопку. ↔ — ширина, ↑ — выше.",14,MUTED,false);
        List<String> keys=Actions.order(this);if(keys.isEmpty()){action(body,"+ Включить шаблоны",()->{tab=3;editing=false;render();},true);return;}
        LinearLayout row=null;int used=0;
        for(String key:keys){
            int span=Actions.span(this,key);if(row==null||used+span>2){if(row!=null&&used==1)row.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));row=new LinearLayout(this);body.addView(row,new LinearLayout.LayoutParams(-1,-2));used=0;}
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,span);p.setMargins(dp(3),dp(3),dp(3),dp(3));row.addView(tile(key),p);used+=span;if(used==2)row=null;
        }
        if(row!=null&&used==1)row.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));
        if(Actions.available(this,"smoke")){interval=label("",15,MUTED,false);body.addView(interval);updateInterval();line(body,count("smoke",today())+" / "+baseline()+" · "+money(count("smoke",today())*price()),14,MUTED,false);if(price()>0){TextView finance=label("Цель: "+target()+" сиг./день · "+money(Finance.projection(baseline(),target(),price(),30))+"/мес. (прогноз)",14,ACCENT,true);finance.setOnClickListener(v->{tab=2;statsMetric="smoke";render();});body.addView(finance);}}
    }
    String describe(Store.Event e){return switch(e.kind()){
        case "smoke"->"Сигарета";case "coffee"->"Кофе";case "bp"->"Давление "+n(e.a())+"/"+n(e.b())+", пульс "+n(e.c());
        case "pulse"->"Пульс "+n(e.a())+" уд/мин";case "glucose"->"Сахар "+n(e.a())+" ммоль/л";case "weight"->"Вес "+n(e.a())+" кг";case "water"->cleanNote(e.note())+" "+n(e.a())+" мл";case "food"->cleanNote(e.note());case "med"->"Лекарство: "+e.note();case "sleep"->"Сон "+n(e.a())+" ч";case "well"->"Самочувствие "+n(e.a())+"/10";
        case "migraine"->"Мигрень "+n(e.a())+"/10";default->e.kind();};}
    String cleanNote(String s){return s.replaceFirst(" \\[([a-zA-Z0-9_]+)\\]$","");}
    void journal(){
        LinearLayout c=card("Журнал • последние 200 записей");
        List<Store.Event> events=store.events(null,null,"200");if(events.isEmpty())line(c,"Пока нет записей",16,MUTED,false);
        for(Store.Event e:events){TextView t=label(time(e.time())+"\n"+describe(e),16,INK,false);t.setPadding(0,dp(12),0,dp(12));t.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Удалить запись?").setMessage(describe(e)+"\n"+time(e.time())).setNegativeButton("Отмена",null).setPositiveButton("Удалить",(di,w)->{store.delete(e.id());Quick.scheduleAll(this);Quick.refresh(this);render();}).show());c.addView(t);}
        line(c,"Нажмите на запись, чтобы удалить ошибочный ввод.",13,MUTED,false);
    }
    void chart(LinearLayout c,List<Plot.Series> series,boolean bars,Double reference,String unit){
        LinearLayout legend=new LinearLayout(this);legend.setOrientation(LinearLayout.VERTICAL);
        for(Plot.Series s:series)line(legend,"● "+s.name(),13,s.color(),false);
        if(reference!=null)line(legend,"– – Исходный уровень: "+n(reference),13,Plot.ORANGE,false);
        c.addView(legend);Plot plot=new Plot(this,series,start(today().minusDays(statsDays-1)),start(today().plusDays(1)),bars,reference,unit);c.addView(plot,new LinearLayout.LayoutParams(-1,dp(210)));
    }
    List<Plot.Point> daily(String kind,String key,boolean sum){
        List<Plot.Point> points=new ArrayList<>();
        for(int i=statsDays-1;i>=0;i--){LocalDate d=today().minusDays(i);long from=start(d),to=start(d.plusDays(1));double v=0;
            String sql="SELECT count(*),coalesce(sum(a),0) FROM events WHERE kind=? AND time>=? AND time<?";
            List<String> args=new ArrayList<>(Arrays.asList(kind,Long.toString(from),Long.toString(to)));
            if(key!=null){sql+=" AND substr(note,-length(?))=?";args.add(" ["+key+"]");args.add(" ["+key+"]");}
            try(android.database.Cursor r=store.getReadableDatabase().rawQuery(sql,args.toArray(new String[0]))){r.moveToFirst();v=sum?r.getDouble(1):r.getInt(0);}
            points.add(new Plot.Point(from+(to-from)/2,v));
        }return points;
    }
    List<Plot.Point> measurements(String kind,int field){
        List<Plot.Point> points=new ArrayList<>();
        String where=kind.equals("pulse")?"(kind='pulse' OR kind='bp') AND time>=? AND time<?":"kind=? AND time>=? AND time<?";
        String[] args=kind.equals("pulse")?new String[]{Long.toString(start(today().minusDays(statsDays-1))),Long.toString(start(today().plusDays(1)))}:new String[]{kind,Long.toString(start(today().minusDays(statsDays-1))),Long.toString(start(today().plusDays(1)))};
        List<Store.Event> events=store.events(where,args,null);Collections.reverse(events);
        for(Store.Event e:events){Double v=kind.equals("pulse")?(e.kind().equals("bp")?e.c():e.a()):field==1?e.b():e.a();if(v!=null&&Double.isFinite(v))points.add(new Plot.Point(e.time(),v));}return points;
    }
    boolean metric(String key){return statsMetric.equals("all")||statsMetric.equals(key);}
    void stats(){
        LinearLayout c=card("Статистика");
        LinearLayout periods=new LinearLayout(this);for(int period:new int[]{7,30,90})periods.addView(button(period+" дн.",()->{statsDays=period;render();},statsDays==period),new LinearLayout.LayoutParams(0,-2,1));c.addView(periods);
        List<String> keys=new ArrayList<>(),names=new ArrayList<>();keys.add("all");names.add("Все показатели");
        for(Actions.Item i:Actions.all(this))if(i.enabled()&&!i.kind().equals("med")){keys.add(i.key());names.add(i.icon()+" "+i.name());}
        if(!Meds.all(this).isEmpty()||Actions.available(this,"med")){keys.add("med");names.add("💊 Лекарства");}
        if(!keys.contains(statsMetric))statsMetric="all";
        Spinner filter=new Spinner(this);filter.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names));filter.setSelection(keys.indexOf(statsMetric));c.addView(filter);
        filter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int pos,long id){if(!statsMetric.equals(keys.get(pos))){statsMetric=keys.get(pos);render();}}public void onNothingSelected(AdapterView<?> p){}});
        if(Actions.available(this,"smoke")&&metric("smoke")){
            c=card("🚬 Курение");List<Plot.Point> counts=daily("smoke",null,false);chart(c,Collections.singletonList(new Plot.Series("Записано сигарет",Plot.GREEN,counts)),true,(double)baseline(),"сигарет");
            int total=0,confirmed=0;double saved=0;List<Plot.Point> cumulative=new ArrayList<>();
            for(int i=0;i<counts.size();i++){int k=(int)counts.get(i).value();total+=k;LocalDate day=today().minusDays(statsDays-1-i);if(day.isBefore(today())&&complete(day)){confirmed++;saved+=Finance.difference(baseline(),k,price());cumulative.add(new Plot.Point(counts.get(i).time(),saved));}}
            line(c,"Записано: "+total+" · "+money(Finance.cost(total,price())),18,INK,true);
            line(c,"Ноль на графике означает ноль записей, а не обязательно день без курения.",13,MUTED,false);
            c=card("Экономическая мотивация");
            if(price()<=0){line(c,"Укажи цену пачки, количество сигарет и исходное потребление.",15,MUTED,false);}
            else{
                line(c,prefs.getString("smoke_brand","").isEmpty()?"Твои сигареты":prefs.getString("smoke_brand",""),15,MUTED,false);
                line(c,"Раньше: "+money(Finance.cost(baseline(),price()))+" в день",17,INK,true);
                line(c,"Расход по журналу: "+money(Finance.cost(total,price())),17,INK,false);
                line(c,confirmed==0?"Экономия: пока нет подтверждённых дней":(saved>=0?"Сэкономлено: ":"Перерасход: ")+money(Math.abs(saved)),24,saved>=0?ACCENT:Plot.ORANGE,true);
                line(c,"Подтверждённых завершённых дней: "+confirmed,13,MUTED,false);
                if(!cumulative.isEmpty())chart(c,Collections.singletonList(new Plot.Series("Накопленная разница по подтверждённым дням",Plot.GREEN,cumulative)),false,0.0,prefs.getString("currency","₽"));
                line(c,"Прогноз экономии при цели "+target()+" сиг./день:",15,MUTED,true);
                line(c,money(Finance.projection(baseline(),target(),price(),30))+" / 30 дней",23,ACCENT,true);
                line(c,money(Finance.projection(baseline(),target(),price(),365))+" / год",18,INK,true);
                line(c,"Прогноз, не фактическая экономия. Все расходы рассчитаны по текущей цене пачки; смена цены или исходного уровня пересчитает историю.",13,MUTED,false);
            }
            action(c,"Подтвердить полноту журнала по дням",this::confirmDays,false);
            action(c,"Настроить сигареты и цель",this::smokeSettings,false);
        }
        for(Actions.Item item:Actions.all(this)){
            if(!item.enabled()||!metric(item.key())||item.kind().equals("smoke")||item.kind().equals("med"))continue;
            c=card(item.icon()+" "+item.name());String kind=item.kind();
            if(kind.equals("bp"))chart(c,Arrays.asList(new Plot.Series("Верхнее",Plot.BLUE,measurements(kind,0)),new Plot.Series("Нижнее",Plot.GREEN,measurements(kind,1))),false,null,"мм рт. ст.");
            else if(Arrays.asList("coffee","water","food","sleep").contains(kind)){boolean sum=kind.equals("water")||kind.equals("sleep");chart(c,Collections.singletonList(new Plot.Series(sum?"Сумма за день":"Количество записей",Plot.GREEN,daily(kind,kind.equals("water")||kind.equals("food")?item.key():null,sum))),true,null,item.unit());}
            else chart(c,Collections.singletonList(new Plot.Series(item.unit(),Plot.BLUE,measurements(kind,0))),false,null,item.unit());
            line(c,"Последнее / сегодня: "+tileValue(item.key()),15,INK,true);
        }
        if((Actions.available(this,"bp")&&!Actions.available(this,"pulse"))&&metric("all")){c=card("💓 Пульс");chart(c,Collections.singletonList(new Plot.Series("Уд/мин",Plot.PURPLE,measurements("pulse",0))),false,null,"уд/мин");}
        if((!Meds.all(this).isEmpty()||Actions.available(this,"med"))&&metric("med")){c=card("💊 Приём лекарств");chart(c,Collections.singletonList(new Plot.Series("Записанные приёмы",Plot.PURPLE,daily("med",null,false))),true,null,"приёмов");}
        c=card("Экспорт");action(c,"Экспортировать все события CSV",this::export,false);
    }
    void confirmDays(){
        int size=Math.max(1,statsDays-1);String[] names=new String[size];boolean[] checked=new boolean[size];List<LocalDate> dates=new ArrayList<>();
        for(int i=0;i<size;i++){LocalDate day=today().minusDays(i+1);dates.add(day);names[i]=day.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))+" · "+count("smoke",day)+" сиг.";checked[i]=complete(day);}
        new AlertDialog.Builder(this).setTitle("Какие дни записаны полностью?").setMultiChoiceItems(names,checked,(d,i,on)->checked[i]=on).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",(d,w)->{for(int i=0;i<size;i++)markComplete(dates.get(i),checked[i]);render();}).show();
    }
    void smokeSettings(){
        LinearLayout l=form();
        line(l,"Цена и исходное потребление используются для расчёта расходов и экономии.",14,MUTED,false);
        EditText brand=field(l,"Марка сигарет (необязательно)",prefs.getString("smoke_brand",""),false);
        EditText cur=field(l,"Валюта (например, ₽)",prefs.getString("currency","₽"),false);
        EditText pack=field(l,"Цена одной пачки",Double.toString(prefs.getFloat("pack_price",prefs.getFloat("price",0)*20)),true);
        EditText size=field(l,"Количество сигарет в пачке, шт.",Integer.toString(prefs.getInt("pack_size",20)),true);
        EditText base=field(l,"Обычное потребление до сокращения, шт./сутки",Integer.toString(baseline()),true);
        EditText goal=field(l,"Желаемое потребление, шт./сутки",Integer.toString(target()),true);
        line(l,"Цель 0 означает полный отказ. Можно поставить промежуточную цель.",13,MUTED,false);
        dialog("Курение и экономия",l,()->{double pp=value(pack,0,10000000),ps=value(size,1,1000),bs=value(base,1,1000),g=value(goal,0,1000);String u=cur.getText().toString().trim();if(ps!=Math.rint(ps)||bs!=Math.rint(bs)||g!=Math.rint(g)||g>bs||u.isEmpty()||u.length()>10)throw new IllegalArgumentException();
            prefs.edit().putString("smoke_brand",brand.getText().toString().trim()).putFloat("pack_price",(float)pp).putInt("pack_size",(int)ps).putInt("baseline",(int)bs).putInt("smoke_target",(int)g).putString("currency",u).apply();render();});
    }
    EditText field(LinearLayout l,String hint,String value,boolean numeric){
        LinearLayout group=vertical();group.setPadding(0,dp(9),0,dp(2));l.addView(group);
        TextView caption=label(hint,15,INK,true);group.addView(caption);
        EditText e=new EditText(this);e.setId(View.generateViewId());caption.setLabelFor(e.getId());
        e.setText(value);e.setSingleLine(true);e.setTextSize(17);if(numeric)e.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        group.addView(e,new LinearLayout.LayoutParams(-1,-2));return e;
    }
    LinearLayout form(){LinearLayout l=vertical();l.setPadding(dp(20),dp(8),dp(20),dp(8));return l;}
    double value(EditText e,double min,double max){double x;try{x=Double.parseDouble(e.getText().toString().trim().replace(',','.'));}catch(NumberFormatException ex){e.setError("Введите число");e.requestFocus();throw ex;}if(!Double.isFinite(x)||x<min||x>max){e.setError("Допустимый диапазон: "+n(min)+"–"+n(max));e.requestFocus();throw new IllegalArgumentException();}return x;}
    ScrollView scrollForm(LinearLayout content){ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.addView(content);return scroll;}
    void dialog(String title,LinearLayout form,Runnable commit){AlertDialog d=new AlertDialog.Builder(this).setTitle(title).setView(scrollForm(form)).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",null).create();d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w->{try{commit.run();d.dismiss();}catch(IllegalArgumentException ex){Toast.makeText(this,"Проверьте введённые значения",Toast.LENGTH_LONG).show();}}));d.show();}
    void bpDialog(){LinearLayout l=form();EditText a=field(l,"Верхнее давление","",true),b=field(l,"Нижнее давление","",true),c=field(l,"Пульс","",true);dialog("Давление и пульс",l,()->{double x=value(a,1,400),y=value(b,1,400),z=value(c,1,350);if(x<y||x!=Math.rint(x)||y!=Math.rint(y)||z!=Math.rint(z))throw new IllegalArgumentException();save("bp",x,y,z,"");});}
    void medDialog(){LinearLayout l=form();EditText a=field(l,"Название препарата","",false),b=field(l,"Принятая доза и единицы","",false);dialog("Фактический приём",l,()->{String name=a.getText().toString().trim(),dose=b.getText().toString().trim();if(name.isEmpty()||dose.isEmpty())throw new IllegalArgumentException();save("med",null,null,null,name+" — "+dose);});}
    void numericDialog(String title,String hint,String kind,double min,double max){LinearLayout l=form();EditText a=field(l,hint,"",true);dialog(title,l,()->save(kind,value(a,min,max),null,null,""));}
    void settings(){
        LinearLayout c=card("Граница суток");
        line(c,"Начало суток: "+boundary()+":00",17,INK,false);
        action(c,"Изменить начало суток",()->{LinearLayout l=form();EditText h=field(l,"Час начала суток",Integer.toString(boundary()),true);dialog("Граница суток",l,()->{double hour=value(h,0,23);if(hour!=Math.rint(hour))throw new IllegalArgumentException();if((int)hour!=boundary())prefs.edit().remove("confirmed_smoke_days").apply();prefs.edit().putInt("boundary",(int)hour).apply();render();});},false);
        c=card("🚬 Курение и экономия");line(c,"Цена сигареты: "+money(price())+" · исходно "+baseline()+"/день",15,INK,false);
        action(c,"Марка, цена пачки, цель",this::smokeSettings,false);
        c=card("Шаблоны и действия");action(c,"Настроить шаблоны",this::templates,false);action(c,"+ Приём пищи / вода",()->customEdit(null),true);
        action(c,"Редактировать главный экран",()->{tab=0;editing=true;render();},false);
        c=card("Лекарства");
        CheckBox showMeds=new CheckBox(this);showMeds.setText("Показывать кнопки лекарств");showMeds.setChecked(Actions.medVisible(this));showMeds.setOnCheckedChangeListener((b,v)->{prefs.edit().putBoolean("med_visible",v).apply();Quick.refresh(this);});c.addView(showMeds);
        for(Meds.Med m:Meds.all(this)){LinearLayout row=new LinearLayout(this);CheckBox show=new CheckBox(this);show.setContentDescription("Показывать "+m.name());show.setChecked(prefs.getBoolean("med_show_"+m.id(),true));show.setOnCheckedChangeListener((b,v)->{prefs.edit().putBoolean("med_show_"+m.id(),v).apply();Quick.refresh(this);});row.addView(show);row.addView(button(m.name()+" • "+m.dose()+" • "+m.clock(),()->medEdit(m),false),new LinearLayout.LayoutParams(0,-2,1));c.addView(row);}
        action(c,"+ Лекарство",()->medEdit(null),true);
        line(c,"Скрытие кнопок не отключает напоминания. Повтор до отметки о приёме, в пределах календарного дня. Напоминания могут задерживаться Android.",13,MUTED,false);
        action(c,"Разрешить уведомления",this::permission,false);
        if(android.os.Build.VERSION.SDK_INT>=31&&!getSystemService(AlarmManager.class).canScheduleExactAlarms())action(c,"Разрешить точные напоминания",()->startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,android.net.Uri.parse("package:"+getPackageName()))),false);
        c=card("Быстрые отметки");action(c,"Действия в шторке (до 3)",this::shortcutDialog,false);
        line(c,"Виджет iCan добавляется через меню виджетов рабочего стола. Плитки кофе и сигареты — через редактирование шторки Android.",13,MUTED,false);
        c=card("Обновления");CheckBox auto=new CheckBox(this);auto.setText("Проверять обновления при запуске");auto.setChecked(prefs.getBoolean("auto_update",true));auto.setOnCheckedChangeListener((b,v)->prefs.edit().putBoolean("auto_update",v).apply());c.addView(auto);
        action(c,"Проверить обновления",()->Updater.check(this,true),false);
        if(new File(getCacheDir(),"update.apk").isFile())action(c,"Установить скачанное обновление",()->Updater.install(this),false);
        c=card("Приватность");line(c,"Наблюдения остаются на устройстве. Интернет используется только для проверки и загрузки обновлений GitHub. Экспорт CSV не шифруется.",15,INK,false);action(c,"Экспорт CSV",this::export,false);action(c,"Импорт CSV (пустой журнал)",this::importCsv,false);
        c=card("О приложении");line(c,"iCan 0.4.0-alpha02",18,INK,true);line(c,"Дневник наблюдений, не медицинское устройство. Не назначает лечение и не заменяет медицинскую помощь. Не используйте приложение как единственный источник критически важных напоминаний.",14,MUTED,false);
    }
    void templates(){
        List<Actions.Item> items=Actions.all(this);LinearLayout l=form();
        for(Actions.Item i:items){LinearLayout row=new LinearLayout(this);CheckBox check=new CheckBox(this);check.setText(i.icon()+" "+i.name());check.setChecked(i.enabled());check.setOnCheckedChangeListener((b,v)->{Actions.Item current=Actions.get(this,i.key());if(current!=null)Actions.put(this,new Actions.Item(current.key(),current.name(),current.icon(),current.kind(),current.amount(),current.unit(),v));Quick.refresh(this);});row.addView(check,new LinearLayout.LayoutParams(0,-2,1));
            if(i.kind().equals("food")||i.kind().equals("water")){Button edit=button("✎",()->customEdit(Actions.get(this,i.key())),false);row.addView(edit,new LinearLayout.LayoutParams(dp(48),dp(48)));}l.addView(row);}
        ScrollView scroll=new ScrollView(this);scroll.addView(l);new AlertDialog.Builder(this).setTitle("Включить шаблоны").setView(scroll).setPositiveButton("Готово",(d,w)->render()).show();
    }
    void customEdit(Actions.Item old){
        LinearLayout l=form();EditText name=field(l,"Название",old==null?"":old.name(),false),icon=field(l,"Иконка / эмодзи",old==null?"🍽":old.icon(),false);
        line(l,"Тип действия",15,INK,true);Spinner type=new Spinner(this);type.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Еда","Вода (мл)"}));type.setSelection(old!=null&&old.kind().equals("water")?1:0);type.setEnabled(old==null);l.addView(type);
        EditText amount=field(l,"Объём воды за нажатие, мл",old!=null&&old.kind().equals("water")?Double.toString(old.amount()):"250",true);
        type.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int pos,long id){((View)amount.getParent()).setVisibility(pos==1?View.VISIBLE:View.GONE);}public void onNothingSelected(AdapterView<?> p){}});
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(old==null?"Новое действие":"Настроить действие").setView(scrollForm(l)).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",null);
        if(old!=null&&old.custom())builder.setNeutralButton("Удалить",(d,w)->{Actions.delete(this,old);Quick.refresh(this);render();});
        AlertDialog d=builder.create();d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{try{String n=name.getText().toString().trim(),ic=icon.getText().toString().trim();if(n.isEmpty()||n.length()>80||ic.isEmpty()||ic.length()>12)throw new IllegalArgumentException();String kind=type.getSelectedItemPosition()==1?"water":"food";double a=kind.equals("water")?value(amount,1,10000):1;
            Actions.put(this,new Actions.Item(old==null?"custom_"+UUID.randomUUID().toString().replace("-",""):old.key(),n,ic,kind,a,kind.equals("water")?"мл":"",old==null||old.enabled()));Quick.refresh(this);d.dismiss();render();
        }catch(IllegalArgumentException ex){Toast.makeText(this,"Проверьте значения",Toast.LENGTH_SHORT).show();}}));d.show();
    }
    void medEdit(Meds.Med old){
        LinearLayout l=form();EditText name=field(l,"Название",old==null?"":old.name(),false),dose=field(l,"Доза (как назначено)",old==null?"":old.dose(),false);
        line(l,"Время ежедневного приёма",15,INK,true);TimePicker clock=new TimePicker(this);clock.setIs24HourView(true);clock.setHour(old==null?7:old.hour());clock.setMinute(old==null?0:old.minute());l.addView(clock);
        EditText repeat=field(l,"Повтор напоминания через, мин.",old==null?"30":Integer.toString(old.repeat()),true);
        ScrollView sc=new ScrollView(this);sc.addView(l);
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(old==null?"Добавить лекарство":"Настройка лекарства").setView(sc).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",null);
        if(old!=null)builder.setNeutralButton("Удалить",(di,w)->new AlertDialog.Builder(this).setTitle("Удалить расписание?").setMessage("История приёма останется.").setNegativeButton("Отмена",null).setPositiveButton("Удалить",(d,x)->{Quick.cancel(this,old.id());Meds.delete(this,old.id());Quick.refresh(this);render();}).show());
        AlertDialog d=builder.create();d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w->{try{
            String n=name.getText().toString().trim(),q=dose.getText().toString().trim();double r=value(repeat,5,1440);if(n.isEmpty()||q.isEmpty()||r!=Math.rint(r))throw new IllegalArgumentException();
            long id=old==null?System.currentTimeMillis():old.id();Meds.Med m=new Meds.Med(id,n,q,clock.getHour(),clock.getMinute(),(int)r);if(old!=null)Quick.cancel(this,id);Meds.put(this,m);Quick.schedule(this,m);Quick.refresh(this);d.dismiss();render();permission();
        }catch(IllegalArgumentException ex){Toast.makeText(this,"Проверьте значения",Toast.LENGTH_LONG).show();}}));d.show();
    }
    void shortcutDialog(){
        List<String> keys=Actions.keys(this);
        Set<String> selected=new LinkedHashSet<>(Arrays.asList(prefs.getString("shortcuts","").split(",")));selected.retainAll(keys);
        String[] names=keys.stream().map(k->Quick.label(this,k)).toArray(String[]::new);boolean[] checked=new boolean[keys.size()];for(int i=0;i<keys.size();i++)checked[i]=selected.contains(keys.get(i));
        new AlertDialog.Builder(this).setTitle("Выберите до трёх действий").setMultiChoiceItems(names,checked,(d,i,on)->{String k=keys.get(i);if(on&&selected.size()>=3){((AlertDialog)d).getListView().setItemChecked(i,false);Toast.makeText(this,"Максимум 3",Toast.LENGTH_SHORT).show();}else if(on)selected.add(k);else selected.remove(k);}).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",(d,w)->{prefs.edit().putString("shortcuts",String.join(",",selected)).apply();Quick.shortcuts(this);if(!selected.isEmpty())permission();}).show();
    }
    void importCsv(){new AlertDialog.Builder(this).setTitle("Импорт журнала").setMessage("Импорт возможен только в пустой журнал. Выберите CSV, экспортированный из iCan.").setNegativeButton("Отмена",null).setPositiveButton("Выбрать",(d,w)->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),IMPORT)).show();}
    void export(){Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/csv").putExtra(Intent.EXTRA_TITLE,"ican-events.csv");startActivityForResult(i,EXPORT);}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);
        if(request==IMPORT&&result==RESULT_OK&&data!=null&&data.getData()!=null){
            try(InputStream input=getContentResolver().openInputStream(data.getData());Reader reader=new InputStreamReader(Objects.requireNonNull(input),StandardCharsets.UTF_8)){store.importEvents(CsvImport.events(reader));Toast.makeText(this,"Импорт завершён",Toast.LENGTH_LONG).show();Quick.refresh(this);render();}catch(Exception e){Toast.makeText(this,"Ошибка импорта: проверьте CSV и пустой журнал",Toast.LENGTH_LONG).show();}return;
        }if(request!=EXPORT||result!=RESULT_OK||data==null||data.getData()==null)return;
        try(OutputStream stream=getContentResolver().openOutputStream(data.getData());Writer w=new OutputStreamWriter(Objects.requireNonNull(stream),StandardCharsets.UTF_8)){
            w.write("id,time_utc,kind,a,b,c,note\r\n");
            for(Store.Event e:store.events(null,null,null))w.write(e.id()+","+Instant.ofEpochMilli(e.time())+","+e.kind()+","+raw(e.a())+","+raw(e.b())+","+raw(e.c())+","+Day.csv(e.note())+"\r\n");
            Toast.makeText(this,"Экспорт завершён",Toast.LENGTH_SHORT).show();
        }catch(Exception e){Toast.makeText(this,"Не удалось экспортировать файл",Toast.LENGTH_LONG).show();}
    }
    String raw(Double x){return x==null?"":x.toString();}
}
