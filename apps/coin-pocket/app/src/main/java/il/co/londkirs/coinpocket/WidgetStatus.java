package il.co.londkirs.coinpocket;

enum WidgetStatus {
    WAIT("איסוף ב־10:00",""),
    READY("טרם נאסף","אסוף עכשיו"),
    DONE("נאסף היום",""),
    BUSY("בבדיקה","פרטים"),
    UNKNOWN("לא ידוע","בדוק עכשיו");

    final String title,action;
    WidgetStatus(String title,String action){this.title=title;this.action=action;}
    static WidgetStatus of(boolean open,boolean confirmed,boolean busy,boolean uncertain){
        if(open && confirmed)return DONE;
        if(busy)return BUSY;
        if(uncertain)return UNKNOWN;
        return open?READY:WAIT;
    }
    static int layout(int width,int height){
        if(width>=132 && width<258 && height>=216)return 4;
        if(width>=258 && height>=122)return 3;
        if(width>=220 && height>=92)return 2;
        return width>=102?1:0;
    }
}
