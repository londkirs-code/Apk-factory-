package il.co.londkirs.archive;
import java.io.*;
import java.util.*;
import static il.co.londkirs.archive.ReaderCore.*;
class CheckReader implements ReaderCore.Sink {
    static ByteArrayInputStream stream(String s)throws Exception{return new ByteArrayInputStream(s.getBytes("UTF-8"));}
    List<String> result=new ArrayList<>();
    public void sms(String k,String address,String name,long t,int type,String body){
        result.add(k+"/"+name+"/"+t+"/"+type+"/"+body);
    }
    public void card(String name,List<String> phones,List<String> emails,String company){result.add(name+phones);}
    public static void main(String[] args)throws Exception{
        CheckReader r=new CheckReader();
        for(String s:new String[]{"+972 50-000-0000","00972500000000","972500000000","+972(0)500000000"})
            assert key(s).equals(key("0500000000"));
        assert key("02-0000000").equals(key("+97220000000"));
        assert key("Shop1").equals(key("SHOP1"));
        assert !key("Shop1").equals(key("Shop2"));
        assert !key("Shop1").equals(key("1"));
        assert !key("0123").equals(key("123"));
        assert !key("+15000000000").equals(key("0500000000"));
        String snippet="<smses><sms address='Shop1' contact_name='(Unknown)' date='1234' date_sent='9999' type='1' body='א&#10;ב &amp; שלום'/><sms address='0500000000' type='2' contact_name='דוגמה' body='???' date='5678'/><mms/><sms/></smses>";
        assert Arrays.equals(xml(stream("\ufeff"+snippet),r),new int[]{2,1,1});
        assert r.result.get(0).equals("s:shop1//1234/1/א\nב & שלום");
        assert r.result.get(1).equals("p:0500000000/דוגמה/5678/2/???");
        for(String bad:new String[]{"<smses><sms","<!DOCTYPE smses><smses/>"}){
            try{xml(stream(bad),r);throw new AssertionError();}catch(Exception ok){}
        }
        assert vcf(stream("BEGIN:VCARD\nFN;CHARSET=UTF-8;ENCODING=QUOTED-PRINTABLE:=D7=90=\n=D7=91\nitem1.TEL;TYPE=CELL:tel:+972500000000\nTEL:123\nEND:VCARD\nBEGIN:VCARD\nN:Test;One;;;\nEND:VCARD\n"),r)==2;
        assert r.result.get(2).equals("אב[+972500000000, 123]");
        assert r.result.get(3).equals("One Test[]");
        System.out.println("Reader checks passed");
    }
}
