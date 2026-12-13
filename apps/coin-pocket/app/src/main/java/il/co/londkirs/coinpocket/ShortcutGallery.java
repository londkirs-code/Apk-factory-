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
    final WidgetStatus[] samples={null,WidgetStatus.DONE,WidgetStatus.WAIT,WidgetStatus.READY,WidgetStatus.UNKNOWN,WidgetStatus.BUSY};
    final String[] options={"המצב שלי","נאסף היום","לפני 10:00","אחרי 10:00 וטרם נאסף","מצב לא ידוע","בבדיקה"};
    final String[] captions={"המצב שלי","נאסף","לפני 10:00","טרם נאסף","לא ידוע","בבדיקה"};
    final Button[] tabs=new Button[samples.length];
    HorizontalScrollView rail;
    LinearLayout items;
    int mode;
    ShortcutGallery(Home home){h=home;sheet=new Dialog(h);}
    int dp(int n){return h.dp(n);}
    void show(){
        sheet.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box=new LinearLayout(h);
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
        rail=new HorizontalScrollView(h);
        rail.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        rail.setHorizontalScrollBarEnabled(false);
        rail.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout strip=new LinearLayout(h);
        strip.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        rail.addView(strip);
        box.addView(rail,new LinearLayout.LayoutParams(-1,-2));
        for(int i=0;i<samples.length;i++){
            final int index=i;
            Button tab=tabs[i]=new Button(h);
            tab.setText(captions[i]);tab.setContentDescription(options[i]);
            tab.setAllCaps(false);tab.setTypeface(h.design.font,Typeface.BOLD);
            tab.setTextSize(14);tab.setSingleLine(true);
            tab.setStateListAnimator(null);tab.setBackgroundTintList(null);
            tab.setMinWidth(0);tab.setMinimumWidth(0);
            tab.setMinHeight(dp(48));tab.setMinimumHeight(dp(48));
            tab.setPadding(dp(13),0,dp(13),0);
            tab.setOnClickListener(v->{
                if(mode!=index){mode=index;render();}
                rail.smoothScrollTo(Math.max(0,v.getLeft()-(rail.getWidth()-v.getWidth())/2),0);
            });
            strip.addView(tab,new LinearLayout.LayoutParams(-2,-2));
        }
        ScrollView scroll=new ScrollView(h);
        box.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        items=new LinearLayout(h);items.setOrientation(LinearLayout.VERTICAL);scroll.addView(items);
        render();
        sheet.setContentView(box);
        Window window=sheet.getWindow();window.setBackgroundDrawableResource(android.R.color.transparent);
        window.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        sheet.show();
        window.setLayout(Math.min(dp(480),h.getResources().getDisplayMetrics().widthPixels),
            Math.min(dp(760),(int)(h.getResources().getDisplayMetrics().heightPixels*.91f)));
    }
    void render(){
        items.removeAllViews();
        for(int i=0;i<tabs.length;i++){
            boolean on=i==mode;
            Button tab=tabs[i];
            tab.setSelected(on);
            tab.setTextColor(on?0xffffffff:h.muted);
            tab.setBackground(new android.graphics.drawable.InsetDrawable(
                h.design.selectable(on?(h.night?0xff9d2446:h.accent):h.design.color(R.attr.coinRaised),dp(18)),
                dp(2),dp(5),dp(2),dp(5)));
        }
        TextView help=h.label(items,mode==0?"לחצו על קיצור כדי להוסיף אותו":"המחשה בלבד · "+options[mode]+" · במסך הבית יוצג המצב האמיתי",13,h.muted,false);
        help.setGravity(Gravity.CENTER);help.setPadding(0,dp(8),0,dp(4));
        WidgetDisplay display=new WidgetDisplay(h,samples[mode],true);
        widget(h.strip(items),display,298,145,"ווידג׳ט מלא  4×2",WideWidget.class);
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
