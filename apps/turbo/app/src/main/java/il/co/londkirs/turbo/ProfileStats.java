package il.co.londkirs.turbo;

import java.io.*;
import java.util.*;
import java.util.regex.*;
import java.util.concurrent.*;

/** Fixed read-only probes. Return only package names and numbers to the app. */
final class ProfileStats {
 static final Pattern TASK=Pattern.compile("(?:^|\\s)(?:realActivity|origActivity)=([a-zA-Z0-9_.]+)/");
 static final Pattern USER=Pattern.compile("(?:^|\\s)(?:U=|userId=|mUserId=)([0-9]+)\\b");
 static final Pattern PACKAGE=Pattern.compile("[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+");
 static long seconds(String time){
  try{
   String[] day=time.split("-",-1);
   if(day.length>2)return -1;
   String[] clock=day[day.length-1].split(":",-1);
   if(clock.length<2||clock.length>3)return -1;
   long n=0;
   for(String v:clock){if(!v.matches("[0-9]{1,6}"))return -1;n=n*60+Long.parseLong(v);}
   return n+(day.length==2?86400L*Integer.parseInt(day[0]):0);
  }catch(NumberFormatException e){return -1;}
 }
 static String read(BufferedReader in,boolean tasks,int user)throws IOException{
  Map<String,long[]> result=new LinkedHashMap<>();
  String line;int owner=-1;boolean recent=false;
  while((line=in.readLine())!=null){
   if(tasks){
    String t=line.trim();
    if(t.startsWith("* Recent #")||t.startsWith("Recent #")){recent=true;owner=-1;}
    if(!recent)continue;
    Matcher u=USER.matcher(t);if(u.find())owner=Integer.parseInt(u.group(1));
    Matcher m=TASK.matcher(t);
    if(m.find()){
     if(owner==user&&PACKAGE.matcher(m.group(1)).matches())result.put(m.group(1),new long[]{1,0});
     recent=false;
    }
   }else{
    String[] a=line.trim().split("\\s+",5);
    if(a.length<4)continue;
    String id=a[3].split(":",2)[0];
    if(!PACKAGE.matcher(id).matches())continue;
    try{
     if(Integer.parseInt(a[0])/100000!=user)continue;
     long rss=Long.parseLong(a[1]);if(rss<=0)continue;
     long[] values=result.computeIfAbsent(id,k->new long[2]);
     values[0]+=rss;values[1]=Math.max(values[1],seconds(a[2]));
    }catch(NumberFormatException ignored){}
   }
  }
  StringBuilder out=new StringBuilder();
  for(Map.Entry<String,long[]> e:result.entrySet()){
   if(out.length()>150000)break;
   out.append(e.getKey()).append(' ').append(e.getValue()[0]).append(' ').append(e.getValue()[1]).append('\n');
  }
  return out.toString();
 }
 static String probe(boolean tasks,int user,boolean root){
  String cmd=tasks?"/system/bin/dumpsys -t 3 activity recents":"/system/bin/ps -A -o UID,RSS,ETIME,ARGS";
  java.lang.Process process=null;
  ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor();
  try{
   process=new ProcessBuilder(root?new String[]{"su","-c",cmd}:cmd.split(" ")).redirectErrorStream(true).start();
   java.lang.Process child=process;
   timer.schedule(()->{child.destroy();try{child.getInputStream().close();}catch(IOException ignored){}},5,TimeUnit.SECONDS);
   try(BufferedReader in=new BufferedReader(new InputStreamReader(child.getInputStream()))){
    String result=read(in,tasks,user);
    return child.waitFor()==0?result:"";
   }
  }catch(Exception e){if(e instanceof InterruptedException)Thread.currentThread().interrupt();return "";}
  finally{timer.shutdownNow();if(process!=null)process.destroy();}
 }
}
