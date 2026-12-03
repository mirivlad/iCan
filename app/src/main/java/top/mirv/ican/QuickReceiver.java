package top.mirv.ican;
import android.content.*;
public final class QuickReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){
        if(Quick.LOG.equals(i.getAction()))Quick.log(c,i.getStringExtra("key")==null?"":i.getStringExtra("key"),i.getLongExtra("due",0));
        else if(Quick.ALARM.equals(i.getAction()))Quick.onAlarm(c,i.getLongExtra("id",-1));
        else if(HomeWidgets.ROLLOVER.equals(i.getAction())){Quick.reconcileAll(c);Widget.refresh(c);Quick.shortcuts(c);}
        else Quick.scheduleAll(c);
    }
}
