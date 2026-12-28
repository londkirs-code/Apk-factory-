package il.co.londkirs.turbo;

import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.*;
import android.util.LruCache;
import android.widget.ImageView;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.lang.ref.WeakReference;
import java.util.concurrent.atomic.AtomicInteger;

/** Display metadata only. Never cache authorization, current protection or process state. */
final class AppIndex {
 static final int SIDE=96, LIMIT=4*1024*1024;
 static final LruCache<String,Bitmap> memory=new LruCache<>(36);
 static final ExecutorService images=Executors.newSingleThreadExecutor();
 static final ExecutorService loader=Executors.newSingleThreadExecutor();
 static final Handler ui=new Handler(Looper.getMainLooper());
 static final AtomicInteger revision=new AtomicInteger();
 static volatile AppIndex current;
 static boolean listening;
 final int version;
 final String locale;
 final Map<String,String> labels=new HashMap<>(),keys=new HashMap<>();
 final Map<String,Integer> counts=new HashMap<>();
 final Set<String> system=new HashSet<>();
 static String language(Context c){return c.getResources().getConfiguration().getLocales().toLanguageTags();}
 static String token(String pkg,long time,String lang){return UUID.nameUUIDFromBytes((pkg+":"+time+":"+lang).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();}
 static void warm(Context context){
  Context c=context.getApplicationContext();
  if(!listening){
   IntentFilter f=new IntentFilter();f.addDataScheme("package");
   f.addAction(Intent.ACTION_PACKAGE_ADDED);f.addAction(Intent.ACTION_PACKAGE_REMOVED);f.addAction(Intent.ACTION_PACKAGE_CHANGED);f.addAction(Intent.ACTION_PACKAGE_REPLACED);
   BroadcastReceiver r=new BroadcastReceiver(){public void onReceive(Context c,Intent i){
    revision.incrementAndGet();warm(c);
   }};
   if(Build.VERSION.SDK_INT>=33)c.registerReceiver(r,f,Context.RECEIVER_NOT_EXPORTED);else c.registerReceiver(r,f);
   listening=true;
  }
  loader.execute(()->{try{get(c);}catch(RuntimeException ignored){}});
 }
 static synchronized AppIndex get(Context c){
  if(current==null||!current.valid(c))current=new AppIndex(c.getApplicationContext());
  return current;
 }
 boolean valid(Context c){return version==revision.get()&&locale.equals(language(c));}
 AppIndex(Context c){
  version=revision.get();locale=language(c);
  PackageManager pm=c.getPackageManager();
  SharedPreferences db=c.getSharedPreferences("ram_index_v1",0);
  SharedPreferences.Editor edit=db.edit();
  Set<String> obsolete=new HashSet<>(db.getAll().keySet());
  for(PackageInfo p:pm.getInstalledPackages(0)){
   ApplicationInfo a=p.applicationInfo;if(a==null)continue;
   String id=p.packageName,key=token(id,p.lastUpdateTime,locale);
   obsolete.remove(id);
   String record=db.getString(id,""),title;
   boolean sys;
   if(record.startsWith(key+"|")&&record.length()>39){
    sys=record.charAt(37)=='1';title=record.substring(39);
   }else{
    sys=Core.systemApp(a);
    try{title=pm.getApplicationLabel(a).toString();}catch(RuntimeException ex){title=id;}
    if(title.isEmpty())title=id;
    edit.putString(id,key+"|"+(sys?"1":"0")+"|"+title);
   }
   if(sys)system.add(id);
   keys.put(id,key);labels.put(id,title);counts.put(title,counts.getOrDefault(title,0)+1);
  }
  for(String old:obsolete)edit.remove(old);
  edit.apply();
  images.execute(()->trim(c,new HashSet<>(keys.values())));
 }
 static String title(Context c,String id){
  AppIndex idx=current;
  return idx!=null&&idx.valid(c)&&idx.labels.containsKey(id)?idx.labels.get(id):Engine.name(c,id);
 }
 static File folder(Context c){return new File(c.getCacheDir(),"ram-icons-v1");}
 static void trim(Context c,Set<String> valid){
  File[] files=folder(c).listFiles();if(files==null)return;
  Arrays.sort(files,Comparator.comparingLong(File::lastModified).reversed());long sum=0;
  for(File f:files){
   if(valid!=null&&!valid.contains(f.getName())||sum+f.length()>LIMIT){f.delete();continue;}
   sum+=f.length();
  }
 }
 static Bitmap read(Context c,String id,String key){
  Bitmap b=memory.get(key);if(b!=null)return b;
  File dir=folder(c),f=new File(dir,key);
  if(f.isFile())b=BitmapFactory.decodeFile(f.getPath());
  if(b==null)try{
   Drawable d=c.getPackageManager().getApplicationIcon(id);
   b=Bitmap.createBitmap(SIDE,SIDE,Bitmap.Config.ARGB_8888);
   d.setBounds(0,0,SIDE,SIDE);d.draw(new Canvas(b));
   if(dir.isDirectory()||dir.mkdirs()){
    try(FileOutputStream out=new FileOutputStream(f)){b.compress(Bitmap.CompressFormat.PNG,100,out);}
    trim(c,null);
   }
  }catch(Exception ex){f.delete();}
  if(b!=null)memory.put(key,b);return b;
 }
 static void bind(ImageView v,String id){
  Context c=v.getContext().getApplicationContext();v.setTag(id);
  AppIndex idx=current;String key=idx==null?null:idx.keys.get(id);
  Bitmap hit=key==null?null:memory.get(key);
  if(hit!=null){v.setImageBitmap(hit);return;}
  // Never show Turbo branding as a substitute for an app icon.
  v.setImageDrawable(null);
  WeakReference<ImageView> ref=new WeakReference<>(v);
  images.execute(()->{
   if(ref.get()==null)return;
   try{
    PackageManager pm=c.getPackageManager();
    ApplicationInfo info=pm.getApplicationInfo(id,0);
    String k=get(c).keys.get(id);
    if(k==null)k=token(id,pm.getPackageInfo(id,0).lastUpdateTime,language(c));
    Bitmap b=read(c,id,k);
    if(b==null){
     Drawable d=pm.getApplicationIcon(info);
     b=Bitmap.createBitmap(SIDE,SIDE,Bitmap.Config.ARGB_8888);
     d.setBounds(0,0,SIDE,SIDE);d.draw(new Canvas(b));memory.put(k,b);
    }
    final Bitmap result=b;
    ui.post(()->{ImageView view=ref.get();if(view!=null&&id.equals(view.getTag()))view.setImageBitmap(result);});
   }catch(Exception ignored){}
  });
 }
}
