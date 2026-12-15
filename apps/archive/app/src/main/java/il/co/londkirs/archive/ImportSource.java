package il.co.londkirs.archive;
import java.io.*;
import java.util.concurrent.CancellationException;

final class ImportSource {
    enum Phase { OPEN, READ, PARSE, INDEX }
    Phase phase=Phase.OPEN,firstPhase;
    long bytes,expected=-1,firstBytes,skipped;
    int attempt=1,rows,broken;
    volatile boolean cancelled;
    volatile InputStream active;
    IOException firstFailure;
    void check(){
        if(cancelled||Thread.currentThread().isInterrupted())throw new CancellationException();
    }
    InputStream direct(InputStream raw){
        active=raw;
        return new FilterInputStream(raw){
            public int available(){return 0;}
            public int read()throws IOException{
                byte[] one=new byte[1];return read(one,0,1)<0?-1:one[0]&255;
            }
            public int read(byte[] b,int off,int len)throws IOException{
                if(len==0)return 0;
                check();phase=Phase.READ;
                int n=in.read(b,off,len);
                if(n==0)throw new IOException("No progress");
                if(n<0&&expected>bytes)throw new EOFException("Short input");
                if(n>0)bytes+=n;
                phase=Phase.PARSE;
                return n;
            }
        };
    }
    boolean detect(BufferedInputStream in,boolean hint)throws IOException{
        in.mark(4096);
        int c=-1;
        for(int i=0;i<4095;i++){
            c=in.read();
            if(c<0||c>32&&c!=239&&c!=187&&c!=191)break;
        }
        in.reset();
        return c=='<'?false:c=='B'||c=='b'?true:hint;
    }
    interface Seek {void to(long pos)throws IOException;}
    // Scan only intact self-closing SMS elements. Drop any element intersecting a gap.
    int rescue(InputStream raw,Seek seek,ReaderCore.Sink sink)throws IOException{
        active=raw;
        byte[] block=new byte[4096];
        ByteArrayOutputStream row=new ByteArrayOutputStream();
        byte[] start={'<','s','m','s'};
        int matched=0,quote=0,prev=0,ok=0,errors=0;
        boolean capture=false;
        while(true){
            check();phase=Phase.READ;
            int n;
            try{
                n=raw.read(block,0,block.length);
                if(n<0&&bytes<expected)throw new EOFException("Short input");
                if(n<0)break;
                if(n==0)throw new IOException("No progress");
            }catch(IOException ex){
                check();
                if(firstFailure==null){firstFailure=ex;firstBytes=bytes;firstPhase=phase;}
                if(capture)broken++;
                matched=quote=prev=0;capture=false;row.reset();
                if(seek==null||++errors>64||expected<=bytes)break;
                long next=Math.min(expected,bytes+(errors<=8?512:4096));
                try{seek.to(next);}catch(IOException noSeek){break;}
                skipped+=next-bytes;bytes=next;
                if(bytes>=expected)break;
                continue;
            }
            errors=0;bytes+=n;phase=Phase.PARSE;
            for(int i=0;i<n;i++){
                int c=block[i]&255;
                if(c=='<'){
                    if(capture)broken++;
                    capture=false;row.reset();quote=0;matched=1;continue;
                }
                if(!capture){
                    if(matched==4&&c<=32){capture=true;row.write(start);matched=0;}
                    else{matched=matched>0&&matched<4&&start[matched]==c?matched+1:0;continue;}
                }
                row.write(c);
                if(row.size()>2000000){broken++;capture=false;row.reset();continue;}
                if(quote!=0){if(c==quote)quote=0;}
                else if(c=='\''||c=='"')quote=c;
                else if(c=='>'){
                    if(prev=='/'){
                        String s="<smses>"+row.toString("UTF-8")+"</smses>";
                        try{
                            int[] a=new SmsXml(new ByteArrayInputStream(s.getBytes("UTF-8")),sink).read();
                            ok+=a[0];broken+=a[2];
                        }catch(SmsXml.FormatError bad){broken++;}
                    }else broken++;
                    capture=false;row.reset();
                }
                prev=c;
            }
        }
        if(capture)broken++;
        return ok;
    }
}
