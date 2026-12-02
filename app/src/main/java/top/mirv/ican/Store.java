package top.mirv.ican;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import java.util.*;
final class Store extends SQLiteOpenHelper {
    record Event(long id,long time,String kind,Double a,Double b,Double c,String note) {}
    Store(Context ctx) { super(ctx,"ican.db",null,1); }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE events (id INTEGER PRIMARY KEY AUTOINCREMENT, time INTEGER NOT NULL, kind TEXT NOT NULL, a REAL, b REAL, c REAL, note TEXT NOT NULL DEFAULT '')");
        db.execSQL("CREATE INDEX events_time ON events(time)");
    }
    @Override public void onUpgrade(SQLiteDatabase db,int oldVersion,int newVersion) { throw new IllegalStateException("Unsupported migration"); }
    void add(String kind,Double a,Double b,Double c,String note) {
        ContentValues v=new ContentValues();
        v.put("time",System.currentTimeMillis()); v.put("kind",kind); v.put("a",a); v.put("b",b); v.put("c",c); v.put("note",note);
        getWritableDatabase().insertOrThrow("events",null,v);
    }
    int count(String kind,long from,long until) {
        try(Cursor c=getReadableDatabase().rawQuery("SELECT count(*) FROM events WHERE kind=? AND time>=? AND time<?",new String[]{kind,Long.toString(from),Long.toString(until)})) { c.moveToFirst(); return c.getInt(0); }
    }
    List<Event> events(String where,String[] args,String limit) {
        List<Event> result=new ArrayList<>();
        try(Cursor c=getReadableDatabase().query("events",null,where,args,null,null,"time DESC,id DESC",limit)) {
            while(c.moveToNext()) result.add(new Event(c.getLong(0),c.getLong(1),c.getString(2),num(c,3),num(c,4),num(c,5),c.getString(6)));
        }
        return result;
    }
    private static Double num(Cursor c,int i){return c.isNull(i)?null:c.getDouble(i);}
    void delete(long id){getWritableDatabase().delete("events","id=?",new String[]{Long.toString(id)});}
}
