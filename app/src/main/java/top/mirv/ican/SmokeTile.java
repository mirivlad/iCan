package top.mirv.ican;
import android.service.quicksettings.*;
public final class SmokeTile extends TileService {
    @Override public void onStartListening(){Tile t=getQsTile();if(t!=null){t.setState(Tile.STATE_ACTIVE);t.updateTile();}}
    @Override public void onClick(){super.onClick();Quick.log(this,"smoke",0);}
}
