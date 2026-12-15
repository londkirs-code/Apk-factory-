package il.co.londkirs.archive;

import java.io.*;
import java.nio.charset.*;
import java.util.*;
import javax.xml.parsers.*;
import org.xml.sax.*;
import org.xml.sax.helpers.DefaultHandler;

final class ReaderCore {
    interface Sink {
        void sms(String key,String address,String name,long time,int type,String body);
        void card(String name,List<String> phones,List<String> emails,String company);
    }
    static String clean(String v) {
        if(v==null) return "";
        v=v.trim();
        return v.matches("(?i)null|\\(?unknown\\)?|לא ידוע|<unknown>")?"":v;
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
        int[] count=new int[3];
        SAXParserFactory f=SAXParserFactory.newInstance();
        f.setNamespaceAware(false);
        XMLReader reader=f.newSAXParser().getXMLReader();
        DefaultHandler h=new DefaultHandler(){
            int depth;
            public InputSource resolveEntity(String pub,String sys)throws SAXException {throw new SAXException("External entity");}
            public void startElement(String uri,String local,String q,Attributes a)throws SAXException {
                if(++depth==1 && !"smses".equals(q)) throw new SAXException("smses");
                if(depth!=2)return;
                if(q.equals("mms")){count[1]++;return;}
                if(!q.equals("sms"))return;
                String addr=clean(a.getValue("address")), name=clean(a.getValue("contact_name"));
                String body=a.getValue("body");
                long date;
                int type;
                try {
                    date=Long.parseLong(a.getValue("date"));
                    type=Integer.parseInt(a.getValue("type"));
                } catch(NumberFormatException e){count[2]++;return;}
                if(body==null || date<0){count[2]++;return;}
                String id=key(addr);
                if(addr.isEmpty()){
                    addr=name.isEmpty()?"ללא זיהוי":name;
                    id=name.isEmpty()?"missing:"+count[0]:"s:"+name.toLowerCase(Locale.ROOT);
                }
                sink.sms(id,addr,name,date,type,body);
                count[0]++;
            }
            public void endElement(String u,String l,String q){depth--;}
        };
        reader.setContentHandler(h);
        reader.setEntityResolver(h);
        reader.setErrorHandler(h);
        // SMS Backup & Restore exports UTF-8. Reject DTDs before the parser can expand entities.
        BufferedReader utf=new BufferedReader(new InputStreamReader(input,StandardCharsets.UTF_8.newDecoder()));
        utf.mark(1); if(utf.read()!=0xfeff)utf.reset();
        Reader safe=new FilterReader(utf){
            int matched;
            void check(int c)throws IOException{
                if(c=="<!DOCTYPE".charAt(matched))matched++;else matched=c=='<'?1:0;
                if(matched==9 || c==0)throw new IOException("DTD");
            }
            public int read()throws IOException{int c=super.read();check(c);return c;}
            public int read(char[] b,int s,int n)throws IOException{
                int len=super.read(b,s,n);
                for(int i=0;i<len;i++)check(b[s+i]);
                return len;
            }
        };
        reader.parse(new InputSource(safe));
        return count;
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
            while(next!=null){
                boolean fold=next.startsWith(" ")||next.startsWith("\t");
                boolean soft=line.endsWith("=")&&line.toUpperCase(Locale.ROOT).contains("QUOTED-PRINTABLE");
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
