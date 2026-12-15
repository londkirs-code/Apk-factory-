package il.co.londkirs.archive;
import java.io.*;
import java.util.concurrent.CancellationException;

class ProviderTest {
    static class Card extends InputStream {
        int offset;
        final byte[] data;
        Card(byte[] data){this.data=data;}
        public int available()throws IOException{throw new IOException("available not supported");}
        public int read()throws IOException{throw new IOException("no individual reads");}
        public int read(byte[] b,int start,int len)throws IOException{
            if(offset>=495616&&offset<496128)throw new IOException("read failed: EIO /private/0500000000.xml");
            if(offset>=data.length)return -1;
            int n=Math.min(3011,Math.min(len,data.length-offset));
            if(offset<495616)n=Math.min(n,495616-offset);
            System.arraycopy(data,offset,b,start,n);
            offset+=n;return n;
        }
    }
    public static void main(String[] args)throws Exception{
        StringBuilder b=new StringBuilder("<smses>");
        for(int i=0;i<30000;i++)b.append("<sms address='Test' type='1' body='record-"+i+"' date='"+i+"'/>");
        byte[] xml=b.append("</smses>").toString().getBytes("UTF-8");
        ImportSource src=new ImportSource();src.expected=xml.length;
        try(BufferedInputStream in=new BufferedInputStream(src.direct(new Card(xml)))){
            assert !src.detect(in,true);
            ReaderCore.xml(in,new CheckReader());throw new AssertionError();
        }catch(IOException e){
            String report=Trace.describe(src,"XML",e);
            assert report.contains("EIO")&&report.contains("495616")&&!report.contains("0500000000")&&!report.contains("private");
        }
        Card card=new Card(xml);
        src=new ImportSource();src.expected=xml.length;
        CheckReader sink=new CheckReader();
        int n=src.rescue(card,pos->card.offset=(int)pos,sink);
        System.out.println("Recovered "+n+" of 30000, skipped "+src.skipped+" bytes");
        assert n>29980&&n<30000&&src.skipped==512;
        assert sink.result.get(n-1).endsWith("record-29999");
        int prev=-1;
        for(String s:sink.result){
            int id=Integer.parseInt(s.split("/")[2]);
            assert id>prev&&s.endsWith("record-"+id);
            prev=id;
        }
        src=new ImportSource();src.expected=xml.length;
        int prefix=src.rescue(new Card(xml),null,new CheckReader());
        assert prefix>0&&prefix<n;
        src=new ImportSource();src.expected=xml.length+1;
        try{ReaderCore.xml(src.direct(new ByteArrayInputStream(xml)),new CheckReader());throw new AssertionError();}
        catch(EOFException e){assert Trace.reason(e).contains("short input");}
        src.cancelled=true;
        try{src.direct(new Card(xml)).read();throw new AssertionError();}catch(CancellationException ok){}
        System.out.println("Direct and partial read checks passed");
    }
}
