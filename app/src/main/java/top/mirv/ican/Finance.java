package top.mirv.ican;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
final class Finance {
    static boolean finished(LocalDate day,LocalDate since,LocalDate today){return !day.isBefore(since)&&day.isBefore(today);}
    static long finishedDays(LocalDate since,LocalDate today){return Math.max(0,ChronoUnit.DAYS.between(since,today));}
    static double savings(long days,int baseline,long count,double unit){return ((double)days*baseline-count)*unit;}
    static double unit(double packPrice,int packSize){if(!Double.isFinite(packPrice)||packPrice<0||packSize<1)throw new IllegalArgumentException();return packPrice/packSize;}
    static double cost(int count,double unit){return count*unit;}
    static double difference(int baseline,int count,double unit){return (baseline-count)*unit;}
    static double projection(int baseline,int target,double unit,int days){return difference(baseline,target,unit)*days;}
}
