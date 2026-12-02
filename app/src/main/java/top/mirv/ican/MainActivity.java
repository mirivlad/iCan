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
    static void notifyChange(){MainActivity a=active.get();if(a!=null)a.runOnUiThread(()->{if(!a.isFinishing()&&!a.isDestroyed()&&a.tab<3&&!a.editing)a.render();});}
    private final android.os.Handler timer=new android.os.Handler(android.os.Looper.getMainLooper());
    private TextView interval; private boolean editing; private DashboardDraft draft; private int statsDays=7; private String statsMetric="all";
    private final Runnable tick=new Runnable(){public void run(){if(tab==0&&interval!=null)updateInterval();timer.postDelayed(this,30000);}};
    private int BG=0xfff3f6f5, INK=0xff172c2b, MUTED=0xff516965, ACCENT=0xff176c62, SURFACE=Color.WHITE, SOFT=0xffe6f0ee;
    private boolean dark, compact; private String settingsPage="",journalKind="",journalQuery="";private int journalLimit=100;private ScrollView mainScroll;private int renderedTab=-1;private Set<String> comparison=new LinkedHashSet<>();
    void palette(){dark=Meds.prefs(this).getString("theme","light").equals("dark");compact=Meds.prefs(this).getBoolean("compact",false);
        if(dark){BG=0xff111c1b;SURFACE=0xff1d2b2a;INK=0xffedf5f2;MUTED=0xffadbfbb;ACCENT=0xff96d9c9;SOFT=0xff2b4541;}}
    android.graphics.drawable.Drawable ripple(int color,int radius){return new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(dark?0x22ffffff:0x16000000),bg(color,radius),bg(Color.WHITE,radius));}
    int primaryBg(){return dark?0xff285e53:0xff176c62;}
    int tileColor(String kind){if(dark)return switch(kind){case "smoke"->0xff285e53;case "coffee","food"->0xff43372b;case "sleep"->0xff39354c;case "bp","glucose","migraine"->0xff47323b;case "water"->0xff243f50;default->0xff293e39;};return switch(kind){case "smoke"->0xff176c62;case "coffee","food"->0xfff4e9dc;case "sleep"->0xffeae7f5;case "bp","glucose","migraine"->0xfff7e8e8;case "water"->0xffe0eff7;case "weight","pulse"->0xffe8ebf8;default->0xffe5efea;};}

    private Store store; private SharedPreferences prefs; private LinearLayout root, body; private int tab=0;
    private final DateTimeFormatter stamp=DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    @Override public void onCreate(Bundle state) {
        palette();if(dark)setTheme(android.R.style.Theme_Material_NoActionBar);super.onCreate(state); store=new Store(this); prefs=getSharedPreferences("settings",MODE_PRIVATE);
        if(state!=null){tab=state.getInt("tab",0);settingsPage=state.getString("settingsPage","");ArrayList<String> k=state.getStringArrayList("draftKeys");int[] w=state.getIntArray("draftWidths"),h=state.getIntArray("draftHeights");if(k!=null&&w!=null&&h!=null&&w.length==k.size()&&h.length==k.size()){draft=new DashboardDraft(k);for(int i=0;i<k.size();i++)draft.resize(k.get(i),w[i],h[i]);draft.restore(state.getString("draftRows",""));editing=true;tab=0;}} render();
    }
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putInt("tab",tab);out.putString("settingsPage",settingsPage);if(editing&&draft!=null){out.putStringArrayList("draftKeys",new ArrayList<>(draft.keys));int[] w=new int[draft.keys.size()],h=w.clone();for(int i=0;i<w.length;i++){w[i]=draft.width(draft.keys.get(i));h[i]=draft.height(draft.keys.get(i));}out.putIntArray("draftWidths",w);out.putIntArray("draftHeights",h);out.putString("draftRows",draft.encode());}}
    @Override protected void onResume(){super.onResume();active=new java.lang.ref.WeakReference<>(this);if(store!=null){render();Quick.scheduleAll(this);timer.post(tick);if(!editing)Updater.check(this,false);}}
    @Override protected void onPause(){super.onPause();if(active.get()==this)active.clear();timer.removeCallbacks(tick);}
    void permission(){if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},50);}
    @Override public void onRequestPermissionsResult(int code,String[] perms,int[] results){super.onRequestPermissionsResult(code,perms,results);if(code==50){Quick.scheduleAll(this);render();}}
    @Override protected void onDestroy(){if(store!=null)store.close();super.onDestroy();}
    int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    int boundary(){return prefs.getInt("boundary",5);}
    int baseline(){return prefs.getInt("baseline",20);}
    double price(){return Finance.unit(prefs.getFloat("pack_price",prefs.getFloat("price",0)*20),prefs.getInt("pack_size",20));}
    int target(){return prefs.getInt("smoke_target",0);}
    LocalDate smokeStart(){
        long now=System.currentTimeMillis(), first=prefs.getLong("smoke_tracking_since",now);
        try(android.database.Cursor c=store.getReadableDatabase().rawQuery("SELECT min(time) FROM events WHERE kind='smoke'",null)){
            if(c.moveToFirst()&&!c.isNull(0))first=Math.min(first,c.getLong(0));
        }
        // Preserve the start of old zero-smoking days when migrating from manual confirmation.
        if(!prefs.contains("smoke_tracking_since"))for(String day:prefs.getStringSet("confirmed_smoke_days",Collections.emptySet()))try{
            first=Math.min(first,start(LocalDate.parse(day)));
        }catch(java.time.format.DateTimeParseException ignored){}
        if(Actions.available(this,"smoke")||first<now||prefs.contains("smoke_tracking_since"))
            if(!prefs.contains("smoke_tracking_since")||first!=prefs.getLong("smoke_tracking_since",now))
                prefs.edit().putLong("smoke_tracking_since",first).apply();
        return Day.date(first,boundary(),ZoneId.systemDefault());
    }
    LocalDate today(){return Day.date(System.currentTimeMillis(),boundary(),ZoneId.systemDefault());}
    long start(LocalDate d){return Day.start(d,boundary(),ZoneId.systemDefault());}
    String time(long millis){return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(stamp);}
    String money(double v){return String.format(new Locale("ru","RU"),Math.abs(v-Math.rint(v))<0.005?"%,.0f":"%,.2f",v)+" "+prefs.getString("currency","₽");}
    String n(Double d){return d==null?"—":d==Math.rint(d)?Long.toString(d.longValue()):Double.toString(d);}
    GradientDrawable bg(int color,int radius){GradientDrawable b=new GradientDrawable();b.setColor(color);b.setCornerRadius(dp(radius));return b;}
    LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    void line(LinearLayout l,String s,int size,int color,boolean bold){TextView t=label(s,size,color,bold);t.setPadding(0,dp(3),0,dp(3));l.addView(t);}
    LinearLayout card(String title){LinearLayout c=vertical();c.setPadding(dp(16),dp(12),dp(16),dp(12));c.setBackground(bg(SURFACE,20));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(12);body.addView(c,p);if(!title.isEmpty())line(c,title,15,MUTED,true);return c;}
    Button button(String text,Runnable onClick,boolean primary){Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextSize(15);b.setTextColor(primary?Color.WHITE:ACCENT);b.setBackground(ripple(primary?primaryBg():SOFT,14));b.setStateListAnimator(null);b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setPadding(dp(8),dp(8),dp(8),dp(8));b.setOnClickListener(v->onClick.run());return b;}
    void action(LinearLayout c,String text,Runnable onClick,boolean primary){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(6);c.addView(button(text,onClick,primary),p);}
    void pair(LinearLayout c,String a,Runnable ra,String b,Runnable rb){LinearLayout r=new LinearLayout(this);for(Button x:new Button[]{button(a,ra,false),button(b,rb,false)}){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(2),0,dp(2),0);r.addView(x,p);}c.addView(r);}
    void render(){
        int keepY=tab==0&&renderedTab==0&&editing&&mainScroll!=null?mainScroll.getScrollY():0;
        renderedTab=tab;
        root=vertical();root.setBackgroundColor(BG);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(SURFACE);getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        if(android.os.Build.VERSION.SDK_INT>=30)root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets in=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(in.left,in.top,in.right,in.bottom);return i;});
        else root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
        LinearLayout headerRow=new LinearLayout(this);headerRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView header=label(tab==0?(editing?"Экран":"iCan"):tab==1?"Журнал":tab==2?"Аналитика":settingsPage.isEmpty()?"Настройки":settingsPage,26,INK,true);header.setPadding(dp(16),dp(10),dp(8),dp(8));headerRow.addView(header,new LinearLayout.LayoutParams(0,-2,1));
        if(tab==0&&editing){Button cancel=button("×",this::cancelEdit,false);cancel.setTextSize(25);cancel.setContentDescription("Отменить изменения");headerRow.addView(cancel,0,new LinearLayout.LayoutParams(dp(48),dp(48)));Button plus=button("+",this::homeCatalog,false);plus.setTextSize(24);plus.setContentDescription("Добавить виджет");headerRow.addView(plus,new LinearLayout.LayoutParams(dp(48),dp(48)));}
        if(tab==0){Button edit=button(editing?"Готово":"✎",editing?this::saveEdit:this::beginEdit,editing);edit.setContentDescription(editing?"Сохранить раскладку":"Редактировать экран");headerRow.addView(edit,new LinearLayout.LayoutParams(dp(editing?86:54),dp(48)));}
        if(tab==3&&!settingsPage.isEmpty()){Button back=button("‹",()->{settingsPage="";render();},false);back.setContentDescription("Назад");headerRow.addView(back,0,new LinearLayout.LayoutParams(dp(42),dp(48)));}root.addView(headerRow);
        ScrollView scroll=new ScrollView(this);mainScroll=scroll;body=vertical();body.setPadding(dp(10),dp(2),dp(10),dp(6));scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(Actions.available(this,"smoke"))smokeStart();
        if(tab==0)overview();else if(tab==1)journal();else if(tab==2)stats();else settings();
        LinearLayout nav=new LinearLayout(this);nav.setBackgroundColor(SURFACE);nav.setPadding(dp(4),dp(5),dp(4),dp(4));
        String[] names={"Главная","Журнал","Аналитика","Настройки"};
        for(int i=0;i<names.length;i++){final int index=i;LinearLayout item=vertical();item.setGravity(Gravity.CENTER);item.setPadding(0,dp(3),0,dp(3));item.setBackground(ripple(i==tab?SOFT:SURFACE,16));int tint=i==tab?ACCENT:MUTED;
            NavIcon icon=new NavIcon(this,i,tint);item.addView(icon,new LinearLayout.LayoutParams(dp(25),dp(25)));
            TextView caption=label(names[i],11,tint,i==tab);caption.setGravity(Gravity.CENTER);item.addView(caption);item.setContentDescription(names[i]);item.setFocusable(true);item.setOnClickListener(v->{tab=index;editing=false;settingsPage="";render();});nav.addView(item,new LinearLayout.LayoutParams(0,dp(58),1));}
        if(!editing)root.addView(nav);setContentView(root);root.requestApplyInsets();if(keepY>0)scroll.post(()->scroll.scrollTo(0,keepY));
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
        LinearLayout l=vertical();String title=Actions.title(this,key),value=tileValue(key);Actions.Item item=Actions.get(this,key);String kind=item==null?"med":item.kind();
        int fill=tileColor(kind),ink=kind.equals("smoke")?Color.WHITE:INK,muted=kind.equals("smoke")?0xffc5e7df:MUTED;
        boolean taken=false;if(item==null)try{Meds.Med m=Meds.get(this,Long.parseLong(key));taken=m!=null&&Meds.taken(this,m,m.today());}catch(NumberFormatException ignored){}
        l.setBackground(ripple(fill,20));l.setPadding(dp(compact?9:12),dp(compact?7:10),dp(compact?9:12),dp(compact?7:10));l.setMinimumHeight(dp(compact?84:103));
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);TextView glyph=label(Actions.icon(this,key),22,ink,false);top.addView(glyph,new LinearLayout.LayoutParams(0,-2,1));
        TextView add=label(editing?"":taken?"✓":"+",21,ink,true);top.addView(add);l.addView(top);
        String main=kind.equals("smoke")?value+" / "+baseline():item==null?(taken?"Принято":value):value.isEmpty()?"+":value;
        TextView big=label(main,(editing&&draft!=null?draft.width(key):Actions.span(this,key))==2?18:22,ink,true);big.setMaxLines(2);l.addView(big);
        TextView caption=label(title,13,ink,false);caption.setMaxLines(2);l.addView(caption);
        if(kind.equals("smoke")&&price()>0)line(l,money(count("smoke",today())*price()),12,muted,false);if(item==null&&taken)line(l,value.replace("✓ ",""),12,muted,false);
        l.setFocusable(true);l.setContentDescription(title+", "+main);l.setOnClickListener(v->{if(!editing)perform(key);});
        if(!editing)l.setOnLongClickListener(v->{beginEdit();return true;});
        return l;
    }
    DashboardDraft currentLayout(){
        DashboardDraft d=new DashboardDraft(Actions.homeOrder(this));
        for(String k:d.keys)d.resize(k,Actions.span(this,k),prefs.getInt("height6_"+k,0));d.restore(prefs.getString("dashboard_rows_v2",""));return d;
    }
    void beginEdit(){if(editing)return;draft=currentLayout();editing=true;tab=0;settingsPage="";render();}
    void cancelEdit(){editing=false;draft=null;render();}
    void saveEdit(){
        if(draft==null)return;
        for(String k:draft.keys)if(!Actions.available(this,k)||!Actions.homeVisible(this,k))Actions.addHome(this,k);
        List<String> all=Actions.order(this);SharedPreferences.Editor edit=prefs.edit();
        for(String k:all)edit.putBoolean("home_hidden_"+k,!draft.keys.contains(k));
        for(String k:draft.keys)edit.putInt("width6_"+k,draft.width(k)).putInt("height6_"+k,draft.height(k));
        List<String> order=new ArrayList<>(draft.keys);for(String k:all)if(!order.contains(k))order.add(k);
        edit.putString("dashboard_rows_v2",draft.encode()).putString("action_order",String.join(",",order)).apply();editing=false;draft=null;Quick.refresh(this);render();
    }
    void overview(){
        interval=null;
        if(editing)line(body,"Перетащи на карточку для обмена. На край — для добавления в строку, между рядами — для новой строки.",14,MUTED,false);
        else line(body,"Сегодня, "+today().format(DateTimeFormatter.ofPattern("d MMMM",new Locale("ru","RU"))),14,MUTED,true);
        DashboardDraft layout=editing&&draft!=null?draft:currentLayout();
        DashboardLayout grid=new DashboardLayout(this,layout,editing,mainScroll,new DashboardLayout.Host(){
            public View card(String k){return tile(k);}
            public String title(String k){return Actions.title(MainActivity.this,k);}
            public void removed(String k){draft.remove(k);render();}
            public void options(String k){editOptions(k);}
        },INK,SOFT);
        body.addView(grid,new LinearLayout.LayoutParams(-1,-2));
        if(editing){action(body,"+ Добавить виджет",this::homeCatalog,true);return;}
        if(layout.keys.isEmpty()){action(body,"+ Добавить виджет",()->{beginEdit();homeCatalog();},true);return;}
        if(Actions.available(this,"smoke")&&Actions.homeVisible(this,"smoke")){interval=label("",14,MUTED,false);body.addView(interval);updateInterval();if(price()>0){TextView finance=label("Цель: "+target()+" сиг./день · "+money(Finance.projection(baseline(),target(),price(),30))+"/мес. (прогноз)",14,ACCENT,true);finance.setOnClickListener(v->{tab=2;statsMetric="smoke";render();});body.addView(finance);}}
    }
    void editOptions(String key){
        if(!editing||draft==null)return;
        String[] names={"Уже","Шире","Выше (размер)","Ниже (размер)","Обмен с предыдущей","Обмен со следующей","Убрать с экрана","Отдельная строка"};
        new AlertDialog.Builder(this).setTitle(Actions.title(this,key)).setItems(names,(d,i)->{
            int w=draft.width(key),h=draft.height(key),pos=draft.keys.indexOf(key),wi=0;for(int j=0;j<DashboardDraft.WIDTHS.length;j++)if(DashboardDraft.WIDTHS[j]==w)wi=j;
            switch(i){case 0->draft.resize(key,DashboardDraft.WIDTHS[Math.max(0,wi-1)],h);case 1->draft.resize(key,DashboardDraft.WIDTHS[Math.min(DashboardDraft.WIDTHS.length-1,wi+1)],h);case 2->draft.resize(key,w,h+1);case 3->draft.resize(key,w,h-1);case 4->{if(pos>0)draft.move(key,draft.keys.get(pos-1));}case 5->{if(pos+1<draft.keys.size())draft.move(key,draft.keys.get(pos+1));}case 6->draft.remove(key);case 7->draft.newRow(key,draft.rows().size());}
            render();}).setNegativeButton("Закрыть",null).show();
    }
    void homeCatalog(){
        if(!editing||draft==null)return;
        List<String> keys=new ArrayList<>();for(Actions.Item i:Actions.all(this))if(!draft.keys.contains(i.key()))keys.add(i.key());
        for(Meds.Med m:Meds.all(this)){String key=Long.toString(m.id());if(!draft.keys.contains(key))keys.add(key);}
        LinearLayout catalog=vertical();catalog.setPadding(dp(16),dp(8),dp(16),dp(16));ScrollView sc=new ScrollView(this);sc.addView(catalog);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Добавить виджет").setView(sc).setNegativeButton("Закрыть",null).create();
        if(keys.isEmpty())line(catalog,"Все доступные виджеты уже на экране. Новые лекарства и действия можно создать в настройках.",15,MUTED,false);
        for(int i=0;i<keys.size();i+=2){LinearLayout row=new DashboardRow(this);for(int j=i;j<Math.min(i+2,keys.size());j++){
            String k=keys.get(j);View preview=tile(k);preview.setContentDescription("Добавить "+Actions.title(this,k));preview.setOnClickListener(v->{draft.add(k,Actions.span(this,k),prefs.getInt("height6_"+k,0));dialog.dismiss();render();});preview.setOnLongClickListener(null);
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(4),dp(4),dp(4),dp(4));row.addView(preview,p);}
            catalog.addView(row,new LinearLayout.LayoutParams(-1,-2));}
        line(catalog,"Новые шаблоны и расписания создаются в настройках; здесь меняется только раскладка.",13,MUTED,false);dialog.show();
    }
    String describe(Store.Event e){return switch(e.kind()){
        case "smoke"->"Сигарета";case "coffee"->"Кофе";case "bp"->"Давление "+n(e.a())+"/"+n(e.b())+", пульс "+n(e.c());
        case "pulse"->"Пульс "+n(e.a())+" уд/мин";case "glucose"->"Сахар "+n(e.a())+" ммоль/л";case "weight"->"Вес "+n(e.a())+" кг";case "water"->cleanNote(e.note())+" "+n(e.a())+" мл";case "food"->cleanNote(e.note());case "med"->"Лекарство: "+e.note();case "sleep"->"Сон "+n(e.a())+" ч";case "well"->"Самочувствие "+n(e.a())+"/10";
        case "migraine"->"Мигрень "+n(e.a())+"/10";default->e.kind();};}
    String cleanNote(String s){return s.replaceFirst(" \\[([a-zA-Z0-9_]+)\\]$","");}
    String eventIcon(String kind){for(Actions.Item i:Actions.all(this))if(i.kind().equals(kind))return i.icon();return "•";}
    void journalFilter(){
        LinearLayout l=form();EditText query=field(l,"Поиск по названию или значению",journalQuery,false);
        String[] kinds={"","smoke","coffee","bp","pulse","glucose","weight","water","food","med","sleep","well","migraine"};
        String[] names={"Все события","Сигареты","Кофе","Давление","Пульс","Сахар","Вес","Вода","Питание","Лекарства","Сон","Самочувствие","Мигрень"};
        line(l,"Категория",15,INK,true);Spinner select=new Spinner(this);select.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names));select.setSelection(Math.max(0,Arrays.asList(kinds).indexOf(journalKind)));l.addView(select);
        dialog("Фильтр журнала",l,()->{journalQuery=query.getText().toString().trim();journalKind=kinds[select.getSelectedItemPosition()];journalLimit=100;render();});
    }
    void journal(){
        LinearLayout tools=card("");pair(tools,"⌕ Поиск и фильтр",this::journalFilter,"Сбросить",()->{journalKind="";journalQuery="";journalLimit=100;render();});
        if(!journalKind.isEmpty()||!journalQuery.isEmpty())line(tools,"Фильтр: "+(journalKind.isEmpty()?"Все":eventIcon(journalKind))+" "+journalQuery,13,MUTED,false);
        List<Store.Event> events=store.events(journalKind.isEmpty()?null:"kind=?",journalKind.isEmpty()?null:new String[]{journalKind},journalQuery.isEmpty()?Integer.toString(journalLimit+1):null);
        LocalDate previous=null;LinearLayout c=null;int shown=0;boolean more=false;
        for(Store.Event e:events){
            if(!journalQuery.isEmpty()&&!describe(e).toLowerCase(Locale.ROOT).contains(journalQuery.toLowerCase(Locale.ROOT)))continue;
            if(shown>=journalLimit){more=true;break;}shown++;
            LocalDate d=Day.date(e.time(),boundary(),ZoneId.systemDefault());
            if(!d.equals(previous)){c=card(d.equals(today())?"Сегодня":d.equals(today().minusDays(1))?"Вчера":d.format(DateTimeFormatter.ofPattern("d MMMM yyyy",new Locale("ru","RU"))));previous=d;}
            LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(0,dp(8),0,dp(8));r.setBackground(ripple(SURFACE,12));
            TextView glyph=label(eventIcon(e.kind()),22,INK,false);glyph.setGravity(Gravity.CENTER);glyph.setBackground(bg(tileColor(e.kind()),12));r.addView(glyph,new LinearLayout.LayoutParams(dp(42),dp(42)));
            LinearLayout words=vertical();words.setPadding(dp(10),0,dp(6),0);line(words,describe(e),15,INK,true);if(e.kind().equals("smoke")&&price()>0)line(words,money(price())+" · текущая цена",12,MUTED,false);r.addView(words,new LinearLayout.LayoutParams(0,-2,1));
            r.addView(label(Instant.ofEpochMilli(e.time()).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm")),13,MUTED,false));TextView dots=label("⋮",23,MUTED,false);dots.setPadding(dp(9),0,0,0);r.addView(dots);
            r.setOnClickListener(v->eventMenu(e));r.setFocusable(true);c.addView(r);
        }
        if(shown==0)line(card(""),"Нет записей",16,MUTED,false);
        if(more)action(body,"Показать ещё 100",()->{journalLimit+=100;render();},false);
    }
    void eventMenu(Store.Event e){
        new AlertDialog.Builder(this).setTitle(describe(e)).setItems(new String[]{"Редактировать запись","Удалить"},(d,i)->{if(i==0)editEvent(e);else new AlertDialog.Builder(this).setTitle("Удалить запись?").setMessage(describe(e)+"\n"+time(e.time())).setNegativeButton("Отмена",null).setPositiveButton("Удалить",(di,w)->{store.delete(e.id());Quick.scheduleAll(this);Quick.refresh(this);render();}).show();}).show();
    }
    void editEvent(Store.Event e){
        LinearLayout l=form();ZonedDateTime original=Instant.ofEpochMilli(e.time()).atZone(ZoneId.systemDefault());final LocalDate[] date={original.toLocalDate()};final LocalTime[] clock={original.toLocalTime().withSecond(0).withNano(0)};
        Button day=button(date[0].toString(),()->{},false);day.setOnClickListener(v->new DatePickerDialog(this,(p,y,m,d)->{date[0]=LocalDate.of(y,m+1,d);day.setText(date[0].toString());},date[0].getYear(),date[0].getMonthValue()-1,date[0].getDayOfMonth()).show());line(l,"Дата",15,INK,true);l.addView(day);
        Button tm=button(clock[0].toString(),()->{},false);tm.setOnClickListener(v->new TimePickerDialog(this,(p,h,m)->{clock[0]=LocalTime.of(h,m);tm.setText(clock[0].toString());},clock[0].getHour(),clock[0].getMinute(),true).show());line(l,"Время",15,INK,true);l.addView(tm);
        boolean scheduled=e.kind().equals("med")&&e.a()!=null&&e.b()!=null; if(scheduled){day.setEnabled(false);line(l,"Для отметки по расписанию можно изменить время в пределах исходной даты; перенос на другой день — удалить и внести корректную запись.",13,MUTED,false);}
        String kind=e.kind();String hint=switch(kind){case "bp"->"Верхнее давление";case "pulse"->"Пульс, уд/мин";case "glucose"->"Сахар, ммоль/л";case "weight"->"Вес, кг";case "water"->"Объём, мл";case "sleep"->"Часы сна";case "well","migraine"->"Оценка 1–10";default->"";};
        EditText first=hint.isEmpty()?null:field(l,hint,n(e.a()),true),second=kind.equals("bp")?field(l,"Нижнее давление",n(e.b()),true):null,third=kind.equals("bp")?field(l,"Пульс (необязательно)",e.c()==null?"":n(e.c()),true):null;
        EditText note=kind.equals("med")&&!scheduled?field(l,"Название и фактическая доза",e.note(),false):null;
        dialog("Редактировать запись",l,()->{long t=date[0].atTime(clock[0]).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();if(t>System.currentTimeMillis()){Toast.makeText(this,"Дата не может быть в будущем",Toast.LENGTH_SHORT).show();throw new IllegalArgumentException();}
            Double x=e.a(),y=e.b(),z=e.c();if(first!=null){double min=Arrays.asList("sleep","glucose","weight").contains(kind)?.1:1,max=switch(kind){case "bp"->400;case "pulse"->350;case "glucose"->100;case "weight"->1000;case "water"->10000;case "sleep"->24;default->10;};x=value(first,min,max);}
            if(second!=null){y=value(second,1,400);z=third.getText().toString().trim().isEmpty()?null:value(third,1,350);if(x<y||x!=Math.rint(x)||y!=Math.rint(y)||z!=null&&z!=Math.rint(z))throw new IllegalArgumentException();}
            if(kind.equals("pulse")&&x!=Math.rint(x))throw new IllegalArgumentException();
            String text=note==null?e.note():note.getText().toString().trim();if(note!=null&&text.isEmpty())throw new IllegalArgumentException();
            store.update(e.id(),t,x,y,z,text);Quick.scheduleAll(this);Quick.refresh(this);render();});
    }
    void chart(LinearLayout c,List<Plot.Series> series,boolean bars,Double reference,String unit){
        LinearLayout legend=new LinearLayout(this);legend.setOrientation(LinearLayout.VERTICAL);
        boolean has=series.stream().anyMatch(s->s.points().stream().anyMatch(v->Double.isFinite(v.value())));
        if(!has){line(c,"Нет записей за выбранный период",14,MUTED,false);return;}
        for(Plot.Series s:series)line(legend,"● "+s.name(),13,dark?(s.color()==Plot.GREEN?0xff91d8c6:s.color()==Plot.BLUE?0xff95bcff:s.color()==Plot.PURPLE?0xffd5abff:0xfff9bd78):s.color(),false);
        if(reference!=null)line(legend,(bars?"– – Исходный уровень: ":"– – Отсчёт: ")+n(reference),13,dark?0xfff9bd78:Plot.ORANGE,false);
        c.addView(legend);Plot plot=new Plot(this,series,start(today().minusDays(statsDays-1)),start(today().plusDays(1)),bars,reference,unit);c.addView(plot,new LinearLayout.LayoutParams(-1,dp(210)));
    }
    List<Plot.Point> daily(String kind,String key,boolean sum){
        List<Plot.Point> points=new ArrayList<>();LocalDate since=kind.equals("smoke")?smokeStart():null;
        for(int i=statsDays-1;i>=0;i--){LocalDate d=today().minusDays(i);long from=start(d),to=start(d.plusDays(1));double v=0;
            String sql="SELECT count(*),coalesce(sum(a),0) FROM events WHERE kind=? AND time>=? AND time<?";
            List<String> args=new ArrayList<>(Arrays.asList(kind,Long.toString(from),Long.toString(to)));
            if(key!=null){sql+=" AND substr(note,-length(?))=?";args.add(" ["+key+"]");args.add(" ["+key+"]");}
            try(android.database.Cursor r=store.getReadableDatabase().rawQuery(sql,args.toArray(new String[0]))){r.moveToFirst();v=kind.equals("smoke")?(d.isBefore(since)?Double.NaN:r.getInt(0)):r.getInt(0)==0?Double.NaN:sum?r.getDouble(1):r.getInt(0);}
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
    boolean metric(String key){return statsMetric.equals("all")||statsMetric.equals(key)||(statsMetric.equals("compare")&&comparison.contains(key));}
    void stats(){
        LinearLayout c=card("Статистика");
        LinearLayout periods=new LinearLayout(this);for(int period:new int[]{7,30,90})periods.addView(button(period+" дн.",()->{statsDays=period;render();},statsDays==period),new LinearLayout.LayoutParams(0,-2,1));c.addView(periods);
        List<String> keys=new ArrayList<>(),names=new ArrayList<>();keys.add("all");names.add("Все показатели");keys.add("compare");names.add("Сопоставление показателей");
        for(Actions.Item i:Actions.all(this))if(i.enabled()&&!i.kind().equals("med")){keys.add(i.key());names.add(i.icon()+" "+i.name());}
        if(Actions.available(this,"bp")&&!Actions.available(this,"pulse")){keys.add("pulse");names.add("💓 Пульс");}if(!Meds.all(this).isEmpty()||Actions.available(this,"med")){keys.add("med");names.add("💊 Лекарства");}
        if(!keys.contains(statsMetric))statsMetric="all";
        Spinner filter=new Spinner(this);filter.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names));filter.setSelection(keys.indexOf(statsMetric));c.addView(filter);
        filter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int pos,long id){if(!statsMetric.equals(keys.get(pos))){statsMetric=keys.get(pos);render();}}public void onNothingSelected(AdapterView<?> p){}});
        if(statsMetric.equals("compare")){action(c,"Выбрать показатели",()->compareDialog(keys,names),false);line(c,"Одна шкала дат, отдельные шкалы значений.",13,MUTED,false);if(comparison.isEmpty())return;}
        if(Actions.available(this,"smoke")&&metric("smoke")){
            c=card("🚬 Курение");List<Plot.Point> counts=daily("smoke",null,false);chart(c,Collections.singletonList(new Plot.Series("Записано сигарет",Plot.GREEN,counts)),true,(double)baseline(),"сигарет");
            int total=0,days=0,recorded=0;double saved=0;List<Plot.Point> cumulative=new ArrayList<>();LocalDate since=smokeStart();
            for(int i=0;i<counts.size();i++){Plot.Point point=counts.get(i);if(!Double.isFinite(point.value()))continue;int k=(int)point.value();total+=k;LocalDate day=today().minusDays(statsDays-1-i);
                if(Finance.finished(day,since,today())){days++;recorded+=k;saved+=Finance.difference(baseline(),k,price());cumulative.add(new Plot.Point(point.time(),saved));}}
            line(c,"Записано: "+total+" · "+money(Finance.cost(total,price())),18,INK,true);
            if(days>0){double avg=(double)recorded/days;line(c,"Среднее за завершённые дни: "+String.format(Locale.getDefault(),"%.1f",avg),15,INK,true);
                line(c,"От исходного уровня: "+String.format(Locale.getDefault(),"%+.0f%%",(avg/baseline()-1)*100),14,MUTED,false);}
            line(c,"С начала учёта: нет записей — 0 сигарет.",13,MUTED,false);
            if(!statsMetric.equals("compare")){c=card("Экономическая мотивация");
            if(price()<=0){line(c,"Укажи цену пачки, количество сигарет и исходное потребление.",15,MUTED,false);}
            else{
                line(c,prefs.getString("smoke_brand","").isEmpty()?"Твои сигареты":prefs.getString("smoke_brand",""),15,MUTED,false);
                line(c,"Раньше: "+money(Finance.cost(baseline(),price()))+" в день",17,INK,true);
                line(c,"Расход по журналу: "+money(Finance.cost(total,price())),17,INK,false);
                line(c,"Сегодня: "+money(Finance.cost(count("smoke",today()),price()))+" · день ещё не завершён",13,MUTED,false);
                line(c,days==0?"—":money(Math.abs(saved)),30,saved>=0?ACCENT:dark?0xfff9bd78:Plot.ORANGE,true);line(c,days==0?"Пока нет завершённых дней":saved>=0?"Расчётная экономия за период":"Расчётный перерасход за период",14,MUTED,false);
                line(c,"Завершённых дней: "+days,13,MUTED,false);
                if(!cumulative.isEmpty())chart(c,Collections.singletonList(new Plot.Series("Накопленная экономия",Plot.GREEN,cumulative)),false,0.0,prefs.getString("currency","₽"));
                line(c,"Прогноз при цели "+target()+" сиг./день",15,MUTED,true);
                line(c,money(Finance.projection(baseline(),target(),price(),30))+" / 30 дней",23,ACCENT,true);
                line(c,money(Finance.projection(baseline(),target(),price(),365))+" / год",18,INK,true);
                line(c,"Расчёт по текущей цене. Прогноз ≠ фактическая экономия.",13,MUTED,false);
                if(days>0&&price()>0&&saved>=0)line(c,"Не выкурено: "+Long.toString(Math.round(saved/price()))+" · пачек: "+String.format(Locale.getDefault(),"%.1f",saved/price()/prefs.getInt("pack_size",20)),14,INK,false);
                wishCard(c);
            }
            action(c,"Настроить сигареты и цель",this::smokeSettings,false);}
        }
        for(Actions.Item item:Actions.all(this)){
            if(!item.enabled()||!metric(item.key())||item.kind().equals("smoke")||item.kind().equals("med"))continue;
            c=card(item.icon()+" "+item.name());String kind=item.kind();
            if(kind.equals("bp"))chart(c,Arrays.asList(new Plot.Series("Верхнее",Plot.BLUE,measurements(kind,0)),new Plot.Series("Нижнее",Plot.GREEN,measurements(kind,1))),false,null,"мм рт. ст.");
            else if(Arrays.asList("coffee","water","food","sleep").contains(kind)){boolean sum=kind.equals("water")||kind.equals("sleep");chart(c,Collections.singletonList(new Plot.Series(sum?"Сумма за день":"Количество записей",Plot.GREEN,daily(kind,kind.equals("water")||kind.equals("food")?item.key():null,sum))),true,null,item.unit());}
            else chart(c,Collections.singletonList(new Plot.Series(item.unit(),Plot.BLUE,measurements(kind,0))),false,null,item.unit());
            line(c,"Последнее / сегодня: "+tileValue(item.key()),15,INK,true);
        }
        if((Actions.available(this,"bp")&&!Actions.available(this,"pulse"))&&metric("pulse")){c=card("💓 Пульс");chart(c,Collections.singletonList(new Plot.Series("Уд/мин",Plot.PURPLE,measurements("pulse",0))),false,null,"уд/мин");}
        if((!Meds.all(this).isEmpty()||Actions.available(this,"med"))&&metric("med")){c=card("💊 Приём лекарств");chart(c,Collections.singletonList(new Plot.Series("Записанные приёмы",Plot.PURPLE,daily("med",null,false))),true,null,"приёмов");}
        c=card("Экспорт");action(c,"Экспортировать все события CSV",this::export,false);
    }
    void compareDialog(List<String> keys,List<String> names){List<String> k=new ArrayList<>(keys.subList(2,keys.size()));String[] labels=names.subList(2,names.size()).toArray(new String[0]);boolean[] checked=new boolean[k.size()];for(int i=0;i<k.size();i++)checked[i]=comparison.contains(k.get(i));new AlertDialog.Builder(this).setTitle("Сопоставить показатели").setMultiChoiceItems(labels,checked,(d,i,on)->checked[i]=on).setNegativeButton("Отмена",null).setPositiveButton("Готово",(d,w)->{comparison.clear();for(int i=0;i<k.size();i++)if(checked[i])comparison.add(k.get(i));render();}).show();}
    void wishCard(LinearLayout c){
        line(c,"Копилка желаний",18,INK,true);String name=prefs.getString("wish_name","");double goal=prefs.getFloat("wish_cost",0);
        if(name.isEmpty()||goal<=0){action(c,"+ Добавить цель",this::wishSettings,false);return;}
        LocalDate since=smokeStart(),end=today();long days=Finance.finishedDays(since,end);
        int smoked=days==0?0:store.count("smoke",start(since),start(end));
        double saved=Finance.savings(days,baseline(),smoked,price());
        double progress=Math.max(0,Math.min(1,saved/goal));line(c,name,16,INK,true);line(c,money(Math.max(0,saved))+" из "+money(goal),19,ACCENT,true);
        ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(1000);bar.setProgress((int)Math.round(progress*1000));bar.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));c.addView(bar,new LinearLayout.LayoutParams(-1,dp(14)));
        line(c,String.format(Locale.getDefault(),"%.1f%% · за все завершённые дни",progress*100),13,MUTED,false);action(c,"Изменить цель",this::wishSettings,false);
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
    void menuRow(LinearLayout c,String icon,String title,String desc,Runnable run){
        LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(dp(6),dp(10),dp(6),dp(10));r.setBackground(ripple(SURFACE,14));
        TextView glyph=label(icon,23,ACCENT,false);glyph.setGravity(Gravity.CENTER);r.addView(glyph,new LinearLayout.LayoutParams(dp(42),dp(48)));
        LinearLayout words=vertical();line(words,title,16,INK,true);line(words,desc,13,MUTED,false);r.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        r.addView(label("›",24,MUTED,false));r.setOnClickListener(v->run.run());r.setFocusable(true);c.addView(r);
        View rule=new View(this);rule.setBackgroundColor(SOFT);c.addView(rule,new LinearLayout.LayoutParams(-1,dp(1)));
    }
    void page(String name){settingsPage=name;render();}
    @Override public void onBackPressed(){if(tab==3&&!settingsPage.isEmpty()){settingsPage="";render();}else if(editing){cancelEdit();}else if(tab!=0){tab=0;render();}else super.onBackPressed();}
    void settings(){
        LinearLayout c;
        if(settingsPage.isEmpty()){
            c=card("");
            menuRow(c,"▦","Шаблоны и действия","Что отслеживать",()->page("Шаблоны"));
            menuRow(c,"▤","Главный экран","Расположение и размеры карточек",this::beginEdit);
            menuRow(c,"💊","Лекарства","Расписание и напоминания",()->page("Лекарства"));
            menuRow(c,"₽","Курение и экономия","Цена пачки, цели, копилка",()->page("Курение и экономия"));
            menuRow(c,"♧","Уведомления и виджеты","Быстрые отметки и разрешения",()->page("Уведомления и виджеты"));
            menuRow(c,"◷","Режим дня","Начало суток",()->page("Режим дня"));
            menuRow(c,"◐","Внешний вид","Тема и плотность карточек",()->page("Внешний вид"));
            menuRow(c,"⇅","Данные и резервные копии","Импорт, экспорт CSV",()->page("Данные"));
            menuRow(c,"↻","Обновления","Новая версия iCan",()->page("Обновления"));
            menuRow(c,"ⓘ","О приложении","Open Source · iCan",()->page("О приложении"));return;
        }
        switch(settingsPage){
            case "Режим дня" -> {
        c=card("Граница суток");
        line(c,"Начало суток: "+boundary()+":00",17,INK,false);
        action(c,"Изменить начало суток",()->{LinearLayout l=form();EditText h=field(l,"Час начала суток",Integer.toString(boundary()),true);dialog("Граница суток",l,()->{double hour=value(h,0,23);if(hour!=Math.rint(hour))throw new IllegalArgumentException();prefs.edit().putInt("boundary",(int)hour).apply();Quick.refresh(this);render();});},false);
            }
            case "Курение и экономия" -> {
        c=card("🚬 Курение и экономия");line(c,"Цена сигареты: "+money(price())+" · исходно "+baseline()+"/день",15,INK,false);
        action(c,"Марка, цена пачки, цель",this::smokeSettings,false);
        action(c,"Копилка желаний",this::wishSettings,false);
            }
            case "Шаблоны" -> {
        c=card("Шаблоны и действия");action(c,"Настроить шаблоны",this::templates,false);action(c,"+ Приём пищи / вода",()->customEdit(null),true);

            }
            case "Лекарства" -> {
        c=card("Лекарства");
        CheckBox showMeds=new CheckBox(this);showMeds.setText("Показывать кнопки лекарств");showMeds.setChecked(Actions.medVisible(this));showMeds.setOnCheckedChangeListener((b,v)->{prefs.edit().putBoolean("med_visible",v).apply();Quick.refresh(this);});c.addView(showMeds);
        for(Meds.Med m:Meds.all(this)){LinearLayout row=new LinearLayout(this);CheckBox show=new CheckBox(this);show.setContentDescription("Показывать "+m.name());show.setChecked(prefs.getBoolean("med_show_"+m.id(),true));show.setOnCheckedChangeListener((b,v)->{prefs.edit().putBoolean("med_show_"+m.id(),v).apply();Quick.refresh(this);});row.addView(show);row.addView(button(m.name()+" • "+m.dose()+" • "+m.clock(),()->medEdit(m),false),new LinearLayout.LayoutParams(0,-2,1));c.addView(row);}
        action(c,"+ Лекарство",()->medEdit(null),true);
        line(c,"Скрытие кнопок не отключает напоминания. Повтор до отметки о приёме, в пределах календарного дня. Напоминания могут задерживаться Android.",13,MUTED,false);
            }
            case "Уведомления и виджеты" -> {
        c=card("Разрешения");
        action(c,"Разрешить уведомления",this::permission,false);
        if(android.os.Build.VERSION.SDK_INT>=31&&!getSystemService(AlarmManager.class).canScheduleExactAlarms())action(c,"Разрешить точные напоминания",()->startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,android.net.Uri.parse("package:"+getPackageName()))),false);
        c=card("Быстрые отметки");action(c,"Действия в шторке (до 3)",this::shortcutDialog,false);
        line(c,"В меню виджетов рабочего стола: Сигареты, Сон, Давление и пульс, Лекарство. Для каждого лекарства добавьте отдельный виджет и выберите расписание. Универсальный виджет сохранён. Плитки кофе и сигареты — через редактирование шторки Android.",13,MUTED,false);
            }
            case "Обновления" -> {
        c=card("Обновления");CheckBox auto=new CheckBox(this);auto.setText("Проверять обновления при запуске");auto.setChecked(prefs.getBoolean("auto_update",true));auto.setOnCheckedChangeListener((b,v)->prefs.edit().putBoolean("auto_update",v).apply());c.addView(auto);
        action(c,"Проверить обновления",()->Updater.check(this,true),false);
        if(new File(getCacheDir(),"update.apk").isFile())action(c,"Установить скачанное обновление",()->Updater.install(this),false);
            }
            case "Данные" -> {
        c=card("Приватность");line(c,"Наблюдения остаются на устройстве. Интернет используется только для проверки и загрузки обновлений GitHub. Экспорт CSV не шифруется.",15,INK,false);action(c,"Экспорт CSV",this::export,false);action(c,"Импорт CSV (пустой журнал)",this::importCsv,false);
            }
            case "О приложении" -> {
        c=card("О приложении");line(c,"iCan 0.7.0-alpha01",18,INK,true);line(c,"Дневник наблюдений, не медицинское устройство. Не назначает лечение и не заменяет медицинскую помощь. Не используйте приложение как единственный источник критически важных напоминаний.",14,MUTED,false);
            }
            case "Внешний вид" -> {
                c=card("Тема");
                action(c,"Светлая",()->{prefs.edit().putString("theme","light").apply();recreate();},!dark);
                action(c,"Тёмная",()->{prefs.edit().putString("theme","dark").apply();recreate();},dark);
                CheckBox density=new CheckBox(this);density.setText("Компактные карточки");density.setChecked(compact);density.setOnCheckedChangeListener((b,v)->{prefs.edit().putBoolean("compact",v).apply();compact=v;});c.addView(density);
            }
            default -> {settingsPage="";settings();}
        }
    }
    void wishSettings(){
        LinearLayout l=form();EditText name=field(l,"На что копим",prefs.getString("wish_name",""),false),cost=field(l,"Стоимость, "+prefs.getString("currency","₽"),Float.toString(prefs.getFloat("wish_cost",0)),true);
        line(l,"Копилка использует расчётную экономию за все завершённые дни, а не реальные банковские накопления.",13,MUTED,false);
        dialog("Копилка желаний",l,()->{double v=value(cost,0,100000000);prefs.edit().putString("wish_name",name.getText().toString().trim()).putFloat("wish_cost",(float)v).apply();render();});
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
            long id=old==null?System.currentTimeMillis():old.id();Meds.Med m=new Meds.Med(id,n,q,clock.getHour(),clock.getMinute(),(int)r);if(old!=null)Quick.cancel(this,id);Meds.put(this,m);if(editing&&tab==0)Actions.addHome(this,Long.toString(id));Quick.schedule(this,m);Quick.refresh(this);d.dismiss();render();permission();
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
