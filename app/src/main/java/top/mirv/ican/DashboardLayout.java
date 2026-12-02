package top.mirv.ican;

import android.content.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Native row-packed grid. All gesture changes affect only a draft. */
final class DashboardLayout extends ViewGroup {
    interface Host {View card(String key);String title(String key);void removed(String key);void options(String key);}
    final DashboardDraft model;final Host host;final boolean edit;final ScrollView scroll;
    final Map<String,FrameLayout> tiles=new LinkedHashMap<>();final Map<String,Rect> boxes=new LinkedHashMap<>();
    final int gap,handle;final int ink,control;String dragging,targetKey;int targetRow=-1;boolean joinAfter,joinTarget;final Paint marker=new Paint(Paint.ANTI_ALIAS_FLAG);
    float lastX,lastY,screenX,screenY;boolean edgeRunning;boolean resizing;
    DashboardLayout(Context c,DashboardDraft model,boolean edit,ScrollView scroll,Host host,int ink,int control){
        super(c);this.model=model;this.edit=edit;this.scroll=scroll;this.host=host;this.ink=ink;this.control=control;gap=dp(8);handle=dp(44);
        setClipChildren(false);setClipToPadding(false);for(String k:model.keys)create(k);
    }
    int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    void create(String key){
        FrameLayout frame=new FrameLayout(getContext());frame.setClipChildren(false);
        View card=host.card(key);frame.addView(card,new FrameLayout.LayoutParams(-1,-1));
        if(edit){
            card.setOnClickListener(v->host.options(key));
            card.setOnLongClickListener(v->{beginDrag(key,frame);return true;});
            View remove=new Handle(getContext(),false);remove.setContentDescription("Убрать "+host.title(key)+" с экрана");
            FrameLayout.LayoutParams rp=new FrameLayout.LayoutParams(handle,handle,Gravity.TOP|Gravity.RIGHT);frame.addView(remove,rp);
            remove.setOnClickListener(v->host.removed(key));
            View resize=new Handle(getContext(),true);resize.setContentDescription("Размер "+host.title(key));FrameLayout.LayoutParams sp=new FrameLayout.LayoutParams(handle,handle,Gravity.BOTTOM|Gravity.RIGHT);frame.addView(resize,sp);
            resize.setOnClickListener(v->host.options(key));resize.setOnTouchListener(new OnTouchListener(){
                float x,y;int w,h;boolean moved;boolean right;
                @Override public boolean onTouch(View v,MotionEvent e){switch(e.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:x=e.getRawX();y=e.getRawY();w=model.width(key);h=model.height(key);moved=false;resizing=true;List<String> row=model.rowOf(key);right=row.size()==2&&row.indexOf(key)==1;v.getParent().requestDisallowInterceptTouchEvent(true);return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx=e.getRawX()-x,dy=e.getRawY()-y;
                        if(!moved&&Math.hypot(dx,dy)<dp(8))return true;moved=true;
                        float cell=Math.max(dp(28),getWidth()/6f);
                        int nw=DashboardDraft.snap(w+(right?-dx:dx)/cell),nh=Math.max(0,Math.min(2,h+Math.round(dy/dp(64))));
                        if(model.resize(key,nw,nh)){v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);requestLayout();}return true;
                    case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:
                        resizing=false;v.getParent().requestDisallowInterceptTouchEvent(false);
                        if(e.getActionMasked()==MotionEvent.ACTION_CANCEL){model.resize(key,w,h);requestLayout();}
                        else if(!moved)v.performClick();return true;
                    default:return true;
                }}
            });
        }
        tiles.put(key,frame);addView(frame,new LayoutParams(-2,-2));
    }
    @Override protected void onMeasure(int ws,int hs){
        int width=MeasureSpec.getSize(ws),y=0;boxes.clear();
        for(List<String> row:model.rows()){
            int[] weights=new int[row.size()];for(int i=0;i<weights.length;i++)weights[i]=model.width(row.get(i));
            int[] widths=DashboardDraft.pixels(width,gap,weights);int rowHeight=0,x=0;
            for(int i=0;i<row.size();i++){String k=row.get(i);FrameLayout child=tiles.get(k);
                child.measure(MeasureSpec.makeMeasureSpec(widths[i],MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED));
                rowHeight=Math.max(rowHeight,child.getMeasuredHeight()+model.height(k)*dp(64));}
            for(int i=0;i<row.size();i++){String k=row.get(i);FrameLayout child=tiles.get(k);
                child.measure(MeasureSpec.makeMeasureSpec(widths[i],MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(rowHeight,MeasureSpec.EXACTLY));
                boxes.put(k,new Rect(x,y,x+widths[i],y+rowHeight));x+=widths[i]+gap;}
            y+=rowHeight+gap;
        }
        setMeasuredDimension(resolveSize(width,ws),resolveSize(Math.max(0,y-gap),hs));
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        for(String k:model.keys){View v=tiles.get(k);Rect box=boxes.get(k);if(v==null||box==null)continue;
            int oldX=v.getLeft(),oldY=v.getTop();boolean placed=v.getWidth()>0;
            if(edit&&v instanceof FrameLayout){FrameLayout f=(FrameLayout)v;View h=f.getChildAt(2);
                List<String> row=model.rowOf(k);boolean left=row.size()==2&&row.indexOf(k)==1;
                FrameLayout.LayoutParams hp=(FrameLayout.LayoutParams)h.getLayoutParams();int gravity=Gravity.BOTTOM|(left?Gravity.LEFT:Gravity.RIGHT);
                if(hp.gravity!=gravity){hp.gravity=gravity;h.setLayoutParams(hp);}
                ((Handle)h).left=left;h.invalidate();
            }
            v.layout(box.left,box.top,box.right,box.bottom);
            if(edit&&dragging!=null&&!k.equals(dragging)&&placed&&(oldX!=box.left||oldY!=box.top)){
                v.animate().cancel();v.setTranslationX(oldX-box.left);v.setTranslationY(oldY-box.top);
                v.animate().translationX(0).translationY(0).setDuration(150).start();
            }
        }
    }
    void beginDrag(String key,View v){
        if(!edit||resizing||dragging!=null)return;
        v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        v.startDragAndDrop(ClipData.newPlainText("iCan widget",key),new View.DragShadowBuilder(v),key,0);
    }
    void target(float x,float y){
        if(dragging==null)return;
        String old=targetKey;int oldRow=targetRow;boolean oldJoin=joinTarget,oldAfter=joinAfter;
        targetKey=null;targetRow=-1;joinTarget=false;
        List<List<String>> rows=model.rows();
        for(int i=0;i<rows.size();i++){
            List<String> row=rows.get(i);Rect first=boxes.get(row.get(0));
            if(first==null)continue;
            if(Math.abs(y-first.top)<=gap*.6f){targetRow=i;break;}
            if(i==rows.size()-1&&Math.abs(y-first.bottom)<=gap){targetRow=i+1;break;}
            for(String k:row){Rect r=boxes.get(k);
                if(r.contains((int)x,(int)y)&&!k.equals(dragging)){targetKey=k;
                    // Insertion is explicit: only a narrow strip at a card edge, and only if a row has room.
                    if(row.size()<3&&model.rowOf(dragging)!=model.rowOf(k)&&
                        (x-r.left<dp(14)||r.right-x<dp(14))){joinTarget=true;joinAfter=r.right-x<dp(14);}
                    break;}
            }
            if(targetKey!=null)break;
        }
        if(!Objects.equals(old,targetKey)||oldRow!=targetRow||oldJoin!=joinTarget||oldAfter!=joinAfter){
            if(targetKey!=null||targetRow>=0)performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            invalidate();
        }
    }
    @Override protected void dispatchDraw(Canvas c){
        super.dispatchDraw(c);if(dragging==null)return;
        marker.setColor(ink);marker.setStrokeWidth(dp(3));marker.setStyle(Paint.Style.STROKE);
        if(targetKey!=null){Rect r=boxes.get(targetKey);if(r!=null){
            if(joinTarget){float x=joinAfter?r.right:r.left;c.drawLine(x,r.top+dp(8),x,r.bottom-dp(8),marker);}
            else{c.drawRoundRect(new RectF(r.left+dp(2),r.top+dp(2),r.right-dp(2),r.bottom-dp(2)),dp(18),dp(18),marker);
                marker.setStyle(Paint.Style.FILL);marker.setTextSize(dp(14));marker.setTextAlign(Paint.Align.CENTER);
                c.drawText("↔",r.centerX(),r.centerY(),marker);}
        }}else if(targetRow>=0){List<List<String>> rows=model.rows();int y=targetRow==rows.size()?getHeight()-dp(2):Math.max(dp(2),boxes.get(rows.get(targetRow).get(0)).top-gap/2);c.drawLine(dp(4),y,getWidth()-dp(4),y,marker);}
    }
    final Runnable edge=new Runnable(){@Override public void run(){
        if(!edgeRunning||dragging==null||!isAttachedToWindow())return;
        int[] where=new int[2];scroll.getLocationOnScreen(where);int margin=dp(64);
        int delta=screenY<where[1]+margin?-dp(12):screenY>where[1]+scroll.getHeight()-margin?dp(12):0;
        if(delta!=0){int old=scroll.getScrollY();scroll.scrollBy(0,delta);if(old!=scroll.getScrollY()){getLocationOnScreen(where);target(screenX-where[0],screenY-where[1]);}}
        postDelayed(this,24);
    }};
    @Override public boolean onDragEvent(DragEvent e){
        switch(e.getAction()){
            case DragEvent.ACTION_DRAG_STARTED:
                if(!edit||!(e.getLocalState() instanceof String)||!model.keys.contains(e.getLocalState()))return false;
                dragging=(String)e.getLocalState();targetKey=null;targetRow=-1;joinTarget=false;
                lastX=-10000;lastY=-10000;tiles.get(dragging).setAlpha(.35f);return true;
            case DragEvent.ACTION_DRAG_LOCATION:
                int[] where=new int[2];getLocationOnScreen(where);screenX=where[0]+e.getX();screenY=where[1]+e.getY();
                target(e.getX(),e.getY());if(!edgeRunning){edgeRunning=true;post(edge);}return true;
            case DragEvent.ACTION_DRAG_EXITED:edgeRunning=false;removeCallbacks(edge);targetKey=null;targetRow=-1;invalidate();return true;
            case DragEvent.ACTION_DROP:
                target(e.getX(),e.getY());
                if(dragging!=null){if(targetRow>=0)model.newRow(dragging,targetRow);else if(targetKey!=null){if(joinTarget)model.joinRow(dragging,targetKey,joinAfter);else model.move(dragging,targetKey);}requestLayout();}return true;
            case DragEvent.ACTION_DRAG_ENDED:
                edgeRunning=false;removeCallbacks(edge);
                if(dragging!=null){tiles.get(dragging).setAlpha(1);dragging=null;targetKey=null;targetRow=-1;requestLayout();invalidate();}return true;
            default:return true;
        }
    }
    @Override protected void onDetachedFromWindow(){edgeRunning=false;removeCallbacks(edge);super.onDetachedFromWindow();}
    final class Handle extends View{
        final boolean resize;boolean left;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Handle(Context c,boolean resize){super(c);this.resize=resize;setFocusable(true);setClickable(true);}
        @Override protected void onDraw(Canvas c){super.onDraw(c);p.setColor(control);p.setStyle(Paint.Style.FILL);float x=left?dp(17):getWidth()-dp(17),y=resize?getHeight()-dp(17):dp(17);c.drawCircle(x,y,dp(13),p);p.setColor(ink);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(2));p.setStrokeCap(Paint.Cap.ROUND);
            if(resize){c.drawLine(x-dp(6),y+dp(6),x+dp(6),y+dp(6),p);float side=left?x-dp(6):x+dp(6);c.drawLine(side,y+dp(6),side,y-dp(6),p);}
            else c.drawLine(x-dp(6),y,x+dp(6),y,p);
        }
    }
}
