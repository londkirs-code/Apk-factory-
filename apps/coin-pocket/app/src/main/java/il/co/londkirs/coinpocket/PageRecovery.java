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
    static final long LOAD_GRACE_MS=35000L;
    private long nextReload;
    void loading(long now){nextReload=now+LOAD_GRACE_MS;}
    long remaining(long now){return Math.max(0,nextReload-now);}
    static boolean exhausted(int reloads,boolean refresh){
        return reloads>=(refresh?2:4);
    }
}
