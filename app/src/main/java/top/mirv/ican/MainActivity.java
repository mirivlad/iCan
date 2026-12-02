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
    private final BroadcastReceiver changes=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){if(tab==0||tab==1||tab==2)render();}};
    private boolean registered;
    private final android.os.Handler timer=new android.os.Handler(android.os.Looper.getMainLooper());
    private TextView interval;
    private final Runnable tick=new Runnable(){public void run(){if(tab==0&&interval!=null)updateInterval();timer.postDelayed(this,30000);}};
    private static final int BG=0xfff1f5f4, INK=0xff172c2b, MUTED=0xff516965, ACCENT=0xff176c62;
    private Store store; private SharedPreferences prefs; private LinearLayout root, body; private int tab=0;
    private final DateTimeFormatter stamp=DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    @Override public void onCreate(Bundle state) {
        super.onCreate(state); store=new Store(this); prefs=getSharedPreferences("settings",MODE_PRIVATE);
        if(state!=null)tab=state.getInt("tab",0); render();
    }
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putInt("tab",tab);}
    @Override protected void onResume(){super.onResume();if(store!=null){render();Quick.scheduleAll(this);if(android.os.Build.VERSION.SDK_INT>=33)registerReceiver(changes,new IntentFilter(Quick.CHANGE),Context.RECEIVER_NOT_EXPORTED);else registerReceiver(changes,new IntentFilter(Quick.CHANGE));registered=true;timer.post(tick);Updater.check(this,false);}}
    @Override protected void onPause(){super.onPause();if(registered){unregisterReceiver(changes);registered=false;}timer.removeCallbacks(tick);}
    void permission(){if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},50);}
    @Override public void onRequestPermissionsResult(int code,String[] perms,int[] results){super.onRequestPermissionsResult(code,perms,results);if(code==50){Quick.scheduleAll(this);render();}}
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
        TextView header=label("iCan",30,INK,true);header.setPadding(dp(14),dp(3),dp(14),dp(3));root.addView(header);
        ScrollView scroll=new ScrollView(this);body=vertical();body.setPadding(dp(10),dp(2),dp(10),dp(6));scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(tab==0)overview();else if(tab==1)journal();else if(tab==2)stats();else settings();
        LinearLayout nav=new LinearLayout(this);nav.setBackgroundColor(Color.WHITE);
        String[] names={"⌂","☷","▥","⚙"};String[] accessible={"Обзор","Журнал","Статистика","Настройки"};
        for(int i=0;i<names.length;i++){final int index=i;Button b=button(names[i],()->{tab=index;render();},i==tab);b.setTextSize(26);b.setContentDescription(accessible[i]);b.setPadding(dp(2),0,dp(2),0);nav.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));}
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
    void overview(){
        LocalDate d=today();int cigarettes=count("smoke",d),coffee=count("coffee",d);
        LinearLayout c=card("");c.setPadding(dp(8),dp(5),dp(8),dp(5));
        quickPair(c,big("+ 🚬  "+cigarettes,"Добавить сигарету. Сегодня "+cigarettes,()->quick("smoke"),true),big("+ ☕  "+coffee,"Добавить кофе. Сегодня "+coffee,()->quick("coffee"),true),82);
        interval=label("",15,MUTED,false);c.addView(interval);updateInterval();
        line(c,cigarettes+" / "+baseline()+"  •  "+money(cigarettes*price()),15,INK,true);
        c=card("");c.setPadding(dp(8),dp(5),dp(8),dp(5));
        List<Store.Event> bp=store.events("kind=?",new String[]{"bp"},"1");String bpLabel="♥  +";
        if(!bp.isEmpty()){Store.Event e=bp.get(0);bpLabel="♥ "+n(e.a())+"/"+n(e.b())+" · "+n(e.c());}
        Button pressure=button(bpLabel,this::bpDialog,false);pressure.setTextSize(20);pressure.setContentDescription("Записать давление и пульс. "+bpLabel);c.addView(pressure,new LinearLayout.LayoutParams(-1,dp(56)));
        LinearLayout r=new LinearLayout(this);
        String[] icons={"+ 🌙","+ 🙂","+ ⚡","+ 💊"};String[] desc={"Записать сон","Записать самочувствие","Записать мигрень","Внеплановое лекарство"};
        Runnable[] run={()->numericDialog("Сон","Длительность, часы","sleep",0.1,24),()->numericDialog("Самочувствие","Оценка 1–10","well",1,10),()->numericDialog("Мигрень","Интенсивность 1–10","migraine",1,10),this::medDialog};
        for(int i=0;i<icons.length;i++){Button b=button(icons[i],run[i],false);b.setTextSize(20);b.setContentDescription(desc[i]);r.addView(b,new LinearLayout.LayoutParams(0,dp(52),1));}c.addView(r);
        c=card("💊 Лекарства");c.setPadding(dp(8),dp(4),dp(8),dp(4));
        List<Meds.Med> meds=Meds.all(this);
        if(meds.isEmpty())action(c,"+ Добавить лекарство",()->{tab=3;render();medEdit(null);},false);
        for(int i=0;i<meds.size();i+=2){LinearLayout row=new LinearLayout(this);for(int j=i;j<Math.min(i+2,meds.size());j++){
            Meds.Med m=meds.get(j);boolean taken=Meds.taken(this,m,m.today());
            Button b=button((taken?"✓ ":"+ 💊 ")+m.name()+"\n"+m.clock(),()->{if(!Meds.taken(this,m,m.today()))new AlertDialog.Builder(this).setTitle("Отметить приём?").setMessage(m.name()+" — "+m.dose()+" ("+m.clock()+")").setNegativeButton("Отмена",null).setPositiveButton("Принято",(di,w)->{Quick.log(this,Long.toString(m.id()),m.today());render();}).show();else Toast.makeText(this,"Уже принято сегодня",Toast.LENGTH_SHORT).show();},!taken);
            b.setTextSize(16);b.setContentDescription(m.name()+", "+m.clock()+", "+(taken?"принято":"не отмечено"));row.addView(b,new LinearLayout.LayoutParams(0,dp(60),1));}c.addView(row);}
    }
    String describe(Store.Event e){return switch(e.kind()){
        case "smoke"->"Сигарета";case "coffee"->"Кофе";case "bp"->"Давление "+n(e.a())+"/"+n(e.b())+", пульс "+n(e.c());
        case "med"->"Лекарство: "+e.note();case "sleep"->"Сон "+n(e.a())+" ч";case "well"->"Самочувствие "+n(e.a())+"/10";
        case "migraine"->"Мигрень "+n(e.a())+"/10";default->e.kind();};}
    void journal(){
        LinearLayout c=card("Журнал • последние 200 записей");
        List<Store.Event> events=store.events(null,null,"200");if(events.isEmpty())line(c,"Пока нет записей",16,MUTED,false);
        for(Store.Event e:events){TextView t=label(time(e.time())+"\n"+describe(e),16,INK,false);t.setPadding(0,dp(12),0,dp(12));t.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Удалить запись?").setMessage(describe(e)+"\n"+time(e.time())).setNegativeButton("Отмена",null).setPositiveButton("Удалить",(di,w)->{store.delete(e.id());Quick.scheduleAll(this);Quick.refresh(this);render();}).show());c.addView(t);}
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
        c=card("Лекарства");
        for(Meds.Med m:Meds.all(this))action(c,m.name()+" • "+m.dose()+" • "+m.clock(),()->medEdit(m),false);
        action(c,"+ Лекарство",()->medEdit(null),true);
        line(c,"Повтор до отметки о приёме, в пределах календарного дня. Напоминания могут задерживаться Android.",13,MUTED,false);
        action(c,"Разрешить уведомления",this::permission,false);
        if(android.os.Build.VERSION.SDK_INT>=31&&!getSystemService(AlarmManager.class).canScheduleExactAlarms())action(c,"Разрешить точные напоминания",()->startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,android.net.Uri.parse("package:"+getPackageName()))),false);
        c=card("Быстрые отметки");action(c,"Действия в шторке (до 3)",this::shortcutDialog,false);
        line(c,"Виджет iCan добавляется через меню виджетов рабочего стола. Плитки кофе и сигареты — через редактирование шторки Android.",13,MUTED,false);
        c=card("Обновления");CheckBox auto=new CheckBox(this);auto.setText("Проверять обновления при запуске");auto.setChecked(prefs.getBoolean("auto_update",true));auto.setOnCheckedChangeListener((b,v)->prefs.edit().putBoolean("auto_update",v).apply());c.addView(auto);
        action(c,"Проверить обновления",()->Updater.check(this,true),false);
        if(new File(getCacheDir(),"update.apk").isFile())action(c,"Установить скачанное обновление",()->Updater.install(this),false);
        c=card("Приватность");line(c,"Наблюдения остаются на устройстве. Интернет используется только для проверки и загрузки обновлений GitHub. Экспорт CSV не шифруется.",15,INK,false);action(c,"Экспорт CSV",this::export,false);action(c,"Импорт CSV (пустой журнал)",this::importCsv,false);
        c=card("О приложении");line(c,"iCan 0.2.0-alpha01",18,INK,true);line(c,"Дневник наблюдений, не медицинское устройство. Не назначает лечение и не заменяет медицинскую помощь. Не используйте приложение как единственный источник критически важных напоминаний.",14,MUTED,false);
    }
    void medEdit(Meds.Med old){
        LinearLayout l=form();EditText name=field(l,"Название",old==null?"":old.name(),false),dose=field(l,"Доза (как назначено)",old==null?"":old.dose(),false);
        TimePicker clock=new TimePicker(this);clock.setIs24HourView(true);clock.setHour(old==null?7:old.hour());clock.setMinute(old==null?0:old.minute());l.addView(clock);
        EditText repeat=field(l,"Повтор через минут",old==null?"30":Integer.toString(old.repeat()),true);
        ScrollView sc=new ScrollView(this);sc.addView(l);
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(old==null?"Добавить лекарство":"Настройка лекарства").setView(sc).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",null);
        if(old!=null)builder.setNeutralButton("Удалить",(di,w)->new AlertDialog.Builder(this).setTitle("Удалить расписание?").setMessage("История приёма останется.").setNegativeButton("Отмена",null).setPositiveButton("Удалить",(d,x)->{Quick.cancel(this,old.id());Meds.delete(this,old.id());Quick.refresh(this);render();}).show());
        AlertDialog d=builder.create();d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w->{try{
            String n=name.getText().toString().trim(),q=dose.getText().toString().trim();double r=value(repeat,5,1440);if(n.isEmpty()||q.isEmpty()||r!=Math.rint(r))throw new IllegalArgumentException();
            long id=old==null?System.currentTimeMillis():old.id();Meds.Med m=new Meds.Med(id,n,q,clock.getHour(),clock.getMinute(),(int)r);if(old!=null)Quick.cancel(this,id);Meds.put(this,m);Quick.schedule(this,m);Quick.refresh(this);d.dismiss();render();permission();
        }catch(IllegalArgumentException ex){Toast.makeText(this,"Проверьте значения",Toast.LENGTH_LONG).show();}}));d.show();
    }
    void shortcutDialog(){
        List<String> keys=new ArrayList<>(Arrays.asList("smoke","coffee"));for(Meds.Med m:Meds.all(this))keys.add(Long.toString(m.id()));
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
