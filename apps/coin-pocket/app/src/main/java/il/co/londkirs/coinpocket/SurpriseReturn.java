package il.co.londkirs.coinpocket;

/** Bounded recovery after leaving a verified three-item task page. */
final class SurpriseReturn {
    String list;
    long tappedAt;
    int returns, timeouts;
    void reset(){list=null;returns=timeouts=0;}
    void tapped(String url,long now){list=url;tappedAt=now;}
    boolean retryRead(long now){
        return list!=null && now-tappedAt<45000 && timeouts++<2;
    }
    boolean shouldReturn(String url,String state,long now){
        if(list==null || url==null || returns>=3 || protectedUrl(url) || protectedUrl(list))return false;
        if("product".equals(state))return now-tappedAt>=5500;
        return ("loading".equals(state) || "timeout".equals(state)) && now-tappedAt>=14000;
    }
    static boolean protectedUrl(String url){
        return url.matches("(?i).*(login|sign-in|passport|captcha|challenge|verify|checkout|payment|/account/|/order/).*");
    }
}
