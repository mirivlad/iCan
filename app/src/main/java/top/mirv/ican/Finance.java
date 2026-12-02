package top.mirv.ican;
final class Finance {
    static double unit(double packPrice,int packSize){if(!Double.isFinite(packPrice)||packPrice<0||packSize<1)throw new IllegalArgumentException();return packPrice/packSize;}
    static double cost(int count,double unit){return count*unit;}
    static double difference(int baseline,int count,double unit){return (baseline-count)*unit;}
    static double projection(int baseline,int target,double unit,int days){return difference(baseline,target,unit)*days;}
}
