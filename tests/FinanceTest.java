package top.mirv.ican;
public class FinanceTest {
    static void eq(double a,double b){if(Math.abs(a-b)>0.000001)throw new AssertionError(a+" != "+b);}
    public static void main(String[] args){
        eq(Finance.unit(220,20),11);eq(Finance.unit(300,25),12);eq(Finance.cost(40,11),440);
        eq(Finance.difference(40,20,11),220);eq(Finance.projection(40,20,11,30),6600);
        eq(Finance.projection(40,0,11,365),160600);eq(Finance.difference(20,25,11),-55);
        boolean invalid=false;try{Finance.unit(220,0);}catch(IllegalArgumentException e){invalid=true;}if(!invalid)throw new AssertionError();
        System.out.println("Finance: 8 checks passed");
    }
}
