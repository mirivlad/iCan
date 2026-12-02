package top.mirv.ican;
import android.service.quicksettings.*;
import android.os.Build;
public final class SmokeTile extends TileService {
    void show(boolean clicked,boolean saved){
        Tile t=getQsTile();if(t==null)return;
        boolean available=Actions.available(this,"smoke");
        t.setState(available?Tile.STATE_ACTIVE:Tile.STATE_UNAVAILABLE);
        t.setLabel("Сигареты: "+Quick.todayCount(this,"smoke"));
        if(Build.VERSION.SDK_INT>=29)t.setSubtitle(!available?"Шаблон отключён":clicked?(saved?"✓ Записано":"Не записано"):"Нажми +1");
        t.setContentDescription("Сигареты: "+Quick.todayCount(this,"smoke")+(clicked&&saved?", записано":""));t.updateTile();
    }
    @Override public void onStartListening(){super.onStartListening();show(false,false);}
    @Override public void onClick(){super.onClick();if(Actions.available(this,"smoke"))show(true,Quick.log(this,"smoke",0));else show(false,false);}
}
