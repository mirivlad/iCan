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
    private static final int EXPORT=41;
    private static final int BG=0xfff1f5f4, INK=0xff172c2b, MUTED=0xff516965, ACCENT=0xff176c62;
    private Store store; private SharedPreferences prefs; private LinearLayout root, body; private int tab=0;
    private final DateTimeFormatter stamp=DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    @Override public void onCreate(Bundle state) {
        super.onCreate(state); store=new Store(this); prefs=getSharedPreferences("settings",MODE_PRIVATE);
        if(state!=null)tab=state.getInt("tab",0); render();
    }
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putInt("tab",tab);}
    @Override protected void onResume(){super.onResume();if(store!=null)render();}
    @Override protected void onDestroy(){if(store!=null)store.close();super.onDestroy();}
    int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    int boundary(){return prefs.getInt("boundary",5);}
    int baseline(){return prefs.getInt("baseline",20);}
    double price(){return prefs.getFloat("price",0);}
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
        TextView header=label("iCan",30,INK,true);header.setPadding(dp(18),dp(12),dp(18),dp(8));root.addView(header);
        ScrollView scroll=new ScrollView(this);body=vertical();body.setPadding(dp(14),dp(4),dp(14),dp(12));scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(tab==0)overview();else if(tab==1)journal();else if(tab==2)stats();else settings();
        LinearLayout nav=new LinearLayout(this);nav.setBackgroundColor(Color.WHITE);
        String[] names={"Обзор","Журнал","Статистика","Настройки"};
        for(int i=0;i<names.length;i++){final int index=i;Button b=button(names[i],()->{tab=index;render();},i==tab);b.setTextSize(12);b.setPadding(dp(2),0,dp(2),0);nav.addView(b,new LinearLayout.LayoutParams(0,dp(56),1));}
        root.addView(nav);setContentView(root);root.requestApplyInsets();
    }
    int count(String kind,LocalDate d){return store.count(kind,start(d),start(d.plusDays(1)));}
    void save(String k,Double a,Double b,Double c,String note){store.add(k,a,b,c,note);Toast.makeText(this,"Записано",Toast.LENGTH_SHORT).show();render();}
    void quick(String kind){save(kind,null,null,null,"");}
    void overview(){
        LocalDate d=today();int cigarettes=count("smoke",d),coffee=count("coffee",d);
        LinearLayout c=card("Мой день • "+d.format(DateTimeFormatter.ofPattern("dd.MM")));
        line(c,cigarettes+" / "+baseline()+" сигарет",30,INK,true);
        ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(Math.max(1,baseline()));progress.setProgress(Math.min(cigarettes,baseline()));c.addView(progress,new LinearLayout.LayoutParams(-1,dp(12)));
        List<Store.Event> last=store.events("kind=?",new String[]{"smoke"},"1");
        if(!last.isEmpty()){long mins=Math.max(0,(System.currentTimeMillis()-last.get(0).time())/60000);line(c,"Последняя: "+mins+" мин назад",14,MUTED,false);}
        line(c,"Затраты за день: "+money(cigarettes*price()),15,INK,false);
        action(c,"+ Сигарета",()->quick("smoke"),true);
        line(c,"Кофе: "+coffee+" кружек",20,INK,true);action(c,"+ Кофе",()->quick("coffee"),false);
        c=card("Здоровье");
        List<Store.Event> bp=store.events("kind=?",new String[]{"bp"},"1");
        if(!bp.isEmpty()){Store.Event e=bp.get(0);line(c,n(e.a())+"/"+n(e.b())+" • пульс "+n(e.c()),23,INK,true);line(c,time(e.time()),13,MUTED,false);}
        else line(c,"Нет измерений",18,MUTED,false);
        pair(c,"+ Давление",this::bpDialog,"+ Лекарство",this::medDialog);
        pair(c,"+ Сон",()->numericDialog("Сон","Длительность, часы","sleep",0.1,24),"+ Самочувствие",()->numericDialog("Самочувствие","Оценка 1–10","well",1,10));
        action(c,"+ Мигрень",()->numericDialog("Мигрень","Интенсивность 1–10","migraine",1,10),false);
        c=card("Последние события");for(Store.Event e:store.events(null,null,"5"))line(c,time(e.time())+" • "+describe(e),14,INK,false);
    }
    String describe(Store.Event e){return switch(e.kind()){
        case "smoke"->"Сигарета";case "coffee"->"Кофе";case "bp"->"Давление "+n(e.a())+"/"+n(e.b())+", пульс "+n(e.c());
        case "med"->"Лекарство: "+e.note();case "sleep"->"Сон "+n(e.a())+" ч";case "well"->"Самочувствие "+n(e.a())+"/10";
        case "migraine"->"Мигрень "+n(e.a())+"/10";default->e.kind();};}
    void journal(){
        LinearLayout c=card("Журнал • последние 200 записей");
        List<Store.Event> events=store.events(null,null,"200");if(events.isEmpty())line(c,"Пока нет записей",16,MUTED,false);
        for(Store.Event e:events){TextView t=label(time(e.time())+"\n"+describe(e),16,INK,false);t.setPadding(0,dp(12),0,dp(12));t.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Удалить запись?").setMessage(describe(e)+"\n"+time(e.time())).setNegativeButton("Отмена",null).setPositiveButton("Удалить",(di,w)->{store.delete(e.id());render();}).show());c.addView(t);}
        line(c,"Нажмите на запись, чтобы удалить ошибочный ввод.",13,MUTED,false);
    }
    void stats(){
        LinearLayout c=card("Последние 7 дней");int total=0,completed=0;
        for(int i=6;i>=0;i--){LocalDate d=today().minusDays(i);int k=count("smoke",d);total+=k;if(i>0)completed+=k;
            line(c,d.format(DateTimeFormatter.ofPattern("dd.MM"))+"   "+k+" сиг.   •   "+money(k*price()),15,INK,false);
            ProgressBar p=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);p.setMax(Math.max(1,Math.max(k,baseline())));p.setProgress(k);c.addView(p,new LinearLayout.LayoutParams(-1,dp(10)));
        }
        line(c,"Всего: "+total+" • "+money(total*price()),20,INK,true);
        line(c,"Базовый ориентир: "+baseline()+" сигарет/день",14,MUTED,false);
        line(c,"Неполные дни и дни без записей не позволяют достоверно оценить экономию.",13,MUTED,false);
        c=card("Экспорт");action(c,"Экспортировать все события CSV",this::export,false);
    }
    EditText field(LinearLayout l,String hint,String value,boolean numeric){EditText e=new EditText(this);e.setHint(hint);e.setText(value);e.setSingleLine(true);if(numeric)e.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);l.addView(e);return e;}
    LinearLayout form(){LinearLayout l=vertical();l.setPadding(dp(20),dp(8),dp(20),dp(8));return l;}
    double value(EditText e,double min,double max){double x=Double.parseDouble(e.getText().toString().trim().replace(',','.'));if(!Double.isFinite(x)||x<min||x>max)throw new IllegalArgumentException();return x;}
    void dialog(String title,LinearLayout form,Runnable commit){AlertDialog d=new AlertDialog.Builder(this).setTitle(title).setView(form).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",null).create();d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w->{try{commit.run();d.dismiss();}catch(IllegalArgumentException ex){Toast.makeText(this,"Проверьте введённые значения",Toast.LENGTH_LONG).show();}}));d.show();}
    void bpDialog(){LinearLayout l=form();EditText a=field(l,"Верхнее давление","",true),b=field(l,"Нижнее давление","",true),c=field(l,"Пульс","",true);dialog("Давление и пульс",l,()->{double x=value(a,1,400),y=value(b,1,400),z=value(c,1,350);if(x<y||x!=Math.rint(x)||y!=Math.rint(y)||z!=Math.rint(z))throw new IllegalArgumentException();save("bp",x,y,z,"");});}
    void medDialog(){LinearLayout l=form();EditText a=field(l,"Название препарата","",false),b=field(l,"Принятая доза и единицы","",false);dialog("Фактический приём",l,()->{String name=a.getText().toString().trim(),dose=b.getText().toString().trim();if(name.isEmpty()||dose.isEmpty())throw new IllegalArgumentException();save("med",null,null,null,name+" — "+dose);});}
    void numericDialog(String title,String hint,String kind,double min,double max){LinearLayout l=form();EditText a=field(l,hint,"",true);dialog(title,l,()->save(kind,value(a,min,max),null,null,""));}
    void settings(){
        LinearLayout c=card("Граница суток и расчёты");
        line(c,"Начало суток: "+boundary()+":00",17,INK,false);line(c,"Базовый уровень: "+baseline()+" сиг./день",17,INK,false);line(c,"Цена сигареты: "+money(price()),17,INK,false);
        action(c,"Изменить настройки",()->{LinearLayout l=form();EditText h=field(l,"Час начала суток",Integer.toString(boundary()),true),b=field(l,"Базовое количество",Integer.toString(baseline()),true),p=field(l,"Цена одной сигареты",Double.toString(price()),true),u=field(l,"Валюта",prefs.getString("currency","₽"),false);dialog("Настройки",l,()->{double hour=value(h,0,23),base=value(b,1,1000),cost=value(p,0,100000);String unit=u.getText().toString().trim();if(hour!=Math.rint(hour)||base!=Math.rint(base)||unit.isEmpty()||unit.length()>10)throw new IllegalArgumentException();prefs.edit().putInt("boundary",(int)hour).putInt("baseline",(int)base).putFloat("price",(float)cost).putString("currency",unit).apply();render();});},false);
        c=card("Приватность");line(c,"Данные хранятся на устройстве. Экспорт CSV не шифруется.",15,INK,false);action(c,"Экспорт CSV",this::export,false);
        c=card("О приложении");line(c,"iCan 0.1.0-alpha01",18,INK,true);line(c,"Дневник наблюдений, не медицинское устройство. Не назначает лечение и не заменяет медицинскую помощь. Напоминания о лекарствах пока не реализованы.",14,MUTED,false);
    }
    void export(){Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/csv").putExtra(Intent.EXTRA_TITLE,"ican-events.csv");startActivityForResult(i,EXPORT);}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request!=EXPORT||result!=RESULT_OK||data==null||data.getData()==null)return;
        try(OutputStream stream=getContentResolver().openOutputStream(data.getData());Writer w=new OutputStreamWriter(Objects.requireNonNull(stream),StandardCharsets.UTF_8)){
            w.write("id,time_utc,kind,a,b,c,note\r\n");
            for(Store.Event e:store.events(null,null,null))w.write(e.id()+","+Instant.ofEpochMilli(e.time())+","+e.kind()+","+raw(e.a())+","+raw(e.b())+","+raw(e.c())+","+Day.csv(e.note())+"\r\n");
            Toast.makeText(this,"Экспорт завершён",Toast.LENGTH_SHORT).show();
        }catch(Exception e){Toast.makeText(this,"Не удалось экспортировать файл",Toast.LENGTH_LONG).show();}
    }
    String raw(Double x){return x==null?"":x.toString();}
}
