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
import static il.co.londkirs.turbo.Fileset.*;
import android.media.MediaMetadataRetriever;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.effect.Presentation;
import androidx.media3.transformer.*;
import androidx.exifinterface.media.ExifInterface;

@androidx.media3.common.util.UnstableApi
final class MediaTools {
 static Bitmap picture(File f,int max){
  BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeFile(f.toString(),o);
  if(o.outWidth<=0||o.outHeight<=0)return null;
  o.inJustDecodeBounds=false;o.inSampleSize=1;
  while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>max*1.5)o.inSampleSize*=2;
  return BitmapFactory.decodeFile(f.toString(),o);
 }
 static Bitmap preview(Entry e){
  if(e.kind!=1)return picture(e.f,130);
  MediaMetadataRetriever r=new MediaMetadataRetriever();
  try{r.setDataSource(e.f.getPath());return SDK_INT>=27?r.getScaledFrameAtTime(-1,2,138,110):android.media.ThumbnailUtils.createVideoThumbnail(e.f.getPath(),3);}
  catch(Exception ignored){return null;}finally{try{r.release();}catch(Exception ignored){}}
 }
 static long duration(File f){
  MediaMetadataRetriever m=new MediaMetadataRetriever();try{m.setDataSource(f.toString());return Long.parseLong(m.extractMetadata(9))/1000;}catch(Exception e){return 0;}finally{try{m.release();}catch(Exception ignored){}}
 }
 static boolean soft(File f){
  Bitmap b=picture(f,320);if(b==null)return false;
  try{if(b.getWidth()<64||b.getHeight()<64)return false;
   double sq=0,sum=0;int count=0;
   for(int y=1;y<b.getHeight()-1;y+=2)for(int x=1;x<b.getWidth()-1;x+=2){
    int lap=4*Color.green(b.getPixel(x,y))-Color.green(b.getPixel(x+1,y))-Color.green(b.getPixel(x-1,y))-Color.green(b.getPixel(x,y+1))-Color.green(b.getPixel(x,y-1));sum+=lap;sq+=lap*lap;count++;
   }
   return sq/count-Math.pow(sum/count,2)<75;
  }finally{b.recycle();}
 }
 static File output(String ext)throws IOException{
  File folder=new File(root(),"Download/Turbo");if(!folder.isDirectory()&&!folder.mkdirs())throw new IOException();
  return new File(folder,"Turbo-"+UUID.randomUUID()+ext);
 }
 static File photo(File source)throws Exception{
  Bitmap b=picture(source,1920);if(b==null)throw new IOException();
  File f=output(".jpg");boolean ok=false;
  try{
   try(OutputStream os=new FileOutputStream(f)){if(!b.compress(Bitmap.CompressFormat.JPEG,79,os))throw new IOException();}
   try{ExifInterface src=new ExifInterface(source),dst=new ExifInterface(f);
    dst.setAttribute(ExifInterface.TAG_ORIENTATION,String.valueOf(src.getAttributeInt(ExifInterface.TAG_ORIENTATION,1)));dst.saveAttributes();
   }catch(IOException ignored){}
   ok=true;return f;
  }finally{b.recycle();if(!ok)f.delete();}
 }
 Transformer transformer;File target;
 void cancel(){if(transformer!=null){transformer.cancel();transformer=null;}if(target!=null){target.delete();target=null;}}
 void video(Home h,Entry e,Runnable back){
  h.start("דחיסת סרטון",back);int token=h.epoch;
  h.note("יוצר עותק MP4 · יש להשאיר את המסך פתוח. המקור נשמר.");
  ProgressBar bar=new ProgressBar(h,null,android.R.attr.progressBarStyleHorizontal);bar.setIndeterminate(true);h.add(h.page,bar,12,12);
  h.button("ביטול",back);
  try{
   target=output(".mp4");
   DefaultEncoderFactory encoders=new DefaultEncoderFactory.Builder(h).setRequestedVideoEncoderSettings(new VideoEncoderSettings.Builder().setBitrate(1800000).build()).build();
   transformer=new Transformer.Builder(h).setEncoderFactory(encoders).setVideoMimeType(MimeTypes.VIDEO_H264).setAudioMimeType(MimeTypes.AUDIO_AAC).addListener(new Transformer.Listener(){
    public void onCompleted(Composition c,ExportResult result){if(h.epoch!=token)return;File f=target;target=null;transformer=null;h.compressed(e,f,back);}
    public void onError(Composition c,ExportResult result,ExportException ex){if(h.epoch==token){Journal.error(h,"דחיסת וידאו",ex);cancel();h.note("לא ניתן לקודד את הסרטון במכשיר הזה.");}}
   }).build();
   EditedMediaItem item=new EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(e.f))).setEffects(new Effects(Collections.emptyList(),Collections.singletonList(Presentation.createForHeight(720)))).build();
   transformer.start(item,target.getPath());
   bar.postDelayed(new Runnable(){public void run(){if(token!=h.epoch||transformer==null)return;ProgressHolder holder=new ProgressHolder();if(transformer.getProgress(holder)==Transformer.PROGRESS_STATE_AVAILABLE){bar.setIndeterminate(false);bar.setProgress(holder.progress);}bar.postDelayed(this,600);}},600);
  }catch(Exception ex){cancel();Journal.error(h,"דחיסת וידאו",ex);h.note("קידוד וידאו לא זמין. המקור לא השתנה.");}
 }
}
