package top.mirv.ican;

import java.util.*;

/** Explicit rows; swapping widgets exchanges slots, not the surrounding layout. */
final class DashboardDraft {
    static final int[] WIDTHS={2,3,4,6};
    final List<String> keys=new ArrayList<>();
    final Map<String,Integer> widths=new LinkedHashMap<>(), heights=new LinkedHashMap<>();
    private final List<List<String>> layout=new ArrayList<>();
    private boolean initialized;
    DashboardDraft(List<String> order){keys.addAll(order);}
    int width(String key){return widths.getOrDefault(key,3);}
    int height(String key){return heights.getOrDefault(key,0);}
    static int snap(float value){int best=WIDTHS[0];for(int w:WIDTHS)if(Math.abs(w-value)<Math.abs(best-value))best=w;return best;}
    void initialize(){
        if(initialized)return;initialized=true;
        List<String> row=null;int used=0;
        for(String k:keys){int w=width(k);if(row==null||used+w>6){row=new ArrayList<>();layout.add(row);used=0;}row.add(k);used+=w;}
        for(List<String> r:layout)normalize(r);
    }
    void normalize(List<String> r){
        if(r.size()==1){widths.put(r.get(0),6);return;}
        if(r.size()==3){for(String k:r)widths.put(k,2);return;}
        if(r.size()==2){int a=width(r.get(0)),b=width(r.get(1));int w=a==b?3:a<b?2:4;widths.put(r.get(0),w);widths.put(r.get(1),6-w);}
    }
    List<String> rowOf(String key){initialize();for(List<String> r:layout)if(r.contains(key))return r;return null;}
    void sync(){keys.clear();for(List<String> r:layout)keys.addAll(r);}
    String encode(){initialize();List<String> rows=new ArrayList<>();for(List<String> r:layout)rows.add(String.join(",",r));return String.join(";",rows);}
    void restore(String encoded){
        if(encoded==null||encoded.isEmpty()){initialize();return;}
        List<String> remaining=new ArrayList<>(keys);layout.clear();initialized=true;
        for(String line:encoded.split(";")){List<String> row=new ArrayList<>();for(String k:line.split(","))if(remaining.remove(k)){row.add(k);if(row.size()==3){normalize(row);layout.add(row);row=new ArrayList<>();}}if(!row.isEmpty()){normalize(row);layout.add(row);}}
        for(String k:remaining){List<String> r=new ArrayList<>();r.add(k);layout.add(r);normalize(r);}sync();
    }
    boolean resize(String key,int requested,int h){
        if(!keys.contains(key))return false;
        int w=snap(requested);h=Math.max(0,Math.min(2,h));
        if(!initialized){boolean change=w!=width(key)||h!=height(key);widths.put(key,w);heights.put(key,h);return change;}
        List<String> r=rowOf(key);int oldW=width(key),oldH=height(key);
        if(r.size()==2){w=Math.max(2,Math.min(4,w));widths.put(key,w);widths.put(r.get(1-r.indexOf(key)),6-w);}
        // A three-card row cannot expand horizontally without an explicit row move.
        heights.put(key,h);return oldW!=width(key)||oldH!=h;
    }
    boolean newRow(String key,int index){
        List<String> source=rowOf(key);if(source==null)return false;
        int old=layout.indexOf(source);index=Math.max(0,Math.min(layout.size(),index));
        if(source.size()==1&&(index==old||index==old+1))return false;
        source.remove(key);if(source.isEmpty()){layout.remove(source);if(index>old)index--;}else normalize(source);
        List<String> row=new ArrayList<>();row.add(key);layout.add(index,row);normalize(row);sync();return true;
    }
    boolean joinRow(String key,String target,boolean after){
        List<String> source=rowOf(key),dest=rowOf(target);if(source==null||dest==null||source==dest||dest.size()>=3)return false;
        source.remove(key);if(source.isEmpty())layout.remove(source);else normalize(source);
        dest.add(dest.indexOf(target)+(after?1:0),key);normalize(dest);sync();return true;
    }
    void add(String key,int width,int height){
        if(keys.contains(key))return;initialize();
        List<String> r=new ArrayList<>();r.add(key);layout.add(r);widths.put(key,6);heights.put(key,Math.max(0,Math.min(2,height)));sync();
    }
    void remove(String key){List<String> r=rowOf(key);if(r==null)return;r.remove(key);if(r.isEmpty())layout.remove(r);else normalize(r);sync();}
    boolean move(String from,String to){
        if(from.equals(to))return false;
        List<String> a=rowOf(from),b=rowOf(to);if(a==null||b==null)return false;
        int ai=a.indexOf(from),bi=b.indexOf(to),w=width(from),h=height(from);
        widths.put(from,width(to));heights.put(from,height(to));widths.put(to,w);heights.put(to,h);
        a.set(ai,to);b.set(bi,from);sync();return true;
    }
    List<List<String>> rows(){initialize();List<List<String>> copy=new ArrayList<>();for(List<String> r:layout)copy.add(new ArrayList<>(r));return copy;}
    static int[] pixels(int width,int gap,int[] weights){int total=0;for(int w:weights)total+=w;int inner=Math.max(0,width-gap*Math.max(0,weights.length-1));int[] result=new int[weights.length];int cumulative=0,previous=0;
        for(int i=0;i<weights.length;i++){cumulative+=weights[i];int next=(int)((long)inner*cumulative/total);result[i]=next-previous;previous=next;}return result;}
}
