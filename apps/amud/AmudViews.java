package il.co.londkirs.amud;

import android.app.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Build;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.json.JSONObject;

/** Native components shared by the phone and compact keypad layouts. */
abstract class AmudViews extends Activity {
 static final int WHITE=Color.WHITE, ROYAL=0xff2859d9, MATCH=-1, WRAP=-2;
 int bg,ink,muted,card,green,blue,gold,purple,red,tint,mint,line,scale,spacing,width;
 boolean dark,tiny,animate;
 Typeface torah;
 Bitmap volume,atlas;
 final HashMap<String,Bitmap> icons=new HashMap<>();
 LinearLayout body,root;
 ScrollView scroll;
 TextView title,sub;

 int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
 Bitmap asset(String name){
  try(InputStream stream=getAssets().open(name)){return BitmapFactory.decodeStream(stream);}
  catch(IOException ex){throw new IllegalStateException(ex);}
 }
 void palette(JSONObject state){
  if(atlas==null){
   atlas=asset("icons.png");
   volume=asset("volume.png");
   torah=Typeface.createFromAsset(getAssets(),"torah.ttf");
   String[] names="book grid list lib gear left right down up tick add minus close note search repeat cal clock target chart star moon cloud key info flag mark more expand file trash filter sun".split(" ");
   for(int i=0;i<names.length;i++)icons.put(names[i],Bitmap.createBitmap(atlas,72*i,0,72,72));
  }
  width=Math.round(getResources().getDisplayMetrics().widthPixels/getResources().getDisplayMetrics().density);
  tiny=width<300||getResources().getDisplayMetrics().heightPixels<dp(420);
  dark=state.optBoolean("autoTheme")?(getResources().getConfiguration().uiMode&48)==32:state.optBoolean("dark");
  animate=state.optBoolean("animate",true);
  scale=state.optInt("large")==3?3:0;
  spacing=tiny?5:state.optInt("density",1)==0?14:state.optInt("density",1)==2?6:10;
  bg=dark?0xff0c1322:0xfff5f7fb;
  card=dark?0xff162034:WHITE;
  ink=dark?0xfff1f5f9:0xff14213d;
  muted=dark?0xffafc0da:0xff576984;
  line=dark?0xff30415e:0xffdfe6f1;
  blue=dark?0xff88b4ff:ROYAL;
  green=dark?0xff54d9b1:0xff087b64;
  purple=dark?0xffc8a6ff:0xff7950bd;
  gold=dark?0xffffd16e:0xff98600b;
  red=dark?0xffff91a0:0xffba4053;
  tint=dark?0xff20365d:0xffeaf1ff;
  mint=dark?0xff143b39:0xffe5f7f0;
  setTheme(dark?android.R.style.Theme_Holo_NoActionBar:android.R.style.Theme_Holo_Light_NoActionBar);
  if(Build.VERSION.SDK_INT>=21){
   getWindow().setStatusBarColor(dark?bg:0xff16356f);
   getWindow().setNavigationBarColor(dark?bg:0xff142344);
  }
 }
 void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
 LinearLayout row(){
  LinearLayout l=new LinearLayout(this);
  l.setGravity(Gravity.CENTER_VERTICAL);
  if(Build.VERSION.SDK_INT>=17)l.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  return l;
 }
 LinearLayout box(){LinearLayout l=row();l.setOrientation(LinearLayout.VERTICAL);return l;}
 void full(LinearLayout l,View v){l.addView(v,MATCH,WRAP);}
 void weight(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(0,WRAP,1));}
 void gap(LinearLayout l,int size){l.addView(new View(this),dp(size),dp(size));}
 void divider(LinearLayout l){View v=new View(this);v.setBackgroundColor(line);l.addView(v,MATCH,Math.max(1,dp(1)));}
 GradientDrawable surface(int fill,int stroke,int radius){
  GradientDrawable g=new GradientDrawable();g.setColor(fill);g.setCornerRadius(dp(radius));
  if(stroke!=0)g.setStroke(dp(1),stroke);
  return g;
 }
 void heroColor(View v){
  GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.BL_TR,new int[]{0xff102958,dark?0xff244b99:0xff2b5fce});
  g.setCornerRadius(dp(tiny?12:20));v.setBackgroundDrawable(g);
 }
 TextView text(int size,int color,boolean bold){
  TextView t=new TextView(this);t.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
  t.setTextColor(color);t.setTextSize(Math.max(11,size-(tiny?2:0))+(size>=15?scale:0));
  t.setIncludeFontPadding(false);
  if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
  return t;
 }
 TextView labelView(String value,int size,int color){
  TextView t=text(size,color,true);t.setText("\u200f"+value);return t;
 }
 TextView center(String value,int size,int color){
  TextView t=labelView(value,size,color);t.setGravity(Gravity.CENTER);return t;
 }
 TextView serif(String value,int size,int color){
  TextView t=labelView(value,size,color);t.setTypeface(torah);t.setIncludeFontPadding(true);return t;
 }
 TextView detail(String value){TextView t=labelView(value,14,muted);t.setTypeface(Typeface.DEFAULT);return t;}
 ImageView icon(String name,int color,int size){
  ImageView image=new ImageView(this);image.setImageBitmap(icons.get(name));image.setColorFilter(color);
  image.setLayoutParams(new LinearLayout.LayoutParams(dp(size),dp(size)));return image;
 }
 void action(View target,Runnable task){
  Drawable base=target.getBackground();
  StateListDrawable states=new StateListDrawable();
  GradientDrawable focus=surface(dark?0xff254678:0xffbed9ff,0,12);
  focus.setStroke(dp(3),dark?gold:ROYAL);
  states.addState(new int[]{android.R.attr.state_pressed},surface(dark?0xff30538c:0xffc6dcff,blue,12));
  states.addState(new int[]{android.R.attr.state_focused},focus);
  states.addState(new int[0],base==null?new ColorDrawable(0):base);
  target.setBackgroundDrawable(states);target.setFocusable(true);
  target.setOnClickListener(v->task.run());
 }
 void hold(View v,Runnable r){v.setOnLongClickListener(x->{r.run();return true;});}
 ImageView tool(String name,String description,int color,Runnable task){
  int d=tiny?34:44;
  ImageView i=icon(name,color,d);pad(i,tiny?7:11,tiny?7:11);i.setContentDescription(description);action(i,task);return i;
 }
 LinearLayout panel(LinearLayout parent){
  LinearLayout l=box();l.setBackgroundDrawable(surface(card,line,tiny?12:19));
  pad(l,tiny?7:11,spacing);
  if(Build.VERSION.SDK_INT>=21)l.setElevation(dp(1));
  full(parent,l);gap(parent,spacing);return l;
 }
 LinearLayout panel(){return panel(body);}
 TextView button(String label,boolean primary,Runnable task){
  TextView t=center(label,14,primary?WHITE:blue);
  t.setBackgroundDrawable(surface(primary?ROYAL:tint,0,11));
  t.setMinimumHeight(dp(tiny?34:42));pad(t,6,5);action(t,task);return t;
 }
 void section(String label){TextView t=labelView(label,17,ink);pad(t,6,8);full(body,t);}
 LinearLayout lines(String name,String desc){
  LinearLayout l=box();full(l,labelView(name,16,ink));
  if(desc.length()>0){gap(l,3);full(l,detail(desc));}return l;
 }
 LinearLayout item(LinearLayout parent,String glyph,String name,String desc,Runnable task){
  if(parent.getChildCount()>0)divider(parent);
  LinearLayout l=row();pad(l,2,tiny?5:7);l.setMinimumHeight(dp(tiny?38:48));
  if(task!=null){l.addView(icon("left",muted,16));gap(l,6);action(l,task);}
  weight(l,lines(name,desc));gap(l,10);
  ImageView i=icon(glyph,glyph.equals("trash")?red:blue,tiny?28:33);
  i.setBackgroundDrawable(surface(tint,0,12));pad(i,tiny?6:8,tiny?6:8);l.addView(i);full(parent,l);return l;
 }
 LinearLayout hero(String caption,String name,String info,Runnable task){
  LinearLayout l=row();heroColor(l);pad(l,tiny?9:14,spacing+4);
  if(!tiny){
   ImageView art=new ImageView(this);art.setImageBitmap(volume);
   l.addView(art,dp(Math.min(135,width/3)),dp(88));gap(l,6);
  }
  LinearLayout labels=box();full(labels,labelView(caption,14,0xffcfdeff));
  full(labels,serif(name,23,WHITE));full(labels,labelView(info,14,0xffe1edff));weight(l,labels);
  if(task!=null)action(l,task);full(body,l);gap(body,spacing);return l;
 }
 interface Pick{void hit(int i);}
 void tabs(LinearLayout parent,String[] labels,int selected,Pick pick){
  LinearLayout l=row();l.setBackgroundDrawable(surface(line,0,14));pad(l,3,3);
  for(int i=labels.length-1;i>=0;i--){
   int j=i;TextView t=center(labels[i],14,i==selected?blue:muted);
   if(i==selected)t.setBackgroundDrawable(surface(card,0,11));
   pad(t,3,6);t.setMinimumHeight(dp(tiny?31:39));action(t,()->pick.hit(j));weight(l,t);
  }
  full(parent,l);gap(parent,spacing);
 }
 class Gauge extends View {
  final float fraction,goal;
  final int color;
  final boolean ring;
  final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  Gauge(int count,int total,int target,int c,boolean round){
   super(AmudViews.this);fraction=total==0?0:Math.min(1,count/(float)total);
   goal=total==0?0:target/(float)total;color=c;ring=round;
   setContentDescription(count+" מתוך "+total);
  }
  protected void onDraw(Canvas canvas){
   float w=getWidth(),h=getHeight();paint.setStrokeCap(Paint.Cap.ROUND);
   if(ring){
    float r=Math.min(w,h)/2-dp(5);RectF bounds=new RectF(w/2-r,h/2-r,w/2+r,h/2+r);
    paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(6));paint.setColor(line);
    canvas.drawCircle(w/2,h/2,r,paint);paint.setColor(color);
    canvas.drawArc(bounds,-90,360*fraction,false,paint);
    paint.setStyle(Paint.Style.FILL);paint.setTextAlign(Paint.Align.CENTER);
    paint.setTextSize(dp(tiny?13:17));paint.setTypeface(Typeface.DEFAULT_BOLD);
    canvas.drawText(Math.round(100*fraction)+"%",w/2,h/2+dp(5),paint);
   }else{
    float edge=h*.25f;paint.setStrokeWidth(edge*2);paint.setColor(line);
    canvas.drawLine(edge,h/2,w-edge,h/2,paint);
    if(fraction>0){
     paint.setColor(color);canvas.drawLine(w-edge,h/2,edge+(w-2*edge)*(1-fraction),h/2,paint);
    }
    if(goal>0&&goal<1){paint.setColor(0xffdda739);paint.setStrokeWidth(dp(3));canvas.drawLine(w*(1-goal),1,w*(1-goal),h-1,paint);}
   }
  }
 }
 void bar(LinearLayout l,int n,int total,int goal,int c){l.addView(new Gauge(n,total,goal,c,false),MATCH,dp(tiny?10:14));}
 LinearLayout sheetContent;
 Dialog sheet(String name){
  Dialog dialog=new Dialog(this,android.R.style.Theme_Holo_NoActionBar);
  dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
  LinearLayout shell=box();shell.setBackgroundDrawable(surface(card,0,22));pad(shell,tiny?9:16,10);
  LinearLayout top=row();top.addView(tool("close","סגירה",muted,dialog::dismiss));
  weight(top,labelView(name,19,ink));full(shell,top);divider(shell);
  ScrollView area=new ScrollView(this);sheetContent=box();pad(sheetContent,2,10);
  area.addView(sheetContent);shell.addView(area,new LinearLayout.LayoutParams(MATCH,WRAP,1));
  dialog.setContentView(shell);Window win=dialog.getWindow();win.setBackgroundDrawable(new ColorDrawable(0));
  win.setGravity(Gravity.BOTTOM);win.setDimAmount(.46f);win.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
  win.setLayout(MATCH,WRAP);dialog.setCanceledOnTouchOutside(true);return dialog;
 }
 void choose(String name,String[] values,Pick choice){
  Dialog dialog=sheet(name);LinearLayout l=sheetContent;
  for(int i=0;i<values.length;i++){
   int index=i;
   TextView v=labelView(values[i],16,ink);v.setMinimumHeight(dp(tiny?39:50));pad(v,9,7);
   action(v,()->{dialog.dismiss();choice.hit(index);});full(l,v);if(i+1<values.length)divider(l);
  }
  dialog.show();
 }
 void confirm(String message,Runnable yes){
  Dialog dialog=sheet("אישור פעולה");LinearLayout l=sheetContent;
  full(l,labelView(message,16,ink));gap(l,16);
  full(l,button("אישור",true,()->{dialog.dismiss();yes.run();}));gap(l,8);
  full(l,button("ביטול",false,dialog::dismiss));dialog.show();
 }
}
