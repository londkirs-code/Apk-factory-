package il.co.londkirs.archive;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.text.style.BackgroundColorSpan;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;

public class Home extends Activity {
    static final int INK=0xff142f35,TEAL=0xff00675e,MUTE=0xff536c71,
        PAPER=0xfff4f8f8,WHITE=Color.WHITE,MINT=0xffd4f5e9;
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    final Handler ui=new Handler(Looper.getMainLooper());
    final SimpleDateFormat day=new SimpleDateFormat("d MMM yyyy",new Locale("he","IL")),
        clock=new SimpleDateFormat("HH:mm",Locale.US);
    Vault vault;
    ListView list;
    EditText search;
    TextView summary;
    LinearLayout root,empty;
    Cursor cursor;
    int page,previous,first,top,generation;
    String key="",title="",addr="",lastQuery="",term="";
    long target;
    AlertDialog waiting;
    Runnable refresh=()->reload(false);
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    void pad(View v,int h,int y){v.setPadding(dp(h),dp(y),dp(h),dp(y));}
    GradientDrawable shape(int color,int radius){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;
    }
    LinearLayout box(boolean horizontal){
        LinearLayout v=new LinearLayout(this);v.setOrientation(horizontal?0:1);
        if(horizontal)v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }
    TextView label(CharSequence s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",0));
        return t;
    }
    void fill(LinearLayout parent,View v){
        parent.addView(v,new LinearLayout.LayoutParams(0,-2,1));
    }
    TextView action(String s,int bg,int color,View.OnClickListener click){
        TextView v=label(s,15,color,true);v.setGravity(Gravity.CENTER);pad(v,14,10);
        v.setMinHeight(dp(48));v.setMinWidth(dp(48));
        v.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x22006655),shape(bg,18),null));
        v.setOnClickListener(click);v.setFocusable(true);return v;
    }
    TextView face(String name){
        String initial=name.isEmpty()?"?":name.substring(0,name.offsetByCodePoints(0,1)).toUpperCase(Locale.ROOT);
        if(name.matches("[+0-9 ().-]+"))initial="#";
        int index=(name.hashCode()&0x7fffffff)%4;
        TextView t=label(initial,20,new int[]{TEAL,0xff514793,0xff924624,0xff215884}[index],true);
        t.setBackground(shape(new int[]{MINT,0xffedeaff,0xffffecdc,0xffe0efff}[index],28));
        t.setGravity(Gravity.CENTER);t.setLayoutParams(new LinearLayout.LayoutParams(dp(46),dp(46)));
        return t;
    }
    void line(TextView v){v.setSingleLine();v.setEllipsize(TextUtils.TruncateAt.END);}
    String phone(String a){return a.matches("[+0-9 ().-]+")?"\u200e"+a+"\u200e":a;}
    public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setStatusBarColor(PAPER);getWindow().setNavigationBarColor(TEAL);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        vault=new Vault(this);show(0,false);
        if(state==null)incoming(getIntent());
    }
    void show(int p,boolean restore){
        generation++;ui.removeCallbacks(refresh);
        if(cursor!=null){cursor.close();cursor=null;}
        page=p;term=restore?lastQuery:"";
        root=box(false);root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);root.setBackgroundColor(PAPER);
        root.setFocusableInTouchMode(true);
        LinearLayout header=box(true);pad(header,12,9);
        if(p==2){
            TextView back=action("→",WHITE,TEAL,v->onBackPressed());back.setTextSize(23);back.setContentDescription("חזרה");
            header.addView(back);
            LinearLayout who=box(false);pad(who,10,0);
            TextView name=label(phone(title),19,INK,true);line(name);who.addView(name);
            if(!addr.equals(title))who.addView(label(phone(addr),13,MUTE,false));
            who.setOnClickListener(v->copy(addr));fill(header,who);
            header.addView(action("שתף",MINT,TEAL,v->export()));
        }else{
            TextView heading=label(p==0?"שיחות":"אנשי קשר",27,INK,true);pad(heading,5,0);fill(header,heading);
            header.addView(action("＋  ייבוא",TEAL,WHITE,v->imports()));
            TextView more=action("⋮",PAPER,INK,v->options());more.setTextSize(21);more.setContentDescription("אפשרויות");
            header.addView(more);
        }
        root.addView(header);
        LinearLayout bar=box(true);bar.setBackground(shape(WHITE,24));pad(bar,6,0);
        search=new EditText(this);search.setBackground(null);search.setSingleLine();search.setTextSize(16);
        search.setTextColor(INK);search.setHintTextColor(MUTE);pad(search,12,10);
        search.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        search.setHint(p==2?"חיפוש בשיחה":p==1?"שם, טלפון או דוא״ל":"חיפוש לפי שם, מספר או הודעה");
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);search.setText(term);
        search.setSelection(term.length());fill(bar,search);
        TextView clear=action("×",WHITE,MUTE,v->{search.setText("");hideKeys();});
        clear.setContentDescription("ניקוי חיפוש");clear.setTextSize(20);bar.addView(clear);
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.setMargins(dp(14),0,dp(14),0);root.addView(bar,bp);
        search.setOnEditorActionListener((v,id,e)->{hideKeys();return true;});
        summary=label("",13,MUTE,true);pad(summary,20,8);root.addView(summary);
        list=new ListView(this);list.setDivider(null);list.setFastScrollEnabled(true);
        list.setClipToPadding(false);pad(list,p==2?10:12,4);
        list.setSelector(new ColorDrawable(0x1800675e));list.setDrawSelectorOnTop(true);
        root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        empty=box(false);empty.setGravity(Gravity.CENTER);pad(empty,24,0);empty.setVisibility(View.GONE);
        root.addView(empty,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout nav=box(true);pad(nav,10,6);nav.setBackgroundColor(WHITE);
        if(p!=2){
            fill(nav,action("שיחות",p==0?MINT:WHITE,p==0?TEAL:MUTE,v->{if(page!=0)show(0,false);else list.setSelection(0);}));
            fill(nav,action("אנשי קשר",p==1?MINT:WHITE,p==1?TEAL:MUTE,v->{if(page!=1)show(1,false);else list.setSelection(0);}));
        }else{
            fill(nav,action("↑  להתחלה",WHITE,TEAL,v->list.setSelection(0)));
            fill(nav,action("↓  לסוף",MINT,TEAL,v->list.setSelection(Math.max(0,list.getCount()-1))));
        }
        root.addView(nav);setContentView(root);root.requestFocus();
        list.setOnItemClickListener((a,v,i,id)->select(i));
        list.setOnItemLongClickListener((a,v,i,id)->{select(i);return true;});
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(Editable s){
                generation++;target=0;ui.removeCallbacks(refresh);ui.postDelayed(refresh,230);
            }
        });
        reload(restore);
    }
    void hideKeys(){
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(),0);
        root.requestFocus();
    }
    void reload(boolean restore){
        int token=++generation,p=page;
        String q=search.getText().toString().trim(),k=key;
        long jump=target;
        summary.setText("טוען…");
        worker.execute(()->{
            Cursor c=vault.query(p,k,q);
            int pos=-1;
            if(jump!=0){
                try(Cursor rank=vault.getReadableDatabase().rawQuery("SELECT count(*) FROM msg WHERE k=? AND (t<(SELECT t FROM msg WHERE _id=?) OR (t=(SELECT t FROM msg WHERE _id=?) AND _id<?))",
                    new String[]{k,""+jump,""+jump,""+jump})){
                    rank.moveToFirst();pos=rank.getInt(0);
                }
            }
            int index=pos;
            ui.post(()->{
                if(token!=generation||isDestroyed()){c.close();return;}
                Cursor old=cursor;cursor=c;term=q;
                int n=c.getCount();
                summary.setText(n+(!q.isEmpty()?" תוצאות":p==0?" שיחות":p==1?" אנשי קשר":" הודעות"));
                list.setAdapter(new Rows(c));if(old!=null)old.close();
                list.setVisibility(n>0?View.VISIBLE:View.GONE);
                empty.setVisibility(n>0?View.GONE:View.VISIBLE);
                if(n==0)welcome();
                else if(restore)list.setSelectionFromTop(first,top);
                else if(index>=0)list.setSelectionFromTop(index,dp(88));
                else if(p==2&&q.isEmpty())list.setSelection(n-1);
            });
        });
    }
    void welcome(){
        empty.removeAllViews();
        boolean find=!term.isEmpty();
        ImageView icon=new ImageView(this);icon.setImageResource(R.drawable.archive);
        empty.addView(icon,dp(70),dp(70));
        TextView h=label(find?"לא נמצאו תוצאות":page==0?"כל השיחות במקום אחד":"ספר הטלפונים שלך",22,INK,true);
        pad(h,0,10);h.setGravity(Gravity.CENTER);empty.addView(h);
        TextView sub=label(find?"כדאי לנסות חלק מהשם או מהמספר":page==0?"בחרו גיבוי XML של SMS Backup & Restore.\nאפשר להוסיף קובץ VCF לזיהוי השמות.":"בחרו קובץ VCF להצגת אנשי קשר ושיוך שמות לשיחות.",15,MUTE,false);
        sub.setGravity(Gravity.CENTER);pad(sub,0,12);empty.addView(sub);
        empty.addView(action(find?"ניקוי חיפוש":page==0?"פתיחת גיבוי SMS":"פתיחת קובץ VCF",TEAL,WHITE,v->{if(find)search.setText("");else pick(page);}));
        if(!find){TextView t=label("המידע נשמר במכשיר בלבד",13,TEAL,true);pad(t,0,16);empty.addView(t);}
    }
    CharSequence mark(String s){
        if(term.isEmpty())return s;
        SpannableString span=new SpannableString(s);
        for(int i=0;i<=s.length()-term.length();i++)
            if(s.regionMatches(true,i,term,0,term.length())){
                span.setSpan(new BackgroundColorSpan(0xffffdf83),i,i+term.length(),33);i+=term.length()-1;
            }
        return span;
    }
    static String direction(int type){
        switch(type){case 1:return "";case 2:return "אני";case 3:return "טיוטה";case 4:return "בתהליך שליחה";case 5:return "שליחה נכשלה";case 6:return "ממתינה לשליחה";default:return "סוג לא ידוע";}
    }
    class Rows extends BaseAdapter{
        final Cursor c;
        Rows(Cursor c){this.c=c;}
        public int getCount(){return c.isClosed()?0:c.getCount();}
        public Object getItem(int i){return i;}
        public long getItemId(int i){return i;}
        public View getView(int i,View recycled,ViewGroup parent){
            c.moveToPosition(i);
            LinearLayout wrap=box(false);pad(wrap,0,3);
            if(page==2){
                long time=c.getLong(2);String d=day.format(new Date(time));
                boolean divider=i==0;
                if(i>0){c.moveToPrevious();divider=!day.format(new Date(c.getLong(2))).equals(d);c.moveToPosition(i);}
                if(divider){
                    TextView date=label(d,13,MUTE,true);date.setGravity(Gravity.CENTER);pad(date,0,9);wrap.addView(date,-1,-2);
                }
                int type=c.getInt(3);
                boolean mine=type>=2&&type<=6;
                LinearLayout bubble=box(false);pad(bubble,14,9);
                bubble.setBackground(shape(c.getLong(0)==target?0xffffedbb:mine?MINT:WHITE,19));
                TextView body=label(mark(c.getString(1)),17,INK,false);
                body.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG_RTL);
                body.setLineSpacing(dp(2),1);bubble.addView(body);
                TextView meta=label((type==1?"":direction(type)+"  ·  ")+clock.format(new Date(time)),12,type==5?0xffaa3821:MUTE,false);
                meta.setPadding(0,dp(4),0,0);bubble.addView(meta);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);
                lp.gravity=mine?Gravity.RIGHT:Gravity.LEFT;
                lp.setMargins(mine?dp(40):0,0,mine?0:dp(40),0);wrap.addView(bubble,lp);
            }else{
                LinearLayout row=box(true);row.setBackground(shape(WHITE,19));pad(row,12,13);
                String n=c.getString(1),a=c.getString(2);
                if(n.isEmpty())n=!a.isEmpty()?a.split("\n")[0]:c.getString(3);
                row.addView(face(n));
                LinearLayout body=box(false);pad(body,10,0);
                LinearLayout head=box(true);
                TextView name=label(mark(phone(n)),17,INK,true);line(name);fill(head,name);
                if(page==0)head.addView(label(day.format(new Date(c.getLong(3))),12,TEAL,false));
                body.addView(head);
                String preview;
                if(page==1)preview=a.isEmpty()?c.getString(3):phone(a.split("\n")[0]);
                else{
                    String who=direction(c.getInt(4));
                    preview=(who.isEmpty()?"":who+" · ")+c.getString(5).replace('\n',' ');
                }
                TextView t=label(mark(preview),14,MUTE,false);line(t);t.setPadding(0,dp(4),0,0);body.addView(t);
                if(page==0){
                    int total=c.getInt(7);
                    body.addView(label((a.equals(n)?"":phone(a)+"   ·   ")+(total==0?"מעבר להודעה":total+" הודעות"),12,TEAL,false));
                }
                fill(row,body);wrap.addView(row,-1,-2);
            }
            return wrap;
        }
    }
    void open(String k,String n,String a,long jump){
        hideKeys();previous=page;lastQuery=term;first=list.getFirstVisiblePosition();
        top=list.getChildCount()==0?0:list.getChildAt(0).getTop()-list.getPaddingTop();
        key=k;title=n;addr=a;target=jump;show(2,false);
    }
    public void onBackPressed(){
        if(search.length()!=0){search.setText("");hideKeys();}
        else if(page==2){target=0;show(previous,true);}
        else if(page==1)show(0,false);
        else super.onBackPressed();
    }
    void select(int pos){
        if(cursor==null||!cursor.moveToPosition(pos))return;
        if(page==0){
            open(cursor.getString(6),cursor.getString(1),cursor.getString(2),cursor.getInt(7)==0?cursor.getLong(0):0);
        }else if(page==1){
            String n=cursor.getString(1),tel=cursor.getString(2),mail=cursor.getString(3),org=cursor.getString(4);
            String details=(n+"\n"+(org.equals(n)?"":org+"\n")+tel+"\n"+mail).trim();
            LinearLayout layout=box(false);pad(layout,20,8);
            if(!org.isEmpty()&&!org.equals(n))layout.addView(label(org,16,MUTE,false));
            for(String num:tel.split("\n")){
                if(num.isEmpty())continue;
                String k=ReaderCore.key(num);
                String[] thread=vault.thread(k);
                TextView number=label(phone(num),18,INK,true);pad(number,0,8);number.setTextIsSelectable(true);layout.addView(number);
                if(thread!=null)layout.addView(action("פתיחת שיחה",MINT,TEAL,v->{
                    ((AlertDialog)v.getTag()).dismiss();open(k,thread[0],thread[1],0);
                }));
            }
            if(!mail.isEmpty()){TextView email=label(mail,16,MUTE,false);email.setTextIsSelectable(true);layout.addView(email);}
            ScrollView scroll=new ScrollView(this);scroll.addView(layout);
            AlertDialog dialog=new AlertDialog.Builder(this).setTitle(n.isEmpty()?"פרטי איש קשר":n).setView(scroll)
                .setPositiveButton("שיתוף",(d,i)->share(details)).setNeutralButton("העתקה",(d,i)->copy(details)).setNegativeButton("סגירה",null).show();
            for(int i=0;i<layout.getChildCount();i++)layout.getChildAt(i).setTag(dialog);
        }else{
            String body=cursor.getString(1);
            Date date=new Date(cursor.getLong(2));
            TextView t=label(body,17,INK,false);pad(t,22,14);t.setTextIsSelectable(true);
            android.text.util.Linkify.addLinks(t,android.text.util.Linkify.WEB_URLS);
            ScrollView view=new ScrollView(this);view.addView(t);
            new AlertDialog.Builder(this).setTitle(day.format(date)+"  ·  "+clock.format(date)).setView(view)
                .setPositiveButton("שיתוף",(d,i)->share(body)).setNeutralButton("העתקה",(d,i)->copy(body)).setNegativeButton("סגירה",null).show();
        }
    }
    void copy(String s){
        ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("טקסט",s));toast("הועתק");
    }
    void share(String s){
        startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,s),"שיתוף"));
    }
    void export(){
        new AlertDialog.Builder(this).setTitle("שיתוף השיחה המלאה").setMessage("קובץ הטקסט יכלול את כל ההודעות בשיחה, גם אם החיפוש פעיל, עם שמות ותאריכים.")
            .setNegativeButton("ביטול",null).setPositiveButton("הכנת קובץ",(d,i)->{
                busy("מכין את השיחה…");
                String k=key,n=title,a=addr;
                worker.execute(()->{
                    try{
                        File dir=new File(getCacheDir(),"share");dir.mkdirs();
                        File[] old=dir.listFiles();
                        if(old!=null)for(File f:old)if(f.lastModified()<System.currentTimeMillis()-86400000L)f.delete();
                        File file=new File(dir,"SMS-"+UUID.randomUUID()+".txt");
                        SimpleDateFormat fmt=new SimpleDateFormat("dd/MM/yyyy HH:mm:ss",Locale.US);
                        try(Writer w=new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file),"UTF-8"));Cursor c=vault.query(2,k,"")){
                            w.write("\ufeff"+n+"  "+a+"\n\n");
                            while(c.moveToNext()){
                                String who=c.getInt(3)==1?n:direction(c.getInt(3));
                                w.write(fmt.format(new Date(c.getLong(2)))+"  "+who+"\n"+c.getString(1)+"\n\n");
                            }
                        }
                        Uri uri=androidx.core.content.FileProvider.getUriForFile(this,getPackageName()+".share",file);
                        ui.post(()->{
                            if(isDestroyed())return;
                            waiting.dismiss();
                            startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
                                .putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),"שיתוף השיחה"));
                        });
                    }catch(Exception e){failure("לא ניתן להכין את הקובץ לשיתוף");}
                });
            }).show();
    }
    void imports(){
        new AlertDialog.Builder(this).setTitle("ייבוא מהמכשיר").setItems(new String[]{"שיחות SMS  ·  XML","אנשי קשר  ·  VCF"},(d,i)->pick(i)).show();
    }
    void pick(int mode){
        new AlertDialog.Builder(this).setTitle(mode==0?"פתיחת גיבוי הודעות":"פתיחת ספר טלפונים")
            .setMessage(mode==0?"ייבוא מוצלח יחליף את השיחות באפליקציה. אנשי הקשר יישמרו. קובץ המקור וההודעות בטלפון לא ישתנו.":"ייבוא מוצלח יחליף את רשימת אנשי הקשר בארכיון ויעדכן את שמות השיחות. אנשי הקשר בטלפון לא ישתנו.")
            .setPositiveButton("בחירת קובץ",(d,i)->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),100+mode))
            .setNegativeButton("ביטול",null).show();
    }
    void busy(String s){
        waiting=new AlertDialog.Builder(this).setTitle("ארכיון שיחות").setMessage(s).setCancelable(false).show();
    }
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    void failure(String s){
        ui.post(()->{
            if(isDestroyed())return;
            waiting.dismiss();new AlertDialog.Builder(this).setMessage(s).setPositiveButton("סגירה",null).show();
        });
    }
    protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);
        incoming(intent);
    }
    void incoming(Intent intent){
        if(intent==null)return;
        boolean send=Intent.ACTION_SEND.equals(intent.getAction());
        if(!send&&!Intent.ACTION_VIEW.equals(intent.getAction()))return;
        Uri uri;
        try{uri=send?(Uri)intent.getParcelableExtra(Intent.EXTRA_STREAM):intent.getData();}
        catch(RuntimeException bad){toast("לא ניתן לפתוח את הקובץ");return;}
        if(uri==null||!("content".equals(uri.getScheme())||"file".equals(uri.getScheme()))){
            toast("יש לבחור קובץ ממנהל הקבצים");return;
        }
        if(waiting!=null&&waiting.isShowing()){toast("מתבצע ייבוא. נסו שוב בסיום");return;}
        String type=intent.getType()==null?"":intent.getType().toLowerCase(Locale.ROOT);
        boolean cards=type.contains("vcard")||type.contains("vcf")||type.equals("text/directory")||
            uri.toString().toLowerCase(Locale.ROOT).endsWith(".vcf");
        new AlertDialog.Builder(this).setTitle("פתיחה בארכיון שיחות")
            .setMessage("סוג הקובץ יזוהה אוטומטית. ייבוא XML יחליף את השיחות בארכיון וייבוא VCF יחליף את אנשי הקשר בארכיון. הקובץ המקורי יישמר.")
            .setPositiveButton("פתיחה",(d,i)->loadFile(uri,cards)).setNegativeButton("ביטול",null).show();
    }
    protected void onActivityResult(int code,int status,Intent data){
        super.onActivityResult(code,status,data);
        if(status==RESULT_OK&&data!=null&&data.getData()!=null&&(code==100||code==101))
            loadFile(data.getData(),code==101);
    }
    InputStream provider(Uri uri,int attempt)throws IOException{
        ContentResolver resolver=getContentResolver();
        if(attempt==2&&"content".equals(uri.getScheme())){
            ParcelFileDescriptor fd=resolver.openFileDescriptor(uri,"r");
            return fd==null?null:new ParcelFileDescriptor.AutoCloseInputStream(fd);
        }
        return resolver.openInputStream(uri);
    }
    long declaredSize(Uri uri){
        if("file".equals(uri.getScheme()))return new File(uri.getPath()).length();
        try(Cursor c=getContentResolver().query(uri,new String[]{android.provider.OpenableColumns.SIZE},null,null,null)){
            if(c!=null&&c.moveToFirst()&&!c.isNull(0))return c.getLong(0);
        }catch(RuntimeException ignored){}
        return -1;
    }
    String lastReport="";
    void report(String message){
        lastReport=message;
        TextView text=label(message,15,INK,false);pad(text,20,12);text.setTextIsSelectable(true);
        ScrollView view=new ScrollView(this);view.addView(text);
        new AlertDialog.Builder(this).setTitle("אבחון ייבוא").setView(view)
            .setPositiveButton("העתקת דוח",(d,i)->copy(message))
            .setNeutralButton("בדיקה עצמית",(d,i)->selfTest())
            .setNegativeButton("סגירה",null).show();
    }
    void loadFile(Uri uri,boolean hint){
        hideKeys();
        waiting=new AlertDialog.Builder(this).setTitle("ייבוא לארכיון").setMessage("בודק גישה לקובץ…")
            .setNegativeButton("ביטול",null).setCancelable(false).show();
        android.widget.Button cancel=waiting.getButton(AlertDialog.BUTTON_NEGATIVE);
        ImportSource src=new ImportSource();
        cancel.setOnClickListener(v->{
            src.cancelled=true;cancel.setEnabled(false);waiting.setMessage("מבטל…");
            InputStream open=src.active;
            if(open!=null)new Thread(()->{try{open.close();}catch(IOException ignored){}}).start();
        });
        worker.execute(()->{
            File file=null;
            String kind=hint?"VCF":"XML";
            long[] tick={0};
            try{
                if("file".equals(uri.getScheme())){
                    String path=new File(uri.getPath()).getCanonicalPath();
                    if(!path.startsWith("/storage/"))throw new SecurityException();
                }
                src.expected=declaredSize(uri);
                src.phase=ImportSource.Phase.WRITE;
                file=File.createTempFile("reading-", ".tmp",getCacheDir());
                src.copy(file,a->provider(uri,a),s->{
                    long now=SystemClock.elapsedRealtime();
                    if(s.bytes!=0&&now-tick[0]<160)return;
                    tick[0]=now;
                    String progress=(s.attempt>1?"ניסיון נוסף "+s.attempt+" מתוך 3\n":"")+
                        String.format(Locale.US,"שלב 1 מתוך 3 · מעתיק לאחסון פנימי\n%.2f MB",s.bytes/1048576.0)+
                        (s.expected>0?"  ·  "+(100*s.bytes/s.expected)+"%":"");
                    ui.post(()->{if(!isDestroyed()&&!src.cancelled)waiting.setMessage(progress);});
                });
                boolean cards=src.detect(file,hint);
                kind=cards?"VCF":"XML";
                src.phase=ImportSource.Phase.PARSE;
                ui.post(()->{if(!isDestroyed())waiting.setMessage("שלב 2 מתוך 3 · קורא את העותק המקומי");});
                FileInputStream local=new FileInputStream(file);
                String msg;
                try{
                    msg=vault.load(local,cards,num->{
                        src.check();
                        if(num<0){
                            src.phase=ImportSource.Phase.INDEX;
                            ui.post(()->{if(!isDestroyed()){
                                cancel.setEnabled(false);
                                waiting.setMessage("שלב 3 מתוך 3 · מסדר שיחות ומתאים שמות");
                            }});
                        }else{
                            src.rows=num;
                            if(num%100!=0)return;
                            long now=SystemClock.elapsedRealtime();
                            if(now-tick[0]<160)return;
                            tick[0]=now;
                            ui.post(()->{if(!isDestroyed()&&!src.cancelled)waiting.setMessage("שלב 2 מתוך 3 · נקראו "+num+" רשומות");});
                        }
                    });
                }finally{try{local.close();}catch(IOException ignored){}}
                String summary=msg+"\n"+diagnosis(src,kind,null);
                ui.post(()->{
                    if(isDestroyed())return;
                    waiting.dismiss();target=0;show(cards?1:0,false);
                    lastReport=summary;
                    toast(msg+(src.attempt>1?"\nהקריאה הצליחה בניסיון "+src.attempt:""));
                });
            }catch(Exception e){
                String info=diagnosis(src,kind,e);
                ui.post(()->{
                    if(isDestroyed())return;
                    waiting.dismiss();
                    if(src.cancelled||e instanceof CancellationException)toast("הייבוא בוטל. המידע הקודם נשמר");
                    else report(info);
                });
            }finally{if(file!=null)file.delete();}
        });
    }
    String diagnosis(ImportSource src,String kind,Exception e){
        String headline="";
        if(e!=null){
            if(e instanceof SmsXml.FormatError)headline=e.getMessage();
            else if("Incomplete vCard".equals(e.getMessage()))headline="כרטיס איש קשר נקטע לפני סוף הקובץ";
            else if(e instanceof android.database.sqlite.SQLiteFullException||Trace.reason(e).contains("ENOSPC"))
                headline="אין מספיק מקום פנוי באחסון הפנימי.";
            else if(e instanceof android.database.sqlite.SQLiteException)headline="התקלה בשמירה במסד הנתונים.";
            else if(e instanceof SecurityException||src.phase==ImportSource.Phase.OPEN)headline="לא ניתן לפתוח את הקובץ. בחרו אותו מחדש דרך ייבוא.";
            else if(src.phase==ImportSource.Phase.READ)headline="קריאת קובץ המקור לא הושלמה. נסו להעתיק אותו לתיקיית ההורדות באחסון הפנימי ולפתוח משם.";
            else if(src.phase==ImportSource.Phase.WRITE)headline="כתיבת העותק הזמני לאחסון הפנימי נכשלה.";
            else headline="ההעתקה הסתיימה. התקלה אירעה בעיבוד העותק הפנימי.";
            headline+="\nהמידע הקודם נשמר.\n";
        }
        return headline+Trace.describe(src,kind,e)+"\nAndroid "+Build.VERSION.SDK_INT+" · גרסה 1.2"+
            "\nמקום פנוי פנימי (MB) "+getCacheDir().getUsableSpace()/1048576;
    }
    void selfTest(){
        busy("בודק העתקה, פענוח ושמירה של 10,000 הודעות לדוגמה…");
        String previous=lastReport;
        worker.execute(()->{
            File test=null,tmp=null;
            String result;
            ImportSource src=new ImportSource();
            try(Vault isolated=new Vault(this,null)){
                File dir=new File(getCacheDir(),"share");dir.mkdirs();
                test=File.createTempFile("demo-", ".xml",dir);
                tmp=File.createTempFile("check-", ".tmp",getCacheDir());
                try(Writer out=new BufferedWriter(new OutputStreamWriter(new FileOutputStream(test),"UTF-8"))){
                    out.write("<smses>");
                    for(int i=0;i<10000;i++)out.write("<sms address='Test"+(i%100)+"' date='"+(1700000000000L+i)+"' type='1' body='הודעת בדיקה &#10; &amp; שלום'/>");
                    out.write("</smses>");
                }
                Uri demo=androidx.core.content.FileProvider.getUriForFile(this,getPackageName()+".share",test);
                src.expected=test.length();
                src.copy(tmp,a->provider(demo,a),s->{});
                if(src.detect(tmp,false))throw new IOException("Unexpected type");
                src.phase=ImportSource.Phase.PARSE;
                try(InputStream in=new FileInputStream(tmp)){
                    isolated.load(in,false,n->{if(n>=0)src.rows=n;else src.phase=ImportSource.Phase.INDEX;});
                }
                try(Cursor c=isolated.query(0,"","")){
                    if(c.getCount()!=100||src.rows!=10000)throw new IOException("Count mismatch");
                }
                result="בדיקה פנימית עברה · 10,000 הודעות ב־100 שיחות.\nהבדיקה משתמשת באחסון הפנימי בלבד.";
            }catch(Exception e){result="הבדיקה הפנימית נכשלה\n"+Trace.describe(src,"XML",e);}
            finally{if(test!=null)test.delete();if(tmp!=null)tmp.delete();}
            String full=result+(previous.isEmpty()?"":"\n\n"+previous);
            ui.post(()->{if(!isDestroyed()){waiting.dismiss();report(full);lastReport=previous;}});
        });
    }
    void options(){
        new AlertDialog.Builder(this).setTitle("ארכיון שיחות  ·  1.2")
            .setMessage("המידע נשמר באפליקציה בלבד. אפשר לייבא את הקבצים בכל סדר. שם ב־VCF מקבל עדיפות כשיש התאמה חד־משמעית למספר. לחיצה על הודעה מאפשרת העתקה ושיתוף.")
            .setNeutralButton("אבחון ייבוא",(d,i)->{if(lastReport.isEmpty())selfTest();else report(lastReport);})
            .setPositiveButton("סגירה",null).setNegativeButton("ניקוי הארכיון",(d,i)->
                new AlertDialog.Builder(this).setTitle("למחוק את כל הנתונים שיובאו?").setMessage("השיחות, אנשי הקשר וקובצי השיתוף הזמניים יוסרו מהאפליקציה. קובצי המקור יישמרו.")
                .setNegativeButton("ביטול",null).setPositiveButton("מחיקה",(x,y)->{
                    busy("מנקה…");
                    worker.execute(()->{
                        android.database.sqlite.SQLiteDatabase db=vault.getWritableDatabase();
                        db.beginTransaction();
                        try{
                            for(String table:new String[]{"msg","phone","person","thread"})db.delete(table,null,null);
                            db.setTransactionSuccessful();
                        }finally{db.endTransaction();}
                        File[] files=new File(getCacheDir(),"share").listFiles();
                        if(files!=null)for(File f:files)f.delete();
                        ui.post(()->{if(!isDestroyed()){waiting.dismiss();show(0,false);}});
                    });
                }).show()).show();
    }
    protected void onDestroy(){
        generation++;ui.removeCallbacksAndMessages(null);
        if(cursor!=null)cursor.close();
        if(waiting!=null)waiting.dismiss();
        worker.execute(vault::close);worker.shutdown();
        super.onDestroy();
    }
}
