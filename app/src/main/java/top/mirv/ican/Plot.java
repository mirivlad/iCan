package top.mirv.ican;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.view.MotionEvent;
import android.widget.Toast;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
final class Plot extends View {
    record Point(long time,double value){}
    record Series(String name,int color,List<Point> points){}
    static final int GREEN=0xff176c62, BLUE=0xff3469b0, ORANGE=0xffbc681e, PURPLE=0xff8456ab;
    private final List<Series> series;private final long from,to;private final boolean bars;private final Double reference;private final String unit; private final boolean dark; private final int boundary; private long selected=Long.MIN_VALUE;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    Plot(Context c,List<Series> series,long from,long to,boolean bars,Double reference,String unit){super(c);this.series=series;this.from=from;this.to=Math.max(from+1,to);this.bars=bars;this.reference=reference;this.unit=unit;this.dark=Meds.prefs(c).getString("theme","light").equals("dark");this.boundary=Meds.prefs(c).getInt("boundary",5);setClickable(true);
        setContentDescription("График "+unit+". "+series.stream().map(s->s.name()+": "+s.points().size()+" точек").reduce("",(a,b)->a+" "+b));}
    int muted(){return dark?0xffadbfbb:0xff516965;}
    int grid(){return dark?0xff40504c:0xffe1e9e7;}
    int vivid(int color){if(!dark)return color;return color==GREEN?0xff91d8c6:color==BLUE?0xff95bcff:color==ORANGE?0xfff9bd78:color==PURPLE?0xffd5abff:color;}
    boolean countUnit(){return bars&&!Arrays.asList("мл","ч").contains(unit);}
    float dp(float v){return v*getResources().getDisplayMetrics().density;}
    void color(int c){p.setColor(c);p.setStyle(Paint.Style.FILL);}
    String num(double x){return String.format(Locale.getDefault(),Math.abs(x-Math.rint(x))<0.00001?"%.0f":"%.1f",x);}
    float x(long time,float l,float r){return l+(r-l)*(float)((double)(time-from)/(to-from));}
    float y(double v,double min,double max,float t,float b){return b-(b-t)*(float)((v-min)/(max-min));}
    @Override protected void onDraw(Canvas c){super.onDraw(c);
        float l=dp(49),r=getWidth()-dp(12),t=dp(17),b=getHeight()-dp(30);if(r<=l||b<=t)return;
        double min=bars?0:Double.POSITIVE_INFINITY,max=bars?0:Double.NEGATIVE_INFINITY;int count=0;
        for(Series s:series)for(Point v:s.points()){if(!Double.isFinite(v.value()))continue;min=Math.min(min,v.value());max=Math.max(max,v.value());count++;}
        if(count==0){color(muted());p.setTextAlign(Paint.Align.LEFT);p.setTextSize(dp(14));c.drawText("Нет данных за период",l,t+dp(24),p);return;}
        if(reference!=null){min=Math.min(min,reference);max=Math.max(max,reference);}
        if(max==min){double pad=Math.max(1,Math.abs(max)*.1);max+=pad;if(!bars)min-=pad;}
        else{double pad=(max-min)*.09;max+=pad;if(!bars)min-=pad;}
        if(bars&&min>=0)min=0;
        if(countUnit()){max=Math.max(4,Math.ceil(max/4.0)*4);min=0;}
        p.setTextSize(dp(10));p.setTextAlign(Paint.Align.RIGHT);
        for(int i=0;i<=4;i++){double v=min+(max-min)*i/4;float yy=y(v,min,max,t,b);color(grid());p.setStrokeWidth(dp(1));c.drawLine(l,yy,r,yy,p);color(muted());c.drawText(num(v),l-dp(5),yy+dp(3),p);}
        if(reference!=null){float yy=y(reference,min,max,t,b);color(vivid(ORANGE));p.setStrokeWidth(dp(1.3f));p.setPathEffect(new DashPathEffect(new float[]{dp(5),dp(4)},0));c.drawLine(l,yy,r,yy,p);p.setPathEffect(null);}
        c.save();c.clipRect(l,t,r,b+dp(1));
        for(Series s:series){
            color(vivid(s.color()));if(bars){float width=Math.max(dp(2),Math.min(dp(30),(r-l)/Math.max(1,s.points().size())*.68f));
                for(Point v:s.points()){if(!Double.isFinite(v.value()))continue;float xx=x(v.time(),l,r),yy=y(v.value(),min,max,t,b),zero=y(0,min,max,t,b);if(v.value()==0)c.drawCircle(xx,zero,dp(2.5f),p);else c.drawRoundRect(xx-width/2,Math.min(yy,zero),xx+width/2,Math.max(yy,zero),dp(3),dp(3),p);}
            }else{Point prev=null;p.setStrokeWidth(dp(2));p.setStrokeCap(Paint.Cap.ROUND);for(Point v:s.points()){if(!Double.isFinite(v.value())){prev=null;continue;}float xx=x(v.time(),l,r),yy=y(v.value(),min,max,t,b);if(prev!=null)c.drawLine(x(prev.time(),l,r),y(prev.value(),min,max,t,b),xx,yy,p);c.drawCircle(xx,yy,dp(2.8f),p);prev=v;}}
        }
        if(selected!=Long.MIN_VALUE){float xx=x(selected,l,r);color(muted());p.setStrokeWidth(dp(1));c.drawLine(xx,t,xx,b,p);}
        c.restore();
        p.setTextAlign(Paint.Align.CENTER);color(muted());p.setTextSize(dp(10));DateTimeFormatter fmt=DateTimeFormatter.ofPattern("dd.MM");
        for(int i=0;i<4;i++){long v=from+(to-from-1)*i/3;float xx=x(v,l,r);String text=Day.date(v,boundary,ZoneId.systemDefault()).format(fmt);p.setTextAlign(i==0?Paint.Align.LEFT:i==3?Paint.Align.RIGHT:Paint.Align.CENTER);c.drawText(text,xx,b+dp(17),p);}p.setTextAlign(Paint.Align.LEFT);
    }
    @Override public boolean performClick(){super.performClick();return true;}
    @Override public boolean onTouchEvent(MotionEvent e){
        if(e.getAction()==MotionEvent.ACTION_UP){performClick();float left=dp(49),right=getWidth()-dp(12);if(right<=left)return true;long wanted=from+(long)((to-from)*Math.max(0,Math.min(1,(e.getX()-left)/(right-left))));
            Point best=null;Series owner=null;for(Series s:series)for(Point v:s.points())if(Double.isFinite(v.value())&&(best==null||Math.abs(v.time()-wanted)<Math.abs(best.time()-wanted))){best=v;owner=s;}
            if(best!=null){selected=best.time();invalidate();String date=bars?Day.date(best.time(),boundary,ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd.MM")):Instant.ofEpochMilli(best.time()).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd.MM HH:mm"));StringBuilder msg=new StringBuilder(date);
                for(Series s:series){Point near=null;for(Point v:s.points())if(Double.isFinite(v.value())&&(near==null||Math.abs(v.time()-selected)<Math.abs(near.time()-selected)))near=v;if(near!=null&&near.time()==selected)msg.append(" · ").append(s.name()).append(": ").append(num(near.value()));}
                Toast.makeText(getContext(),msg.toString(),Toast.LENGTH_SHORT).show();}
            return true;
        }return true;
    }
}
