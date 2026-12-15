package il.co.londkirs.archive;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import java.io.*;
import java.util.UUID;

public final class SharePipe extends ContentProvider {
    private static volatile byte[] data;
    private static volatile Uri token;
    static synchronized Uri prepare(byte[] body){
        data=body;
        Uri uri=Uri.parse("content://il.co.londkirs.archive.share/"+UUID.randomUUID()+"/SMS.txt");
        token=uri;
        new Handler(Looper.getMainLooper()).postDelayed(()->{if(uri.equals(token))clear();},600000);
        return uri;
    }
    static synchronized void clear(){token=null;data=null;}
    public boolean onCreate(){return true;}
    public String getType(Uri u){return "text/plain";}
    public synchronized Cursor query(Uri u,String[] columns,String sel,String[] args,String order){
        byte[] bytes=data;
        if(bytes==null||!u.equals(token))return null;
        if(columns==null)columns=new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
        MatrixCursor result=new MatrixCursor(columns);MatrixCursor.RowBuilder row=result.newRow();
        for(String c:columns){
            if(OpenableColumns.DISPLAY_NAME.equals(c))row.add("SMS.txt");
            else if(OpenableColumns.SIZE.equals(c))row.add(bytes.length);
            else row.add(null);
        }
        return result;
    }
    public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
        byte[] bytes;
        synchronized(SharePipe.class){
            if(!"r".equals(mode)||data==null||!u.equals(token))throw new FileNotFoundException();
            bytes=data;
        }
        return openPipeHelper(u,"text/plain",null,bytes,(fd,uri,mime,options,body)->{
            try(OutputStream out=new ParcelFileDescriptor.AutoCloseOutputStream(fd)){out.write(body);}
            catch(IOException ignored){}
        });
    }
    public Uri insert(Uri uri,ContentValues v){throw new UnsupportedOperationException();}
    public int update(Uri uri,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
    public int delete(Uri uri,String s,String[] a){throw new UnsupportedOperationException();}
}
