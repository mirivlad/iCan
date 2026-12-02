package top.mirv.ican;

import java.util.*;

/** A transaction over home-screen preferences. No I/O while editing. */
final class DashboardDraft {
    static final int[] WIDTHS={2,3,4,6};
    final List<String> keys=new ArrayList<>();
    final Map<String,Integer> widths=new LinkedHashMap<>(), heights=new LinkedHashMap<>();
    DashboardDraft(List<String> order){keys.addAll(order);}
    int width(String key){return widths.getOrDefault(key,3);}
    int height(String key){return heights.getOrDefault(key,0);}
    static int snap(float value){int best=WIDTHS[0];for(int w:WIDTHS)if(Math.abs(w-value)<Math.abs(best-value))best=w;return best;}
    boolean resize(String key,int width,int height){if(!keys.contains(key))return false;
        int w=snap(width),h=Math.max(0,Math.min(2,height));boolean changed=w!=width(key)||h!=height(key);
        widths.put(key,w);heights.put(key,h);return changed;}
    void add(String key,int width,int height){if(!keys.contains(key)){keys.add(key);resize(key,width,height);}}
    void remove(String key){keys.remove(key);}
    boolean move(String from,String to){int a=keys.indexOf(from),b=keys.indexOf(to);if(a<0||b<0||a==b)return false;keys.remove(a);keys.add(b,from);return true;}
    List<List<String>> rows(){List<List<String>> result=new ArrayList<>();List<String> row=null;int used=0;
        for(String k:keys){int w=width(k);if(row==null||used+w>6){row=new ArrayList<>();result.add(row);used=0;}row.add(k);used+=w;}return result;}
    static int[] pixels(int width,int gap,int[] weights){int total=0;for(int w:weights)total+=w;int inner=Math.max(0,width-gap*Math.max(0,weights.length-1));int[] result=new int[weights.length];int cumulative=0,previous=0;
        for(int i=0;i<weights.length;i++){cumulative+=weights[i];int next=(int)((long)inner*cumulative/total);result[i]=next-previous;previous=next;}return result;}
}
