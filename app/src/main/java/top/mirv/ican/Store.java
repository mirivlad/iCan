package top.mirv.ican;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import java.util.*;
final class Store extends SQLiteOpenHelper {
    record Event(long id,long time,String kind,Double a,Double b,Double c,String note) {}
    Store(Context ctx) { super(ctx,"ican.db",null,2); }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE events (id INTEGER PRIMARY KEY AUTOINCREMENT, time INTEGER NOT NULL, kind TEXT NOT NULL, a REAL, b REAL, c REAL, note TEXT NOT NULL DEFAULT '')");
        db.execSQL("CREATE INDEX events_time ON events(time)");
        medIndex(db);
    }
    @Override public void onUpgrade(SQLiteDatabase db,int oldVersion,int newVersion) { if(oldVersion==1&&newVersion==2)medIndex(db);else throw new IllegalStateException("Unsupported migration"); }
    static void medIndex(SQLiteDatabase db){db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS unique_med_dose ON events(a,b) WHERE kind='med' AND a IS NOT NULL AND b IS NOT NULL");}
    boolean medTaken(long id,long due){try(Cursor c=getReadableDatabase().rawQuery("SELECT 1 FROM events WHERE kind='med' AND a=? AND b=? LIMIT 1",new String[]{Long.toString(id),Long.toString(due)})){return c.moveToFirst();}}
    boolean markMed(long id,long due,String note){return markMedAt(id,due,note,System.currentTimeMillis());}
    boolean markMedAt(long id,long due,String note,long now){ContentValues v=new ContentValues();v.put("time",now);v.put("kind","med");v.put("a",id);v.put("b",due);v.put("note",note);return getWritableDatabase().insertWithOnConflict("events",null,v,SQLiteDatabase.CONFLICT_IGNORE)!=-1;}
    void importEvents(List<Event> entries){SQLiteDatabase db=getWritableDatabase();db.beginTransaction();try{
        try(Cursor c=db.rawQuery("SELECT count(*) FROM events",null)){c.moveToFirst();if(c.getInt(0)!=0)throw new IllegalStateException("Import requires an empty journal");}
        for(Event e:entries){ContentValues v=new ContentValues();v.put("time",e.time());v.put("kind",e.kind());v.put("a",e.a());v.put("b",e.b());v.put("c",e.c());v.put("note",e.note());db.insertOrThrow("events",null,v);}db.setTransactionSuccessful();
    }finally{db.endTransaction();}}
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
    void update(long id,long time,Double a,Double b,Double c,String note){ContentValues v=new ContentValues();v.put("time",time);v.put("a",a);v.put("b",b);v.put("c",c);v.put("note",note);getWritableDatabase().update("events",v,"id=?",new String[]{Long.toString(id)});}
    void delete(long id){getWritableDatabase().delete("events","id=?",new String[]{Long.toString(id)});}
}
