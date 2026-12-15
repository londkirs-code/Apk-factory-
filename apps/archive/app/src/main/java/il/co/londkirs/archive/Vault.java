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
        db.execSQL("CREATE TABLE thread(k TEXT PRIMARY KEY,addr TEXT,title TEXT,lastid INTEGER,total INTEGER,device TEXT)");
    }
    void rebuild(SQLiteDatabase db){
        db.execSQL("DELETE FROM thread");
        db.execSQL("INSERT INTO thread(k,addr,title,lastid,total) SELECT a.k,m.addr,coalesce(p.n,(SELECT n FROM msg WHERE k=a.k AND n<>'' ORDER BY t DESC,_id DESC LIMIT 1),m.addr),m._id,a.total "+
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
    int matchDevice(Context context,boolean enabled){
        SQLiteDatabase db=getWritableDatabase();
        HashSet<String> wanted=new HashSet<>();
        HashMap<String,String> names=new HashMap<>();
        boolean failed=false;
        if(enabled){
            try(Cursor c=db.rawQuery("SELECT k FROM thread WHERE k LIKE 'p:%'",null)){
                while(c.moveToNext())wanted.add(c.getString(0));
            }
            if(!wanted.isEmpty()){
                try(Cursor c=context.getContentResolver().query(android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER,
                        android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME},null,null,null)){
                    if(c==null)failed=true;
                    else while(c.moveToNext()){
                        String number=ReaderCore.clean(c.getString(0));
                        if(number.isEmpty())continue;
                        String k=ReaderCore.key(number);
                        if(wanted.contains(k))Search.remember(names,k,ReaderCore.clean(c.getString(1)));
                    }
                }catch(RuntimeException denied){names.clear();failed=true;}
            }
        }
        int count=0;
        db.beginTransaction();
        try(SQLiteStatement st=db.compileStatement("UPDATE thread SET device=? WHERE k=?")){
            db.execSQL("UPDATE thread SET device=NULL WHERE device IS NOT NULL");
            for(Map.Entry<String,String> name:names.entrySet()){
                if(name.getValue().isEmpty())continue;
                st.bindString(1,name.getValue());st.bindString(2,name.getKey());
                count+=st.executeUpdateDelete();
            }
            db.setTransactionSuccessful();
        }finally{db.endTransaction();}
        return failed?-1:count;
    }
    Cursor query(int page,String key,String term){
        return query(page,key,term,0,false);
    }
    Cursor query(int page,String key,String term,int filter,boolean exact){
        Search q=new Search(page,key,term,filter,exact);
        Cursor c=getReadableDatabase().rawQuery(q.sql,q.args);
        c.getCount();
        return c;
    }
    String[] thread(String key){
        try(Cursor c=getReadableDatabase().rawQuery("SELECT coalesce(device,title),addr FROM thread WHERE k=?",new String[]{key})){
            return c.moveToFirst()?new String[]{c.getString(0),c.getString(1)}:null;
        }
    }
}
