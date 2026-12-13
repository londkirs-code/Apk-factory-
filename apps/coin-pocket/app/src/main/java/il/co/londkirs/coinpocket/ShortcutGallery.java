package il.co.londkirs.coinpocket;

import android.app.*;
import android.content.ComponentName;
import android.os.Build;
import android.view.*;
import android.widget.*;
import android.graphics.Typeface;

final class ShortcutGallery {
    final Home h;
    final Dialog sheet;
    final WidgetStatus[] samples={null,WidgetStatus.DONE,WidgetStatus.WAIT,WidgetStatus.READY,WidgetStatus.UNKNOWN,WidgetStatus.BUSY,WidgetStatus.DONE};
    final String[] options={"המצב שלי","נאסף היום","לפני 10:00","טרם נאסף אחרי 10:00","מצב לא ידוע","בבדיקה","בונוסים זמינים"};
    final View[] dots=new View[samples.length];
    TextView current;
    FrameLayout stage;
    LinearLayout incoming;
    android.animation.ValueAnimator motion;
    int direction;
    float progress;
    int adjacent(int delta){return (mode+delta+samples.length)%samples.length;}
    LinearLayout page(int index){
        LinearLayout page=new LinearLayout(h);
        page.setOrientation(LinearLayout.VERTICAL);
        render(page,index);
        stage.addView(page,new FrameLayout.LayoutParams(-1,-2));
        return page;
    }
    void prepare(int delta){
        if(incoming!=null && direction==delta)return;
        if(incoming!=null)stage.removeView(incoming);
        direction=delta;
        incoming=page(adjacent(delta));
        incoming.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        position(0);
    }
    void position(float fraction){
        progress=fraction;
        float distance=stage.getWidth()*direction;
        items.setTranslationX(distance*fraction);
        incoming.setTranslationX(distance*(fraction-1));
        float out=1-.055f*fraction,in=.945f+.055f*fraction;
        items.setScaleX(out);items.setScaleY(out);items.setAlpha(1-.45f*fraction);
        incoming.setScaleX(in);incoming.setScaleY(in);incoming.setAlpha(.55f+.45f*fraction);
        String heading=options[fraction<.5f?mode:adjacent(direction)];
        if(!heading.contentEquals(current.getText()))current.setText(heading);
        current.setAlpha(.4f+1.2f*Math.abs(.5f-fraction));
        current.setTranslationX(dp(20)*direction*(fraction<.5f?fraction:fraction-1));
        for(int i=0;i<dots.length;i++){
            float active=i==mode?1-fraction:i==adjacent(direction)?fraction:0;
            dots[i].setAlpha(.3f+.7f*active);dots[i].setScaleX(1+.42f*active);dots[i].setScaleY(1+.18f*active);
        }
    }
    void settle(boolean advance){
        float target=advance?1:0;
        motion=android.animation.ValueAnimator.ofFloat(progress,target);
        motion.setDuration(140+(long)(175*Math.abs(target-progress)));
        motion.setInterpolator(new android.view.animation.DecelerateInterpolator(1.45f));
        motion.addUpdateListener(a->position((float)a.getAnimatedValue()));
        motion.addListener(new android.animation.AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(android.animation.Animator animation){
                position(target);
                if(advance){
                    stage.removeView(items);items=incoming;mode=adjacent(direction);
                    items.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
                }else stage.removeView(incoming);
                incoming=null;motion=null;progress=0;
            }
        });
        motion.start();
    }
    void move(int delta){
        if(motion!=null)motion.end();
        prepare(delta);settle(true);
    }
    void arrow(LinearLayout row,int delta){
        TextView a=new TextView(h);
        a.setTextDirection(View.TEXT_DIRECTION_LTR);
        a.setText(delta>0?"‹":"›");a.setTextSize(34);a.setTextColor(h.accent);
        a.setGravity(Gravity.CENTER);a.setIncludeFontPadding(false);
        a.setContentDescription(delta>0?"המצב הבא":"המצב הקודם");
        a.setFocusable(true);a.setBackground(h.design.selectable(0,dp(24)));
        a.setOnClickListener(v->move(delta));
        row.addView(a,new LinearLayout.LayoutParams(dp(52),dp(52)));
    }
    final class GalleryPanel extends LinearLayout{
        float startX,startY;boolean vertical,swipe;
        GalleryPanel(Home home){super(home);}
        @Override public boolean dispatchTouchEvent(MotionEvent e){
            int action=e.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN){
                if(motion!=null)motion.end();
                startX=e.getX();startY=e.getY();vertical=swipe=false;
            }
            float dx=e.getX()-startX,dy=e.getY()-startY;
            if(action==MotionEvent.ACTION_MOVE && !swipe && !vertical){
                if(Math.abs(dy)>dp(10) && Math.abs(dy)>Math.abs(dx))vertical=true;
                else if(Math.abs(dx)>dp(14) && Math.abs(dx)>1.5f*Math.abs(dy)){
                    swipe=true;
                    MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
                    super.dispatchTouchEvent(cancel);cancel.recycle();
                }
            }
            if(swipe){
                if(action==MotionEvent.ACTION_MOVE){
                    prepare(dx>=0?1:-1);
                    position(Math.min(1f,Math.abs(dx)/Math.max(1,stage.getWidth())));
                }else if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_CANCEL){
                    if(incoming!=null)settle(action==MotionEvent.ACTION_UP && dx*direction>=dp(38));
                }
                return true;
            }
            return super.dispatchTouchEvent(e) || action==MotionEvent.ACTION_DOWN;
        }
    }
    LinearLayout items;
    int mode;
    ShortcutGallery(Home home){h=home;sheet=new Dialog(h);}
    int dp(int n){return h.dp(n);}
    void show(){
        sheet.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box=new GalleryPanel(h);
        box.setOrientation(LinearLayout.VERTICAL);box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setPadding(dp(12),dp(9),dp(12),dp(8));
        box.setBackground(h.design.shape(h.surface,0,dp(24)));
        View handle=new View(h);handle.setBackground(h.design.shape(h.edge,0,dp(3)));
        LinearLayout.LayoutParams grip=new LinearLayout.LayoutParams(dp(38),dp(4));
        grip.gravity=Gravity.CENTER_HORIZONTAL;box.addView(handle,grip);
        LinearLayout head=h.strip(box);
        TextView title=h.label(head,"הוספת קיצור",21,h.ink,true);h.stretch(title);
        Button close=h.quiet(head,"×",0,sheet::dismiss);
        close.setContentDescription("סגירה");close.setTextSize(24);
        close.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout nav=h.strip(box);
        nav.setPadding(dp(6),0,dp(6),0);
        nav.setBaselineAligned(false);
        arrow(nav,-1);
        current=h.label(nav,"",19,h.accent,true);h.stretch(current);
        current.setGravity(Gravity.CENTER);
        current.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        arrow(nav,1);
        LinearLayout markers=h.strip(box);markers.setGravity(Gravity.CENTER);
        for(int i=0;i<dots.length;i++){
            dots[i]=new View(h);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(6),dp(6));
            lp.setMargins(dp(4),dp(2),dp(4),dp(5));markers.addView(dots[i],lp);
        }
        ScrollView scroll=new ScrollView(h);
        box.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        stage=new FrameLayout(h);scroll.addView(stage);
        items=page(mode);current.setText(options[mode]);
        for(int i=0;i<dots.length;i++){
            dots[i].setBackground(h.design.shape(h.accent,0,dp(3)));
            dots[i].setAlpha(i==mode?1f:.3f);
            dots[i].setScaleX(i==mode?1.42f:1);dots[i].setScaleY(i==mode?1.18f:1);
        }
        sheet.setOnDismissListener(d->{if(motion!=null)motion.end();});
        sheet.setContentView(box);
        Window window=sheet.getWindow();window.setBackgroundDrawableResource(android.R.color.transparent);
        window.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        sheet.show();
        window.setLayout(Math.min(dp(480),h.getResources().getDisplayMetrics().widthPixels),
            Math.min(dp(760),(int)(h.getResources().getDisplayMetrics().heightPixels*.91f)));
    }
    void render(LinearLayout items,int mode){
        TextView help=h.label(items,mode==0?"לחצו על קיצור כדי להוסיף אותו":"להמחשה בלבד · במסך הבית יוצג המצב האמיתי",13,h.muted,false);
        help.setGravity(Gravity.CENTER);help.setPadding(0,dp(5),0,dp(6));
        WidgetDisplay display=new WidgetDisplay(h,samples[mode],true,mode==samples.length-1);
        widget(h.strip(items),display,298,182,"ווידג׳ט מלא  4×2",WideWidget.class);
        LinearLayout pair=h.strip(items);
        widget(pair,display,140,85,"ווידג׳ט בינוני  2×1",MediumWidget.class);
        widget(pair,display,78,85,"ווידג׳ט קטן  1×1",CoinWidget.class);
        LinearLayout row=h.strip(items);
        LinearLayout shortcut=card(row,"קיצור דרך",()->Actions.pinShortcut(h));
        ImageView image=new ImageView(h);
        if(Build.VERSION.SDK_INT>=26)image.setImageIcon(Actions.shortcutIcon(h,display.icon));
        else image.setImageResource(display.icon);
        shortcut.addView(image,0,new LinearLayout.LayoutParams(dp(60),dp(60)));
        TextView label=h.label(shortcut,Actions.SHORTCUT_LABEL,12,h.ink,false);
        shortcut.removeView(label);shortcut.addView(label,1);
        if(Build.VERSION.SDK_INT>=24){
            LinearLayout tile=card(row,"אריח מהיר",this::tile);
            TextView chip=new TextView(h);
            chip.setText(mode==0?Actions.label(h):display.caption);
            chip.setTextSize(13);chip.setTextColor(0xffffffff);chip.setTypeface(h.design.font,Typeface.BOLD);
            chip.setBackground(h.design.shape((mode==0?Actions.done(h):samples[mode]==WidgetStatus.DONE)?0xff912342:0xff47464c,0,dp(26)));
            chip.setCompoundDrawablesRelative(h.icon(R.drawable.collect_glyph,0xffffffff,20),null,null,null);
            chip.setCompoundDrawablePadding(dp(5));chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(9),dp(9),dp(9),dp(9));chip.setMinHeight(dp(48));chip.setMaxLines(2);
            tile.addView(chip,0,new LinearLayout.LayoutParams(-1,-2));
        }
        widget(h.strip(items),display,174,285,"ווידג׳ט מלא · לאחר שינוי גודל",WideWidget.class);
        TextView note=h.label(items,"המראה והגודל הסופיים תלויים במסך הבית ובגרסת אנדרואיד.",12,h.muted,false);
        note.setGravity(Gravity.CENTER);note.setPadding(0,dp(6),0,dp(12));
    }
    LinearLayout card(LinearLayout row,String title,Runnable action){
        row.setBaselineAligned(false);
        LinearLayout box=new LinearLayout(h);
        box.setOrientation(LinearLayout.VERTICAL);box.setGravity(Gravity.CENTER);
        box.setBackground(h.design.selectable(h.design.color(R.attr.coinRaised),dp(16)));
        box.setPadding(dp(6),dp(10),dp(6),dp(9));
        box.setMinimumHeight(dp(132));box.setFocusable(true);box.setContentDescription("הוספת "+title);
        box.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        box.setOnClickListener(v->{sheet.dismiss();action.run();});
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
        lp.setMargins(dp(4),dp(4),dp(4),dp(4));row.addView(box,lp);
        TextView name=h.label(box,title,14,h.ink,true);name.setGravity(Gravity.CENTER);
        name.setPadding(0,dp(7),0,0);
        return box;
    }
    void widget(LinearLayout row,WidgetDisplay display,int width,int height,String title,Class<?> provider){
        LinearLayout box=card(row,title,()->h.pinWidget(provider));
        // Live RemoteViews, measured at launcher dimensions. Only the outer card handles taps.
        FrameLayout host=new FrameLayout(h){
            @Override public boolean onInterceptTouchEvent(MotionEvent e){return true;}
            @Override protected void onMeasure(int w,int hSpec){
                int available=MeasureSpec.getSize(w);
                int nativeWidth=dp(width),nativeHeight=dp(height);
                float scale=Math.min(1f,(float)available/nativeWidth);
                View v=getChildAt(0);
                v.measure(MeasureSpec.makeMeasureSpec(nativeWidth,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(nativeHeight,MeasureSpec.EXACTLY));
                v.setPivotX(nativeWidth/2f);v.setPivotY(nativeHeight/2f);v.setScaleX(scale);v.setScaleY(scale);
                setMeasuredDimension(available,Math.round(nativeHeight*scale));
            }
        };
        host.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        host.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        View widget=display.render(width,height).apply(h,host);
        host.addView(widget,new FrameLayout.LayoutParams(dp(width),dp(height),Gravity.CENTER));
        box.addView(host,0,new LinearLayout.LayoutParams(-1,-2));
    }
    void tile(){
        if(Build.VERSION.SDK_INT>=33){
            h.getSystemService(android.app.StatusBarManager.class).requestAddTileService(
                new ComponentName(h,CoinTile.class),"אסוף עכשיו",android.graphics.drawable.Icon.createWithResource(h,R.drawable.collect_glyph),
                h.getMainExecutor(),result->{if(result!=android.app.StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED)
                    Toast.makeText(h,result==android.app.StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED?"האריח כבר נוסף":"האריח לא נוסף",Toast.LENGTH_SHORT).show();});
        }else Toast.makeText(h,"פתחו עריכה בהגדרות המהירות וגררו את ״אסוף עכשיו״",Toast.LENGTH_LONG).show();
    }
}
