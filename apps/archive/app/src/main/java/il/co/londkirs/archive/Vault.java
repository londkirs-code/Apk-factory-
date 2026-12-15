package il.co.londkirs.archive;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.*;
import java.io.*;
import java.util.*;

final class Vault extends SQLiteOpenHelper {
    Vault(Context context){this(context,null);}
    Vault(Context context,String database){super(context,database,null,1);}
    public void onConfigure(SQLiteDatabase db){try(Cursor c=db.rawQuery("PRAGMA temp_store=MEMORY",null)){c.moveToFirst();}}
    public void onUpgrade(SQLiteDatabase db,int from,int to){}
    public void onCreate(SQLiteDatabase db){
        db.execSQL("CREATE TABLE msg(_id INTEGER PRIMARY KEY,k TEXT,addr TEXT,n TEXT,t INTEGER,kind INTEGER,body TEXT)");
        db.execSQL("CREATE INDEX timeline ON msg(k,t,_id)");
        db.execSQL("CREATE TABLE person(_id INTEGER PRIMARY KEY,n TEXT,tel TEXT,mail TEXT,org TEXT,keys TEXT)");
        db.execSQL("CREATE TABLE phone(k TEXT,n TEXT)");
        db.execSQL("CREATE INDEX numbers ON phone(k)");
        db.execSQL("CREATE TABLE thread(k TEXT PRIMARY KEY,addr TEXT,title TEXT,lastid INTEGER,total INTEGER)");
    }
    void rebuild(SQLiteDatabase db){
        db.execSQL("DELETE FROM thread");
        db.execSQL("INSERT INTO thread SELECT a.k,m.addr,coalesce(p.n,(SELECT n FROM msg WHERE k=a.k AND n<>'' ORDER BY t DESC,_id DESC LIMIT 1),m.addr),m._id,a.total "+
            "FROM (SELECT k,count(*) total FROM msg GROUP BY k) a JOIN msg m ON m._id=(SELECT _id FROM msg WHERE k=a.k ORDER BY t DESC,_id DESC LIMIT 1) "+
            "LEFT JOIN (SELECT k,min(n) n FROM phone WHERE n<>'' GROUP BY k HAVING count(DISTINCT n)=1) p ON p.k=a.k");
    }
    String load(InputStream in,boolean cards,java.util.function.IntConsumer progress)throws Exception{
        return load(in,cards,progress,null,null);
    }
    String load(InputStream in,boolean cards,java.util.function.IntConsumer progress,ImportSource rescue,ImportSource.Seek seek)throws Exception{
        SQLiteDatabase db=getWritableDatabase();
        db.beginTransaction();
        try(SQLiteStatement sms=db.compileStatement("INSERT INTO msg(k,addr,n,t,kind,body) VALUES(?,?,?,?,?,?)")){
            if(cards){db.execSQL("DELETE FROM person");db.execSQL("DELETE FROM phone");}
            else db.execSQL("DELETE FROM msg");
            ReaderCore.Sink sink=new ReaderCore.Sink(){
                int rows;
                void step(){progress.accept(++rows);}
                public void sms(String k,String addr,String n,long t,int kind,String body){
                    sms.bindString(1,k);sms.bindString(2,addr);sms.bindString(3,n);
                    sms.bindLong(4,t);sms.bindLong(5,kind);sms.bindString(6,body);
                    sms.executeInsert();step();
                }
                public void card(String n,List<String> tel,List<String> mail,String org){
                    StringBuilder keys=new StringBuilder();
                    for(String number:tel){
                        String key=ReaderCore.key(number);
                        db.execSQL("INSERT INTO phone VALUES(?,?)",new Object[]{key,n});
                        keys.append(key).append(" ");
                    }
                    db.execSQL("INSERT INTO person(n,tel,mail,org,keys) VALUES(?,?,?,?,?)",
                        new Object[]{n,android.text.TextUtils.join("\n",tel),android.text.TextUtils.join("\n",mail),org,keys.toString()});
                    step();
                }
            };
            String result;
            if(rescue!=null){
                int n=rescue.rescue(in,seek,sink);
                if(n==0)throw new SmsXml.FormatError("לא נמצאו הודעות שלמות להצגה");
                result="תצוגה חלקית · "+n+" הודעות שלמות";
            }else if(cards){
                int n=ReaderCore.vcf(in,sink);
                if(n==0)throw new SmsXml.FormatError("לא נמצאו כרטיסי VCF תקינים");
                result="נטענו "+n+" אנשי קשר";
            }else{
                int[] a=ReaderCore.xml(in,sink);
                if(a[0]==0)throw new SmsXml.FormatError("לא נמצאו הודעות SMS תקינות. הודעות MMS: "+a[1]+", רשומות פגומות: "+a[2]);
                result="נטענו "+a[0]+" הודעות";
                if(a[1]>0)result+="\nדילגנו על "+a[1]+" הודעות MMS";
                if(a[2]>0)result+="\nרשומות לא תקינות שדולגו: "+a[2];
            }
            progress.accept(-1);
            rebuild(db);
            db.setTransactionSuccessful();
            return result;
        }finally{db.endTransaction();}
    }
    Cursor query(int page,String key,String term){
        String normal=ReaderCore.key(term);
        if(normal.startsWith("p:"))normal=normal.substring(2);
        else normal=term;
        String sql; String[] args;
        if(page==1){
            sql="SELECT _id,n,tel,mail,org FROM person WHERE instr(lower(n||' '||tel||' '||mail||' '||org),lower(?))>0 OR instr(keys,?)>0 ORDER BY coalesce(nullif(n,''),tel) COLLATE NOCASE";
            args=new String[]{term,normal};
        }else if(page==2){
            sql="SELECT _id,body,t,kind FROM msg WHERE k=? AND instr(lower(body),lower(?))>0 ORDER BY t,_id";
            args=new String[]{key,term};
        }else{
            String base="SELECT m._id,h.title,h.addr,m.t,m.kind,substr(m.body,1,160),h.k,h.total FROM thread h JOIN msg m ON ";
            if(term.isEmpty()){
                sql=base+"m._id=h.lastid ORDER BY m.t DESC,m._id DESC";args=null;
            }else{
                sql=base+"m._id=h.lastid WHERE instr(lower(h.title||' '||h.addr),lower(?))>0 OR instr(h.k,lower(?))>0 "+
                    "UNION ALL SELECT m._id,h.title,h.addr,m.t,m.kind,substr(m.body,max(1,instr(lower(m.body),lower(?))-35),160),h.k,0 FROM msg m JOIN thread h ON h.k=m.k WHERE instr(lower(m.body),lower(?))>0 ORDER BY 4 DESC,1 DESC";
                args=new String[]{term,normal,term,term};
            }
        }
        Cursor c=getReadableDatabase().rawQuery(sql,args);
        c.getCount();
        return c;
    }
    String[] thread(String key){
        try(Cursor c=getReadableDatabase().rawQuery("SELECT title,addr FROM thread WHERE k=?",new String[]{key})){
            return c.moveToFirst()?new String[]{c.getString(0),c.getString(1)}:null;
        }
    }
}
