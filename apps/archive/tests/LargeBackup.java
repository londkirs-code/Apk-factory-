package il.co.londkirs.archive;
import java.io.*;
import java.util.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;

class LargeBackup implements ReaderCore.Sink {
    int messages,people;
    public void sms(String k,String addr,String name,long date,int kind,String text){
        assert k.equals("s:shop42");
        assert text.equals("שלום\nA & B 🙂 <x> \ufffd");
        messages++;
    }
    public void card(String name,List<String> phones,List<String> mail,String org){
        assert name.equals("דוגמה") && phones.size()==1;
        people++;
    }
    public static void main(String[] args)throws Exception{
        Path file=Files.createTempFile("archive",".tmp");
        try{
            LargeBackup sink=new LargeBackup();
            try(Writer out=Files.newBufferedWriter(file,StandardCharsets.UTF_8)){
                out.write("\ufeff<?xml version='1.0' encoding='UTF-8' standalone='yes' ?>\n<!--file-->\n<?xml-stylesheet type='text/xsl' href='sms.xsl'?><smses count='100001'>");
                out.write("<mms><parts><part data='");
                char[] block=new char[8192];Arrays.fill(block,'A');
                for(int n=0;n<4096;n++)out.write(block);
                out.write("'/></parts></mms>\n");
                for(int n=0;n<100000;n++)out.write("<sms protocol='0' address='Shop42' date='1765948303388' type='1' body=\"שלום&#10;A &amp; B &#x1F642; &lt;x&gt; &#0;\" contact_name='(Unknown)' />\n");
                out.write("</smses>");
            }
            try(InputStream in=Files.newInputStream(file)){
                int[] results=ReaderCore.xml(in,sink);
                assert Arrays.equals(results,new int[]{100000,1,0})&&sink.messages==100000;
                System.out.println("XML bytes="+Files.size(file)+" messages="+sink.messages);
            }
            try(Writer out=Files.newBufferedWriter(file,StandardCharsets.UTF_8)){
                for(int n=0;n<100000;n++)
                    out.write("BEGIN:VCARD\r\nVERSION:3.0\r\nFN:דוגמה\r\nTEL;TYPE=CELL:0500000000\r\nPHOTO;ENCODING=b:AAAA\r\n AAAA\r\nEND:VCARD\r\n");
            }
            try(InputStream in=Files.newInputStream(file)){
                assert ReaderCore.vcf(in,sink)==100000&&sink.people==100000;
                System.out.println("VCF bytes="+Files.size(file)+" people="+sink.people);
            }
        }finally{Files.deleteIfExists(file);}
    }
}
