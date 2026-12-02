package top.mirv.ican;
import java.util.*;
public class DashboardDraftTest {
    static int checks;
    static void check(boolean b){if(!b)throw new AssertionError("check "+checks);checks++;}
    public static void main(String[] args){
        DashboardDraft d=new DashboardDraft(Arrays.asList("a","b","c","d"));
        d.resize("a",2,0);d.resize("b",3,1);d.resize("c",6,2);
        check(d.rows().equals(Arrays.asList(Arrays.asList("a","b"),Arrays.asList("c"),Arrays.asList("d"))));
        check(Arrays.equals(DashboardDraft.pixels(308,8,new int[]{2,3}),new int[]{120,180}));
        check(Arrays.equals(DashboardDraft.pixels(308,8,new int[]{6}),new int[]{308}));
        check(Arrays.stream(DashboardDraft.pixels(313,8,new int[]{2,2,2})).sum()==297);
        check(d.move("a","c")&&d.keys.equals(Arrays.asList("b","c","a","d")));
        check(d.resize("a",4,9)&&d.height("a")==2&&d.width("a")==4);
        check(DashboardDraft.snap(3.9f)==4&&DashboardDraft.snap(5.9f)==6);
        d.remove("b");d.add("b",2,0);check(d.keys.equals(Arrays.asList("c","a","d","b")));
        d.add("b",6,2);check(d.keys.size()==4&&d.width("b")==2);
        check(!d.move("invalid","b")&&!d.resize("invalid",2,0));
        check(d.rows().stream().flatMap(Collection::stream).count()==4);
        System.out.println("Dashboard draft: "+checks+" checks passed");
    }
}
