package top.mirv.ican;
import android.content.*;
import org.json.*;
import java.util.*;
import java.time.*;
final class Meds {
    record Med(long id,String name,String dose,int hour,int minute,int repeat) {
        String clock(){return String.format(Locale.ROOT,"%02d:%02d",hour,minute);}
        long due(LocalDate day){return day.atTime(hour,minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();}
        long today(){return due(LocalDate.now());}
    }
    static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("settings",0);}
    static List<Med> all(Context c){
        List<Med> result=new ArrayList<>();
        try{JSONArray arr=new JSONArray(prefs(c).getString("meds","[]"));
            for(int i=0;i<arr.length();i++){JSONObject o=arr.getJSONObject(i);result.add(new Med(o.getLong("id"),o.getString("name"),o.getString("dose"),o.getInt("hour"),o.getInt("minute"),o.getInt("repeat")));}
        }catch(JSONException e){throw new IllegalStateException(e);}
        return result;
    }
    static Med get(Context c,long id){for(Med m:all(c))if(m.id()==id)return m;return null;}
    static void put(Context c,Med m){List<Med> list=all(c);list.removeIf(x->x.id()==m.id());list.add(m);write(c,list);}
    static void delete(Context c,long id){List<Med> list=all(c);list.removeIf(x->x.id()==id);write(c,list);}
    static void write(Context c,List<Med> list){
        JSONArray arr=new JSONArray();try{for(Med m:list){JSONObject o=new JSONObject();o.put("id",m.id()).put("name",m.name()).put("dose",m.dose()).put("hour",m.hour()).put("minute",m.minute()).put("repeat",m.repeat());arr.put(o);}}catch(JSONException e){throw new IllegalStateException(e);}
        prefs(c).edit().putString("meds",arr.toString()).commit();
    }
    static long dayKey(long due){return Instant.ofEpochMilli(due).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay();}
    static boolean taken(Context c,Med m,long due){try(Store s=new Store(c)){return s.medTaken(m.id(),dayKey(due));}}
    static boolean mark(Context c,Med m,long due){try(Store s=new Store(c)){return s.markMed(m.id(),dayKey(due),m.name()+" — "+m.dose());}}
}
