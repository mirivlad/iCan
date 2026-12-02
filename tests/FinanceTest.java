package top.mirv.ican;
import java.time.LocalDate;
public class FinanceTest {
    static void eq(double a,double b){if(Math.abs(a-b)>0.000001)throw new AssertionError(a+" != "+b);}
    public static void main(String[] args){
        eq(Finance.unit(220,20),11);eq(Finance.unit(300,25),12);eq(Finance.cost(40,11),440);
        eq(Finance.difference(40,20,11),220);eq(Finance.projection(40,20,11,30),6600);
        eq(Finance.projection(40,0,11,365),160600);eq(Finance.difference(20,25,11),-55);
        boolean invalid=false;try{Finance.unit(220,0);}catch(IllegalArgumentException e){invalid=true;}if(!invalid)throw new AssertionError();
        LocalDate first=LocalDate.of(2026,12,1),today=first.plusDays(3);
        eq(Finance.finishedDays(first,today),3);eq(Finance.finishedDays(today,today),0);
        eq(Finance.savings(3,40,20,11),1100);eq(Finance.savings(1,40,0,11),440);
        eq(Finance.savings(0,40,0,11),0);
        if(Finance.finished(first.minusDays(1),first,today)||Finance.finished(today,first,today)||!Finance.finished(first,first,today))throw new AssertionError("Finished dates");
        System.out.println("Finance: 16 checks passed");
    }
}
