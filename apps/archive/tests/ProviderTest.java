package il.co.londkirs.archive;
import java.io.*;
import java.util.concurrent.CancellationException;
import java.nio.file.Files;

class ProviderTest {
    static class Chunks extends InputStream {
        int offset,fail;
        byte[] data;
        Chunks(byte[] data,int fail){this.data=data;this.fail=fail;}
        public int available()throws IOException{throw new IOException("available not supported");}
        public int read()throws IOException{throw new IOException("no individual reads");}
        public int read(byte[] b,int start,int len)throws IOException{
            if(offset==fail)throw new IOException("read failed: EIO /private/0500000000.xml");
            if(offset==data.length)return -1;
            int n=Math.min(73,Math.min(len,data.length-offset));
            if(fail>offset)n=Math.min(n,fail-offset);
            System.arraycopy(data,offset,b,start,n);
            offset+=n;return n;
        }
    }
    public static void main(String[] args)throws Exception{
        File file=File.createTempFile("read-test",".tmp");
        try{
            StringBuilder b=new StringBuilder("<smses>");
            for(int i=0;i<5000;i++)b.append("<sms address='Test' type='1' body='הודעה' date='1300000000000'/>");
            byte[] xml=b.append("</smses>").toString().getBytes("UTF-8");
            ImportSource src=new ImportSource();
            src.expected=xml.length;
            src.copy(file,a->new Chunks(xml,a==1?145003:-1),s->{});
            assert src.attempt==2 && src.firstBytes==145003 && !src.detect(file,true);
            assert java.util.Arrays.equals(xml,Files.readAllBytes(file.toPath()));
            try(InputStream in=new FileInputStream(file)){assert ReaderCore.xml(in,new CheckReader())[0]==5000;}
            src=new ImportSource();
            try{src.copy(file,a->new Chunks(xml,145003),s->{});throw new AssertionError();}
            catch(IOException e){
                String report=Trace.describe(src,"XML",e);
                System.out.println(report);
                assert src.attempt==3&&report.contains("EIO")&&report.contains("באותו מיקום")&&!report.contains("0500000000")&&!report.contains("private");
            }
            src=new ImportSource();src.expected=xml.length+1;
            try{src.copy(file,a->new Chunks(xml,-1),s->{});throw new AssertionError();}
            catch(EOFException e){assert src.attempt==3&&Trace.reason(e).contains("short input");}
            src=new ImportSource();
            try{src.copy(file,a->new Chunks(xml,-1),s->{if(s.bytes>3000)s.cancelled=true;});throw new AssertionError();}
            catch(CancellationException ok){assert src.attempt==1;}
            src=new ImportSource();
            try{src.copy(file,a->{throw new IOException("ENOENT");},s->{});throw new AssertionError();}
            catch(IOException e){assert src.phase==ImportSource.Phase.OPEN;}
            src=new ImportSource();
            try{src.copy(file.getParentFile(),a->new Chunks(xml,-1),s->{});throw new AssertionError();}
            catch(IOException e){assert src.phase==ImportSource.Phase.WRITE&&src.attempt==1;}
            System.out.println("Provider tests passed");
        }finally{file.delete();}
    }
}
