package il.co.londkirs.turbo;
import android.app.*;
import android.app.usage.*;
import android.content.*;
import android.content.pm.*;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.text.SimpleDateFormat;
import static android.os.Build.VERSION.SDK_INT;
import static il.co.londkirs.turbo.Core.*;
class Fileset {
 static final String[] names={"התקנות","סרטונים","ארכיונים","מסמכים","תמונות","צילומי מסך","שמע והקלטות","קבצים זמניים","הורדות חלקיות","גיבויים","תיקיות ריקות","אחר"};
 static int kind(File f){
  if(f.isDirectory())return 10;
  String n=f.getName().toLowerCase(Locale.ROOT),s=f.getPath().toLowerCase(Locale.ROOT);
  String ext=n.substring(n.lastIndexOf('.')+1);
  if(ext.matches("apk|xapk|apks|apkm"))return 0;
  if(ext.matches("mp4|mkv|avi|mov|webm|3gp|m4v|ts"))return 1;
  if(ext.matches("zip|7z|rar|tar|gz|bz2"))return 2;
  if(ext.matches("docx?|xlsx?|pptx?|txt|pdf|epub|rtf|odt|csv"))return 3;
  if(ext.matches("png|jpe?g|heic|webp|bmp|gif|avif"))return s.contains("screenshot")||s.contains("צילום מסך")?5:4;
  if(ext.matches("mp3|amr|aac|m4a|wav|ogg|opus|flac"))return 6;
  if(ext.matches("tmp|log|temp"))return 7;
  if(ext.matches("part|crdownload|partial|download"))return 8;
  if(ext.matches("bak|backup|crypt[0-9]+|ab")||s.contains("/backups/"))return 9;
  return 11;
 }
 static class Entry {
  Entry keeper; File f;long bytes,time;int kind;String note="",id="",sig="";long version;
  Entry(File f){this.f=f;kind=kind(f);bytes=kind==10?0:f.length();time=f.lastModified();}
  boolean same(){return f.exists()&&time==f.lastModified()&&(kind==10?f.isDirectory()&&f.list()!=null&&f.list().length==0:f.length()==bytes);}
 }
 List<Entry> all=new ArrayList<>();long[] totals=new long[12],delta=new long[12];int[] counts=new int[12];long prev;int skipped;
 File base=root();
 static List<File> volumes(Context c){
  List<File> out=new ArrayList<>();out.add(root());
  if(SDK_INT>=30)try{
   for(android.os.storage.StorageVolume vol:c.getSystemService(android.os.storage.StorageManager.class).getStorageVolumes()){
    File d=vol.getDirectory();if(vol.isRemovable()&&d!=null&&d.canRead()&&!out.contains(d))out.add(d);
   }
  }catch(RuntimeException ignored){}
  return out;
 }
 static File binFor(Context c,File original){
  for(File dir:c.getExternalFilesDirs(null))if(dir!=null){
   String p=dir.toString();int at=p.indexOf("/Android/data/");
   if(at>0&&original.toString().startsWith(p.substring(0,at)+"/"))return new File(dir,"trash");
  }return null;
 }
 static File trashed(Context c,String id){
  String path=prefs(c).getString("trash:"+id,null);if(path==null)return null;
  File dir=binFor(c,new File(path));return dir==null?null:new File(dir,id);
 }
 static boolean safe(Context c,File f){
  try{if(!f.getCanonicalFile().equals(f))return false;String path=f.getPath();if(!f.getPath().startsWith(root()+"/")&&volumes(c).stream().noneMatch(dir->dir!=null&&path.startsWith(dir+"/")))return false;}catch(Exception e){return false;}
  for(;f!=null;f=f.getParentFile())if(on(c,"safe:"+f))return false;return true;
 }
 static Fileset scan(Context c,File volume,java.util.function.Consumer<String> report){
  long updated=0;
  Fileset x=new Fileset();ArrayDeque<File> q=new ArrayDeque<>();x.base=volume;q.add(volume);String prefix=volume.equals(root())?"":volume.toString()+":";
  while(!q.isEmpty()){
   if(Thread.currentThread().isInterrupted())throw new CancellationException();
   File d=q.pop();if(SystemClock.elapsedRealtime()-updated>180){updated=SystemClock.elapsedRealtime();report.accept(d.getName()+" · "+x.all.size()+" פריטים");}File[] fs=d.listFiles();if(fs==null){x.skipped++;continue;}
   if(fs.length==0&&!d.equals(volume))x.all.add(new Entry(d));
   for(File f:fs){
    if(Thread.currentThread().isInterrupted())throw new CancellationException();
    if(f.getName().startsWith(".")||f.equals(new File(volume,"Android/data"))||f.equals(new File(volume,"Android/obb")))continue;
    try{if(!f.equals(f.getCanonicalFile()))continue;}catch(Exception e){continue;}
    if(f.isDirectory()){if(!on(c,"exclude:"+f))q.add(f);}else if(f.isFile())x.all.add(new Entry(f));
   }
  }
  x.all.sort((a,b)->Long.compare(b.bytes,a.bytes));
  SharedPreferences p=prefs(c);x.prev=p.getLong(prefix+"last",0);SharedPreferences.Editor ed=p.edit();
  for(Entry e:x.all){x.totals[e.kind]+=e.bytes;x.counts[e.kind]++;}
  for(int i=0;i<12;i++){x.delta[i]=x.totals[i]-p.getLong(prefix+"total"+i,x.totals[i]);ed.putLong(prefix+"total"+i,x.totals[i]);}
  if(Thread.currentThread().isInterrupted())throw new CancellationException();if(storage(c))ed.putLong("last",now()).putLong(prefix+"last",now()).apply();return x;
 }
 static String digest(byte[] data)throws Exception{return android.util.Base64.encodeToString(java.security.MessageDigest.getInstance("SHA-256").digest(data),2);}
 static long version(PackageInfo p){return SDK_INT>=28?p.getLongVersionCode():p.versionCode;}
 static String sig(PackageInfo p)throws Exception{return p.signatures==null||p.signatures.length==0?"":digest(p.signatures[0].toByteArray());}
 static void apks(Context c,List<Entry> list){
  PackageManager pm=c.getPackageManager();Map<String,Long> latest=new HashMap<>();
  for(Entry e:list)try{
   PackageInfo p=pm.getPackageArchiveInfo(e.f.getPath(),64);if(p==null){e.note="ארכיון או התקנה לא מזוהה";continue;}
   e.id=p.packageName;e.version=version(p);e.sig=sig(p);String key=e.id+e.sig;
   latest.put(key,Math.max(latest.getOrDefault(key,-1L),e.version));e.note=e.id+" · "+p.versionName+"\n";
   try{PackageInfo installed=pm.getPackageInfo(e.id,64);
    e.note+=e.sig.isEmpty()?"חתימה לא זמינה":!e.sig.equals(sig(installed))?"חתימה שונה":e.version<version(installed)?"מותקנת גרסה חדשה יותר":e.version==version(installed)?"כבר מותקנת":"עדכון זמין";
   }catch(Exception ex){e.note+="אינה מותקנת";}
  }catch(Exception ex){e.note="לא ניתן לקרוא חתימה";}
  for(Entry e:list)if(!e.sig.isEmpty()&&e.version<latest.getOrDefault(e.id+e.sig,-1L))e.note+=" · עותק ישן";
 }
 static String hash(File f)throws Exception{
  java.security.MessageDigest md=java.security.MessageDigest.getInstance("SHA-256");byte[] buf=new byte[65536];
  try(InputStream in=new FileInputStream(f)){int n;while((n=in.read(buf))!=-1){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();md.update(buf,0,n);}}
  return Arrays.toString(md.digest());
 }
 static long thumb(File f){
  BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeFile(f.getPath(),o);
  o.inJustDecodeBounds=false;o.inSampleSize=Math.max(1,Math.max(o.outWidth,o.outHeight)/64);
  Bitmap b=BitmapFactory.decodeFile(f.getPath(),o);if(b==null)return 0;
  Bitmap s=Bitmap.createScaledBitmap(b,9,8,true);long v=0;
  for(int i=0;i<64;i++){int x=i%8,y=i/8;v=(v<<1)|(Color.green(s.getPixel(x,y))>Color.green(s.getPixel(x+1,y))?1:0);}
  b.recycle();if(s!=b)s.recycle();return v;
 }
 List<List<Entry>> groups(Context c,boolean similar){
  Map<Long,List<Entry>> buckets=new HashMap<>();Map<String,List<Entry>> out=new LinkedHashMap<>();
  for(Entry e:all)if(e.bytes>0&&(!similar||e.kind==4||e.kind==5))buckets.computeIfAbsent(similar?0L:e.bytes,k->new ArrayList<>()).add(e);
  for(List<Entry> row:buckets.values())if(row.size()>1){
   Map<Long,String> seen=new HashMap<>();
   for(Entry e:row){
    if(Thread.currentThread().isInterrupted())throw new CancellationException();
    try{String key;
     if(similar){long v=thumb(e.f);if(v==0)continue;key=e.f.toString();for(long h:seen.keySet())if(Long.bitCount(h^v)<=8){key=seen.get(h);break;}seen.put(v,key);}
     else key=hash(e.f);
     out.computeIfAbsent(key,k->new ArrayList<>()).add(e);
    }catch(Exception ignored){}
   }
  }
  String keep=prefs(c).getString("keep","");List<List<Entry>> result=new ArrayList<>();
  for(List<Entry> g:out.values())if(g.size()>1){g.sort(Comparator.comparingInt(e->!safe(c,e.f)?0:e.f.getPath().startsWith(keep+"/")?1:2));if(!similar)for(int i=1;i<g.size();i++)g.get(i).keeper=g.get(0);result.add(g);}
  return result;
 }
 static boolean unchanged(Entry e){
  if(!e.same())return false;
  if(e.keeper!=null)try{
   if(!e.keeper.same()||!hash(e.f).equals(hash(e.keeper.f))||!e.same()||!e.keeper.same())return false;
  }catch(Exception ex){return false;}
  return true;
 }
 static synchronized boolean move(Context c,Entry e){
  if(!storage(c)||!safe(c,e.f)||!unchanged(e))return false;
  File dir=binFor(c,e.f);if(dir==null)return false;dir.mkdirs();String id=now()+"-"+UUID.randomUUID();File dest=new File(dir,id);
  if(!prefs(c).edit().putString("trash:"+id,e.f.toString()).commit())return false;
  if(!e.f.renameTo(dest)){prefs(c).edit().remove("trash:"+id).apply();return false;}
  android.media.MediaScannerConnection.scanFile(c,new String[]{e.f.toString()},null,null);return true;
 }
 static synchronized boolean finishTrash(Context c,String id,boolean restore){
  File f=trashed(c,id);if(f==null||!f.exists())return false;String path=prefs(c).getString("trash:"+id,null);if(path==null)return false;
  File orig=new File(path);long len=f.isDirectory()?0:f.length();
  if(restore){try{if(orig.exists()||!orig.getCanonicalFile().equals(orig))return false;}catch(IOException ex){return false;}orig.getParentFile().mkdirs();if(!f.renameTo(orig))return false;android.media.MediaScannerConnection.scanFile(c,new String[]{path},null,null);}
  else if(!f.delete())return false;
  SharedPreferences.Editor ed=prefs(c).edit().remove("trash:"+id);if(!restore)ed.putLong("deleted",prefs(c).getLong("deleted",0)+len);ed.apply();Journal.log(c,restore?"שחזור":"מחיקה",size(len),len);return true;
 }
 static void expire(Context c){int days=num(c,"expiry",0);if(days>0)for(String k:prefs(c).getAll().keySet())if(k.startsWith("trash:")&&now()-Long.parseLong(k.substring(6,k.indexOf('-')))>days*86400000L)finishTrash(c,k.substring(6),false);}
}
