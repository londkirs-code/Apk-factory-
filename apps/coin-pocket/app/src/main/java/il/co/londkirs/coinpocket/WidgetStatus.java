package il.co.londkirs.coinpocket;

enum WidgetStatus {
    READY("נדרש לאסוף"), DONE("נאסף"), UNKNOWN("יש בעיה");

    final String title;
    WidgetStatus(String title){this.title=title;}
    static WidgetStatus of(boolean open,boolean confirmed,boolean uncertain){
        if(uncertain)return UNKNOWN;
        if(confirmed)return DONE;
        return open?READY:UNKNOWN;
    }
    static int layout(int width,int height){
        if(width>=132 && width<258 && height>=216)return 4;
        if(width>=258 && height>=122)return 3;
        if(width>=220 && height>=92)return 2;
        return width>=102?1:0;
    }
}
