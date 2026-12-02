package top.mirv.ican;
import android.content.*;
import java.util.*;
import org.json.*;
final class Actions {
    record Item(String key,String name,String icon,String kind,double amount,String unit,boolean enabled) {
        boolean input(){return Arrays.asList("bp","pulse","glucose","weight","sleep","well","migraine","med").contains(kind);}
        boolean custom(){return key.startsWith("custom_");}
    }
    static List<Item> defaults(){return Arrays.asList(
      new Item("smoke","Сигарета","🚬","smoke",1,"шт.",true),
      new Item("coffee","Кофе","☕","coffee",1,"круж.",true),
      new Item("bp","Давление и пульс","♥","bp",0,"",true),
      new Item("pulse","Пульс","💓","pulse",0,"уд/мин",false),
      new Item("glucose","Сахар крови","🩸","glucose",0,"ммоль/л",false),
      new Item("weight","Вес","⚖","weight",0,"кг",false),
      new Item("water","Вода","💧","water",250,"мл",false),
      new Item("meal","Основной приём пищи","🍽","food",1,"",false),
      new Item("snack","Перекус","🥪","food",1,"",false),
      new Item("snacks","Снеки","🍪","food",1,"",false),
      new Item("sleep","Сон","🌙","sleep",0,"ч",true),
      new Item("well","Самочувствие","🙂","well",0,"/10",true),
      new Item("migraine","Мигрень","⚡","migraine",0,"/10",true),
      new Item("med","Внеплановое лекарство","💊","med",0,"",true));}
    static List<Item> all(Context c){
        Map<String,Item> map=new LinkedHashMap<>();for(Item i:defaults())map.put(i.key(),i);
        try{JSONArray a=new JSONArray(Meds.prefs(c).getString("actions_v1","[]"));for(int j=0;j<a.length();j++){JSONObject o=a.getJSONObject(j);Item i=new Item(o.getString("key"),o.getString("name"),o.getString("icon"),o.getString("kind"),o.getDouble("amount"),o.getString("unit"),o.getBoolean("enabled"));map.put(i.key(),i);}}catch(JSONException e){throw new IllegalStateException(e);}return new ArrayList<>(map.values());
    }
    static Item get(Context c,String key){for(Item i:all(c))if(i.key().equals(key))return i;return null;}
    static void put(Context c,Item item){List<Item> items=all(c);items.removeIf(i->i.key().equals(item.key()));items.add(item);write(c,items);}
    static void delete(Context c,Item item){List<Item> items=all(c);items.removeIf(i->i.key().equals(item.key()));write(c,items);}
    static void write(Context c,List<Item> items){
        JSONArray a=new JSONArray();try{for(Item i:items)a.put(new JSONObject().put("key",i.key()).put("name",i.name()).put("icon",i.icon()).put("kind",i.kind()).put("amount",i.amount()).put("unit",i.unit()).put("enabled",i.enabled()));}catch(JSONException e){throw new IllegalStateException(e);}
        Meds.prefs(c).edit().putString("actions_v1",a.toString()).commit();
    }
    static boolean medVisible(Context c){return Meds.prefs(c).getBoolean("med_visible",true);}
    static List<String> keys(Context c){
        List<String> result=new ArrayList<>();for(Item i:all(c))if(i.enabled())result.add(i.key());
        if(medVisible(c))for(Meds.Med m:Meds.all(c))if(Meds.prefs(c).getBoolean("med_show_"+m.id(),true))result.add(Long.toString(m.id()));return result;
    }
    static boolean available(Context c,String key){return keys(c).contains(key);}
    static List<String> order(Context c){
        List<String> available=keys(c),result=new ArrayList<>();
        for(String k:Meds.prefs(c).getString("action_order","").split(","))if(available.contains(k)&&!result.contains(k))result.add(k);
        for(String k:available)if(!result.contains(k))result.add(k);return result;
    }
    static void move(Context c,String from,String to){List<String> order=order(c);int a=order.indexOf(from),b=order.indexOf(to);if(a<0||b<0||a==b)return;order.remove(a);order.add(b,from);Meds.prefs(c).edit().putString("action_order",String.join(",",order)).apply();}
    // Six layout units allow thirds, halves and full width. Preserve old widths.
    static int span(Context c,String key){int old=Meds.prefs(c).getInt("span_"+key,key.equals("bp")?2:1);int v=Meds.prefs(c).getInt("width6_"+key,old==2?6:3);return v==2||v==3||v==4||v==6?v:3;}
    static void setSpan(Context c,String key,int width){if(width!=2&&width!=3&&width!=4&&width!=6)throw new IllegalArgumentException("Invalid width");Meds.prefs(c).edit().putInt("width6_"+key,width).apply();}
    static boolean homeVisible(Context c,String key){return !Meds.prefs(c).getBoolean("home_hidden_"+key,false);}
    static List<String> homeOrder(Context c){List<String> result=order(c);result.removeIf(k->!homeVisible(c,k));return result;}
    static void hideHome(Context c,String key){Meds.prefs(c).edit().putBoolean("home_hidden_"+key,true).apply();}
    static void addHome(Context c,String key){
        Item i=get(c,key);
        if(i!=null&&!i.enabled())put(c,new Item(i.key(),i.name(),i.icon(),i.kind(),i.amount(),i.unit(),true));
        else if(i==null){
            Meds.Med med;try{med=Meds.get(c,Long.parseLong(key));}catch(NumberFormatException e){return;}if(med==null)return;
            android.content.SharedPreferences.Editor edit=Meds.prefs(c).edit();
            if(!medVisible(c)){for(Meds.Med m:Meds.all(c))edit.putBoolean("med_show_"+m.id(),false);edit.putBoolean("med_visible",true);}
            edit.putBoolean("med_show_"+med.id(),true).apply();
        }
        Meds.prefs(c).edit().remove("home_hidden_"+key).apply();
    }
    static boolean log(Context c,Item item){if(!item.enabled()||item.input())return false;
        try(Store s=new Store(c)){
            if(item.kind().equals("food")||item.kind().equals("water"))s.add(item.kind(),item.amount(),null,null,item.name()+" ["+item.key()+"]");
            else s.add(item.kind(),null,null,null,"");
        }return true;
    }
    static String title(Context c,String key){Item i=get(c,key);if(i!=null)return i.name();try{Meds.Med m=Meds.get(c,Long.parseLong(key));return m==null?"Недоступно":m.name();}catch(NumberFormatException e){return "Недоступно";}}
    static String icon(Context c,String key){Item i=get(c,key);return i==null?"💊":i.icon();}
}
