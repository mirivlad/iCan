package top.mirv.ican;
import java.util.*;
public class DashboardDraftTest {
    static int checks;
    static void check(boolean b){if(!b)throw new AssertionError("check "+checks);checks++;}
    public static void main(String[] args){
        DashboardDraft d=new DashboardDraft(Arrays.asList("a","b","c","d","e","f","g"));
        d.resize("a",2,0);d.resize("b",4,1);d.resize("c",6,2);
        d.resize("d",2,0);d.resize("e",2,0);d.resize("f",2,0);d.resize("g",6,0);
        check(d.encode().equals("a,b;c;d,e,f;g"));
        check(d.move("b","a")&&d.encode().equals("b,a;c;d,e,f;g"));
        check(d.width("b")==2&&d.width("a")==4&&d.height("a")==1);
        check(d.move("a","f")&&d.encode().equals("b,f;c;d,e,a;g"));
        check(d.width("f")==4&&d.width("a")==2&&d.height("f")==1);
        check(d.resize("f",6,2)==true&&d.width("f")==4&&d.width("b")==2);
        check(d.resize("f",2,2)&&d.width("b")==4&&d.width("f")==2);
        check(!d.resize("e",4,0)&&d.encode().equals("b,f;c;d,e,a;g"));
        check(d.newRow("e",2)&&d.encode().equals("b,f;c;e;d,a;g"));
        check(d.joinRow("e","a",false)&&d.encode().equals("b,f;c;d,e,a;g"));
        check(!d.joinRow("c","a",true));
        d.remove("f");check(d.encode().equals("b;c;d,e,a;g")&&d.width("b")==6);
        d.add("f",2,0);check(d.encode().equals("b;c;d,e,a;g;f"));
        String saved=d.encode();
        DashboardDraft copy=new DashboardDraft(d.keys);for(String k:d.keys)copy.resize(k,d.width(k),d.height(k));copy.restore(saved);
        check(copy.encode().equals(saved));check(copy.width("b")==6&&copy.width("a")==2);
        check(!copy.move("missing","b"));check(!copy.move("b","b"));
        check(Arrays.equals(DashboardDraft.pixels(308,8,new int[]{2,4}),new int[]{100,200}));
        check(Arrays.stream(DashboardDraft.pixels(313,8,new int[]{2,2,2})).sum()==297);
        check(copy.rows().stream().flatMap(Collection::stream).count()==7);
        System.out.println("Dashboard draft: "+checks+" checks passed");
    }
}
