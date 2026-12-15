package il.co.londkirs.archive;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import static il.co.londkirs.archive.Home.*;

final class Backups {
    final Home h;
    final SharedPreferences prefs;
    Dialog dialog;
    ListView list;
    TextView status,sortButton;
    EditText search;
    List<Entry> all=new ArrayList<>(),visible=new ArrayList<>();
    int sort;
    String[] modes={"חדש לישן","ישן לחדש","גדול לקטן","קטן לגדול","שם א–ת","שם ת–א","סוג הקובץ"};
    static class Entry {
        String name;boolean cards;Uri uri;long time,size;
    }
    Backups(Home home){
        h=home;prefs=h.getSharedPreferences("folder",0);sort=prefs.getInt("sort",0);
    }
    String tree(){return prefs.getString("uri","");}
    void choose(){
        h.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|
                Intent.FLAG_GRANT_PREFIX_URI_PERMISSION),110);
    }
    void release(String old){
        if(!old.isEmpty())try{h.getContentResolver().releasePersistableUriPermission(Uri.parse(old),Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
    }
    void selected(Uri tree){
        try{h.getContentResolver().takePersistableUriPermission(tree,Intent.FLAG_GRANT_READ_URI_PERMISSION);}
        catch(SecurityException e){h.toast("לא ניתן לזכור את התיקייה. בחרו תיקייה דרך מנהל הקבצים של המערכת");return;}
        String old=tree();
        prefs.edit().putString("uri",tree.toString()).apply();
        if(!old.equals(tree.toString()))release(old);
        open();
    }
    void open(){
        if(tree().isEmpty()){choose();return;}
        if(dialog!=null)dialog.dismiss();
        dialog=new Dialog(h,android.R.style.Theme_Material_Light_NoActionBar);
        LinearLayout root=h.box(false);root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(PAPER);root.setFocusableInTouchMode(true);h.pad(root,12,8);
        LinearLayout head=h.box(true);
        head.addView(h.action("→",WHITE,TEAL,v->dialog.dismiss()));
        TextView title=h.label("  גיבויים",24,INK,true);h.fill(head,title);
        head.addView(h.action("רענון",MINT,TEAL,v->scan()));
        head.addView(h.action("⋮",PAPER,INK,v->new AlertDialog.Builder(h).setItems(
            new String[]{"בחירת תיקייה אחרת","פתיחת קובץ בודד","שכחת תיקייה"},(d,i)->{
                if(i==0)choose();
                else if(i==1){dialog.dismiss();h.pick(0);}
                else{release(tree());prefs.edit().remove("uri").apply();dialog.dismiss();h.toast("הגישה לתיקייה הוסרה. הקבצים נשארו במקומם");}
            }).show()));
        root.addView(head);
        TextView folder=h.label("קריאה בלבד  ·  "+Uri.parse(tree()).getLastPathSegment(),13,MUTE,false);
        h.pad(folder,6,10);h.line(folder);root.addView(folder);
        search=new EditText(h);search.setSingleLine();search.setHint("חיפוש בשם הקובץ");search.setTextSize(16);
        search.setBackground(h.shape(WHITE,20));h.pad(search,14,12);search.setGravity(Gravity.RIGHT);
        root.addView(search);
        LinearLayout controls=h.box(true);status=h.label("",14,MUTE,true);h.fill(controls,status);
        sortButton=h.action("מיון · "+modes[sort],PAPER,TEAL,v->new AlertDialog.Builder(h).setTitle("מיון גיבויים")
            .setSingleChoiceItems(modes,sort,(d,i)->{
                sort=i;prefs.edit().putInt("sort",sort).apply();sortButton.setText("מיון · "+modes[sort]);render();d.dismiss();
            }).show());
        controls.addView(sortButton);root.addView(controls);
        list=new ListView(h);list.setDivider(null);list.setFastScrollEnabled(true);
        root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        root.addView(h.action("בחירת תיקייה אחרת",WHITE,TEAL,v->choose()),-1,-2);
        list.setOnItemClickListener((a,v,i,id)->{Entry e=visible.get(i);dialog.dismiss();h.loadFile(e.uri,e.cards);});
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int i,int n,int a){}
            public void onTextChanged(CharSequence s,int i,int n,int a){}
            public void afterTextChanged(Editable s){render();}
        });
        dialog.setContentView(root);root.requestFocus();dialog.show();scan();
    }
    void scan(){
        Dialog current=dialog;
        all.clear();visible.clear();list.setAdapter(null);status.setText("קורא את התיקייה…");
        Uri tree=Uri.parse(tree());
        h.worker.execute(()->{
            List<Entry> entries=new ArrayList<>();
            try{
                Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));
                String[] cols={Document.COLUMN_DOCUMENT_ID,Document.COLUMN_DISPLAY_NAME,Document.COLUMN_SIZE,Document.COLUMN_LAST_MODIFIED,Document.COLUMN_MIME_TYPE};
                try(Cursor c=h.getContentResolver().query(children,cols,null,null,null)){
                    if(c==null)throw new IOException();
                    while(c.moveToNext()){
                        String n=c.getString(1);
                        if(n==null||Document.MIME_TYPE_DIR.equals(c.getString(4)))continue;
                        String lower=n.toLowerCase(Locale.ROOT);
                        if(!lower.endsWith(".xml")&&!lower.endsWith(".vcf"))continue;
                        Entry e=new Entry();e.name=n;e.cards=lower.endsWith(".vcf");
                        e.size=c.isNull(2)?-1:c.getLong(2);e.time=c.getLong(3);
                        e.uri=DocumentsContract.buildDocumentUriUsingTree(tree,c.getString(0));entries.add(e);
                    }
                }
                h.ui.post(()->{if(dialog==current&&current.isShowing()){all=entries;render();}});
            }catch(Exception ex){h.ui.post(()->{if(dialog==current&&current.isShowing())status.setText("אין גישה. בדקו את הכרטיס או בחרו תיקייה");});}
        });
    }
    void render(){
        String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);
        visible.clear();
        for(Entry e:all)if(e.name.toLowerCase(Locale.ROOT).contains(q))visible.add(e);
        visible.sort((a,b)->{
            int result=0;
            if(sort<4){
                long x=sort<2?a.time:a.size,y=sort<2?b.time:b.size;
                long missing=sort<2?0:-1;
                if(x==missing&&y!=missing)return 1;
                if(y==missing&&x!=missing)return -1;
                result=sort%2==0?Long.compare(y,x):Long.compare(x,y);
            }else if(sort==6)result=Boolean.compare(a.cards,b.cards);
            if(result!=0)return result;
            return sort==5?b.name.compareToIgnoreCase(a.name):a.name.compareToIgnoreCase(b.name);
        });
        status.setText(visible.isEmpty()?"לא נמצאו קובצי XML או VCF":visible.size()+" קבצים");
        list.setAdapter(new BaseAdapter(){
            public int getCount(){return visible.size();}
            public Entry getItem(int i){return visible.get(i);}
            public long getItemId(int i){return i;}
            public View getView(int i,View old,ViewGroup parent){
                Entry e=getItem(i);
                LinearLayout wrap=h.box(false);h.pad(wrap,0,4);
                LinearLayout row=h.box(true);row.setBackground(h.shape(WHITE,18));h.pad(row,12,13);
                TextView chip=h.label(e.cards?"VCF":"XML",14,e.cards?0xff514793:TEAL,true);
                h.pad(chip,9,12);chip.setBackground(h.shape(e.cards?0xffedeaff:MINT,14));row.addView(chip);
                LinearLayout detail=h.box(false);h.pad(detail,10,0);
                TextView name=h.label(e.name,16,INK,true);name.setMaxLines(2);name.setEllipsize(TextUtils.TruncateAt.END);
                detail.addView(name);
                String when=e.time>0?h.day.format(new Date(e.time))+"  "+h.clock.format(new Date(e.time)):"ללא תאריך";
                detail.addView(h.label(when+"  ·  "+(e.size<0?"גודל לא ידוע":android.text.format.Formatter.formatFileSize(h,e.size)),13,MUTE,false));
                h.fill(row,detail);wrap.addView(row,-1,-2);return wrap;
            }
        });
    }
}
