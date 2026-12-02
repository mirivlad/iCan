package top.mirv.ican;
import android.service.quicksettings.*;
import android.os.Build;
public final class CoffeeTile extends TileService {
    void show(boolean clicked,boolean saved){
        Tile t=getQsTile();if(t==null)return;
        boolean available=Actions.available(this,"coffee");
        t.setState(available?Tile.STATE_ACTIVE:Tile.STATE_UNAVAILABLE);
        t.setLabel("Кофе: "+Quick.todayCount(this,"coffee"));
        if(Build.VERSION.SDK_INT>=29)t.setSubtitle(!available?"Шаблон отключён":clicked?(saved?"✓ Записано":"Не записано"):"Нажми +1");
        t.setContentDescription("Кофе: "+Quick.todayCount(this,"coffee")+(clicked&&saved?", записано":""));t.updateTile();
    }
    @Override public void onStartListening(){super.onStartListening();show(false,false);}
    @Override public void onClick(){super.onClick();if(Actions.available(this,"coffee"))show(true,Quick.log(this,"coffee",0));else show(false,false);}
}
