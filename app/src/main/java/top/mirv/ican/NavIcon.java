package top.mirv.ican;
import android.content.Context;
import android.graphics.*;
import android.view.View;
final class NavIcon extends View {
    private final int type;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    NavIcon(Context c,int type,int color){super(c);this.type=type;p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
    void path(Canvas c,float... xy){Path a=new Path();a.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)a.lineTo(xy[i],xy[i+1]);c.drawPath(a,p);}
    @Override protected void onDraw(Canvas c){super.onDraw(c);c.save();c.scale(getWidth()/24f,getHeight()/24f);
        switch(type){case 0:path(c,3,10,12,3,21,10,21,21,15,21,15,15,9,15,9,21,3,21,3,10);break;
        case 1:for(int y=5;y<=19;y+=7){c.drawCircle(5,y,1,p);c.drawLine(9,y,21,y,p);}break;
        case 2:path(c,3,3,3,21,22,21);c.drawRoundRect(6,12,9,18,1,1,p);c.drawRoundRect(12,8,15,18,1,1,p);c.drawRoundRect(18,4,21,18,1,1,p);break;
        default:c.drawCircle(12,12,7,p);c.drawCircle(12,12,3,p);for(int i=0;i<8;i++){double a=i*Math.PI/4;c.drawLine((float)(12+7*Math.cos(a)),(float)(12+7*Math.sin(a)),(float)(12+10*Math.cos(a)),(float)(12+10*Math.sin(a)),p);}break;}
        c.restore();}
}
