package top.mirv.ican;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

/** Fill the available width proportionally, then equalize the measured tile heights.
 *  Never measure wrap-content rows using match-parent tile heights. */
final class DashboardRow extends LinearLayout {
    DashboardRow(Context context) {
        super(context);
        setOrientation(HORIZONTAL);
        setBaselineAligned(false);
    }
    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        super.onMeasure(widthSpec, heightSpec);
        int height = 0;
        for (int i=0; i<getChildCount(); i++) {
            View child = getChildAt(i);
            if (child.getVisibility()==GONE) continue;
            LayoutParams p=(LayoutParams)child.getLayoutParams();
            height=Math.max(height, child.getMeasuredHeight()+p.topMargin+p.bottomMargin);
        }
        for (int i=0; i<getChildCount(); i++) {
            View child=getChildAt(i);
            if (child.getVisibility()==GONE) continue;
            LayoutParams p=(LayoutParams)child.getLayoutParams();
            child.measure(MeasureSpec.makeMeasureSpec(child.getMeasuredWidth(),MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(Math.max(0,height-p.topMargin-p.bottomMargin),MeasureSpec.EXACTLY));
        }
        setMeasuredDimension(getMeasuredWidthAndState(),resolveSizeAndState(height+getPaddingTop()+getPaddingBottom(),heightSpec,0));
    }
}
