package il.co.londkirs.archive;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Streaming reader for the smses export. No entity resolver, network access or MMS payload buffer. */
final class SmsXml {
    private final Reader source;
    private final ReaderCore.Sink sink;
    private final char[] buf=new char[32768];
    private int index,size,line=1,ch;
    private final int[] count=new int[3];
    private final ArrayDeque<String> stack=new ArrayDeque<>();
    private final Map<String,String> keys=new HashMap<>();
    private final Map<String,String> fields=new HashMap<>();
    private boolean root;
    SmsXml(InputStream in,ReaderCore.Sink sink){
        this.source=new InputStreamReader(in,StandardCharsets.UTF_8);
        this.sink=sink;
    }
    private IOException error(String msg){
        return new FormatError(msg+" (שורה "+line+", אחרי "+count[0]+" הודעות)");
    }
    static class FormatError extends IOException {
        FormatError(String msg){super(msg);}
    }
    private void next() throws IOException {
        if(index>=size){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            size=source.read(buf);index=0;
            if(size<0){ch=-1;return;}
        }
        ch=buf[index++];
        if(ch=='\n')line++;
    }
    private void space()throws IOException{
        while(ch>=0&&ch<=32)next();
    }
    private void expect(char c)throws IOException{
        if(ch!=c)throw error(ch<0?"הקובץ נקטע":"מבנה XML לא תקין");
        next();
    }
    private void until(String stop)throws IOException{
        int pos=0;
        while(ch>=0){
            if(ch==stop.charAt(pos))pos++;
            else if(ch!=stop.charAt(0))pos=0;
            next();
            if(pos==stop.length())return;
        }
        throw error("סוף קובץ לא צפוי");
    }
    private String name()throws IOException{
        StringBuilder b=new StringBuilder();
        while(ch>32 && ch!='/' && ch!='>' && ch!='=' && ch!='<'){
            if(b.length()>=128)throw error("שם שדה ארוך מדי");
            b.append((char)ch);next();
        }
        if(b.length()==0)throw error("חסר שם שדה");
        return b.toString();
    }
    private void entity(StringBuilder out,int quote)throws IOException{
        next();
        StringBuilder b=new StringBuilder();
        while(ch>32&&ch!=';'&&ch!=quote&&ch!='&'&&ch!='<'&&b.length()<16){
            b.append((char)ch);next();
        }
        if(ch!=';'){out.append('&').append(b);return;}
        next();
        String v=b.toString();
        switch(v){
            case "amp":out.append('&');return;
            case "lt":out.append('<');return;
            case "gt":out.append('>');return;
            case "apos":out.append('\'');return;
            case "quot":out.append('"');return;
        }
        if(v.startsWith("#")){
            try{
                int code=v.startsWith("#x")||v.startsWith("#X")?
                    Integer.parseInt(v.substring(2),16):Integer.parseInt(v.substring(1));
                if(code==0)code=0xfffd;
                out.appendCodePoint(code);return;
            }catch(IllegalArgumentException ignored){}
        }
        out.append('&').append(v).append(';');
    }
    private void attribute(boolean sms)throws IOException{
        String n=name();
        space();expect('=');space();
        int quote=ch;
        if(quote!='"'&&quote!='\'')throw error("חסרות מירכאות בשדה");
        boolean keep=sms&&(n.equals("address")||n.equals("contact_name")||n.equals("type")||n.equals("date")||n.equals("body"));
        next();
        if(!keep){
            while(ch>=0&&ch!=quote)next();
        }else{
            StringBuilder b=new StringBuilder();
            while(ch>=0&&ch!=quote){
                if(b.length()>=400000)throw error("שדה SMS בודד ארוך מדי");
                if(ch=='&')entity(b,quote);
                else {b.append((char)ch);next();}
            }
            fields.put(n,b.toString());
        }
        expect((char)quote);
    }
    private void record(){
        String address=ReaderCore.clean(fields.get("address"));
        String name=ReaderCore.clean(fields.get("contact_name"));
        String body=fields.get("body");
        long time;
        int type;
        try{
            time=Long.parseLong(fields.get("date"));
            type=Integer.parseInt(fields.get("type"));
        }catch(NumberFormatException e){count[2]++;return;}
        if(body==null||time<0){count[2]++;return;}
        String k=keys.get(address);
        if(k==null){
            k=ReaderCore.key(address);
            if(keys.size()<8192)keys.put(address,k);
        }
        if(address.isEmpty()){
            address=name.isEmpty()?"ללא זיהוי":name;
            k=name.isEmpty()?"missing:"+count[0]:"s:"+name.toLowerCase(Locale.ROOT);
        }
        sink.sms(k,address,name,time,type,body);
        count[0]++;
    }
    int[] read()throws IOException{
        next();if(ch==0xfeff)next();
        for(;;){
            space();
            if(ch<0)break;
            if(ch!='<'&&!stack.isEmpty()&&stack.size()>1){next();continue;}
            expect('<');
            if(ch=='?'){next();until("?>");continue;}
            if(ch=='!'){
                next();
                if(ch=='-'){next();expect('-');until("-->");continue;}
                if(ch=='['&&stack.size()>1){next();for(char c:"CDATA[".toCharArray())expect(c);until("]]>");continue;}
                throw error("הצהרת XML שאינה נתמכת");
            }
            if(ch=='/'){
                next();String end=name();space();expect('>');
                if(stack.isEmpty()||!end.equals(stack.pop()))throw error("סגירת תג לא תואמת");
                continue;
            }
            String tag=name();
            if(stack.isEmpty()){
                if(root||!tag.equals("smses"))throw error("לא נמצא גיבוי SMS מסוג smses");
                root=true;
            }
            if(stack.size()>32)throw error("מבנה גיבוי עמוק מדי");
            boolean sms=stack.size()==1&&tag.equals("sms");
            if(stack.size()==1&&tag.equals("mms"))count[1]++;
            fields.clear();space();
            while(ch>=0&&ch!='/'&&ch!='>'){attribute(sms);space();}
            if(ch=='/')next();else stack.push(tag);
            expect('>');
            if(sms)record();
        }
        if(!root||!stack.isEmpty())throw error("הקובץ ריק או חסרה סגירת הגיבוי");
        return count;
    }
}
