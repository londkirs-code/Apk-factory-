package il.co.londkirs.coinpocket;

/** One outstanding blocking WebView request. A late answer cannot restart polling. */
final class PageRecovery {
    private int generation;
    int begin(){return ++generation;}
    boolean take(int request){
        if(request!=generation)return false;
        generation++;
        return true;
    }
    static final long LOAD_GRACE_MS=60000L;
    static final long MAX_LOAD_MS=105000L;
    private long nextReload,limit;
    private int frames,progress;
    void observe(long now,int percent,int count){
        boolean changed=percent>progress || (count>=0 && frames!=count);
        if(count>=0)frames=count;
        progress=Math.max(progress,percent);
        if(changed)nextReload=Math.min(limit,Math.max(nextReload,now+45000L));
    }
    void loading(long now){nextReload=now+LOAD_GRACE_MS;limit=now+MAX_LOAD_MS;frames=progress=0;}
    long remaining(long now){return Math.max(0,nextReload-now);}
    static boolean exhausted(int reloads,boolean refresh){
        return reloads>=(refresh?2:4);
    }
}
