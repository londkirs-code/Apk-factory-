package il.co.londkirs.archive;

import java.io.*;
import java.nio.charset.*;
import java.util.*;
final class ReaderCore {
    interface Sink {
        void sms(String key,String address,String name,long time,int type,String body);
        void card(String name,List<String> phones,List<String> emails,String company);
    }
    static final java.util.regex.Pattern UNKNOWN=java.util.regex.Pattern.compile("(?i)null|\\(?unknown\\)?|לא ידוע|<unknown>");
    static String clean(String v) {
        if(v==null) return "";
        v=v.trim();
        return UNKNOWN.matcher(v).matches()?"":v;
    }
    static String key(String address) {
        String a=address.trim().replaceAll("[\\u200e\\u200f\\u202a-\\u202e\\u2066-\\u2069]","");
        String n=a.replaceAll("[\\s().\\-\\u00a0\\u2010-\\u2014]","");
        if(!n.matches("\\+?[0-9]+")) return "s:"+a.toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");
        if(n.startsWith("00") && n.length()>9) n="+"+n.substring(2);
        if(n.matches("\\+?9720?([23489]\\d{7}|[57]\\d{8})"))
            n=n.replaceFirst("^\\+?9720?","0");
        return "p:"+n;
    }
    static int[] xml(InputStream input,Sink sink) throws Exception {
        return new SmsXml(input,sink).read();
    }

    static String field(String line) {
        int i=line.indexOf(':');
        if(i<1)return "";
        String meta=line.substring(0,i).toUpperCase(Locale.ROOT);
        String v=line.substring(i+1);
        if(meta.contains("QUOTED-PRINTABLE")){
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            byte[] bytes=v.getBytes(StandardCharsets.UTF_8);
            for(int j=0;j<bytes.length;j++){
                if(bytes[j]=='=' && j+2<bytes.length){
                    int hi=Character.digit(bytes[j+1],16),lo=Character.digit(bytes[j+2],16);
                    if(hi>=0&&lo>=0){out.write(hi*16+lo);j+=2;continue;}
                }
                out.write(bytes[j]);
            }
            Charset cs=StandardCharsets.UTF_8;
            for(String p:meta.split(";"))if(p.startsWith("CHARSET="))
                try{cs=Charset.forName(p.substring(8).replace("\"",""));}catch(Exception ignored){}
            v=new String(out.toByteArray(),cs);
        }
        return v.replace("\\n"," ").replace("\\N"," ").replace("\\,",",").replace("\\;",";").replace("\\\\","\\").trim();
    }
    static class Card {
        String name="",alt="",org="";
        List<String> phones=new ArrayList<>(), emails=new ArrayList<>();
        void add(String line){
            int i=line.indexOf(':');
            if(i<=0)return;
            String p=line.substring(0,i).split(";")[0].toUpperCase(Locale.ROOT);
            p=p.substring(p.lastIndexOf('.')+1);
            switch(p){
                case "FN":name=clean(field(line));break;
                case "N":
                    String[] parts=(field(line)+";;;;;").split(";",-1);
                    alt=(parts[3]+" "+parts[1]+" "+parts[2]+" "+parts[0]+" "+parts[4]).trim().replaceAll(" +"," "); break;
                case "ORG": org=field(line).replace(';',' ').trim();break;
                case "TEL":
                    String tel=field(line).replaceFirst("(?i)^tel:","").replaceAll("(?i)%2b","+").replace("%20"," ");
                    if(!tel.isEmpty()&&!phones.contains(tel))phones.add(tel);break;
                case "EMAIL":String mail=field(line);if(!mail.isEmpty())emails.add(mail);break;
            }
        }
    }
    static int vcf(InputStream in,Sink sink)throws Exception{
        BufferedReader br=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8));
        String line=br.readLine();
        int count=0;
        Card c=null;
        while(line!=null){
            String next=br.readLine();
            line=line.replace("\ufeff","");
            if(line.regionMatches(true,0,"PHOTO",0,5)||line.regionMatches(true,0,"LOGO",0,4)){
                while(next!=null&&(next.startsWith(" ")||next.startsWith("\t")))next=br.readLine();
                line=next;continue;
            }
            boolean qp=line.length()<65536&&line.toUpperCase(Locale.ROOT).contains("QUOTED-PRINTABLE");
            while(next!=null){
                boolean fold=next.startsWith(" ")||next.startsWith("\t");
                boolean soft=qp&&line.endsWith("=");
                if(!soft&&!fold)break;
                if(line.length()<65536){
                    if(soft)line=line.substring(0,line.length()-1);
                    line+=fold?next.substring(1):next;
                }
                next=br.readLine();
            }
            if(line.equalsIgnoreCase("BEGIN:VCARD"))c=new Card();
            else if(c!=null&&line.equalsIgnoreCase("END:VCARD")){
                String name=!c.name.isEmpty()?c.name:!c.alt.isEmpty()?c.alt:c.org;
                if(!name.isEmpty()||!c.phones.isEmpty()||!c.emails.isEmpty()){
                    sink.card(name,c.phones,c.emails,c.org);count++;
                }
                c=null;
            }else if(c!=null)c.add(line);
            line=next;
        }
        if(c!=null)throw new IOException("Incomplete vCard");
        return count;
    }
}
