package il.co.londkirs.archive;

import java.io.*;
import java.util.concurrent.CancellationException;

/** Sequential copy only. No available(), mark(), reset() or seek on a document provider. */
final class ImportSource {
    interface Opener { InputStream open(int attempt) throws IOException; }
    interface Listener { void update(ImportSource src); }
    enum Phase { OPEN, READ, WRITE, DETECT, PARSE, INDEX }
    Phase phase=Phase.OPEN;
    long bytes,expected=-1;
    int attempt,rows;
    volatile boolean cancelled;
    volatile InputStream active;
    IOException firstFailure;
    Phase firstPhase;
    long firstBytes;
    void check(){
        if(cancelled||Thread.currentThread().isInterrupted())throw new CancellationException();
    }
    void copy(File file,Opener opener,Listener listener)throws IOException{
        byte[] block=new byte[16384];
        for(attempt=1;attempt<=3;attempt++){
            check();
            bytes=0;
            phase=Phase.OPEN;
            listener.update(this);
            try(InputStream remote=opener.open(attempt)){
                if(remote==null)throw new FileNotFoundException("No stream");
                active=remote;
                check();
                phase=Phase.WRITE;
                try(FileOutputStream out=new FileOutputStream(file,false)){
                    int empty=0;
                    while(true){
                        check();
                        phase=Phase.READ;
                        int n=remote.read(block,0,attempt==1?block.length:4096);
                        if(n<0)break;
                        if(n==0){
                            if(++empty>4)throw new IOException("No progress");
                            continue;
                        }
                        empty=0;
                        check();
                        phase=Phase.WRITE;
                        out.write(block,0,n);
                        bytes+=n;
                        listener.update(this);
                    }
                    if(bytes==0)throw new EOFException("Empty input");
                    if(expected>0&&bytes<expected)throw new EOFException("Short input");
                    phase=Phase.WRITE;
                }
                phase=Phase.READ;
                check();
                return;
            }catch(IOException e){
                check();
                if(phase==Phase.WRITE||attempt==3)throw e;
                if(firstFailure==null){firstFailure=e;firstPhase=phase;firstBytes=bytes;}
            }finally{active=null;}
        }
    }
    boolean detect(File file,boolean hint)throws IOException{
        check();
        phase=Phase.DETECT;
        try(InputStream local=new BufferedInputStream(new FileInputStream(file))){
            for(int i=0;i<4096;i++){
                int c=local.read();
                if(c<0)break;
                if(c<=32||c==239||c==187||c==191)continue;
                if(c=='<')return false;
                if(c=='B'||c=='b')return true;
                break;
            }
        }
        return hint;
    }
}
