package il.co.londkirs.coinpocket;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Switch;

final class DesignSystem {
    private final Context context;
    final Typeface font;

    DesignSystem(Context context) {
        this.context = context;
        font = Typeface.createFromAsset(context.getAssets(), "fonts/heebo.ttf");
    }

    int color(int attr) {
        TypedValue value = new TypedValue();
        context.getTheme().resolveAttribute(attr, value, true);
        return value.data;
    }

    int px(int dimension) {
        return context.getResources().getDimensionPixelSize(dimension);
    }

    GradientDrawable shape(int fill, int outline, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(radius);
        if (outline != 0) {
            int width = Math.round(3 * context.getResources().getDisplayMetrics().density);
            shape.setStroke(width, outline);
        }
        return shape;
    }

    Drawable selectable(int fill, int radius) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[] { android.R.attr.state_focused },
                shape(fill, color(R.attr.coinGold), radius));
        states.addState(new int[0], shape(fill, 0, radius));
        return new RippleDrawable(ColorStateList.valueOf(0x337d4552), states, null);
    }

    interface Change { void apply(boolean checked); }

    Switch toggle(String title, boolean enabled, int textColor, Drawable background, Change change) {
        Switch control = new Switch(context);
        control.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        control.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        control.setBackground(background);
        control.setTextColor(textColor);
        control.setTypeface(font, Typeface.BOLD);
        control.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(R.dimen.body));
        control.setMinHeight(px(R.dimen.touch_height));
        int horizontal = px(R.dimen.space_12);
        int vertical = px(R.dimen.space_4);
        control.setPadding(horizontal, vertical, horizontal, vertical);
        control.setSwitchPadding(px(R.dimen.space_8));
        control.setShowText(false);
        float density=context.getResources().getDisplayMetrics().density;
        int height=Math.round(24*density),width=Math.round(46*density);
        boolean dark=android.graphics.Color.red(color(R.attr.coinSurface))<128;
        int[][] states={{android.R.attr.state_checked},{}};
        GradientDrawable track=shape(0xffffffff,0,height);
        track.setSize(width,height);
        control.setTrackTintList(null);
        control.setThumbTintList(null);
        control.setTrackDrawable(track);
        control.setTrackTintList(new ColorStateList(states,new int[]{
            dark?0xffb72d51:color(R.attr.coinAccent),dark?0xff67636b:0xffbdbbc2}));
        // Switch stretches its thumb bounds to track height. Draw a centered disc
        // inside a square so both endpoints keep the same inset, including RTL.
        GradientDrawable thumb=new GradientDrawable(){
            final android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            @Override public void draw(android.graphics.Canvas canvas){
                android.graphics.Rect b=getBounds();
                paint.setColor(0xffffffff);
                canvas.drawCircle(b.exactCenterX(),b.exactCenterY(),Math.min(b.width(),b.height())*.39f,paint);
            }
        };
        thumb.setSize(height,height);
        control.setThumbDrawable(thumb);
        control.setSplitTrack(false);
        control.setSwitchMinWidth(width);
        control.setChecked(enabled);
        control.setText(title);
        control.setOnCheckedChangeListener((button, checked) -> change.apply(checked));
        return control;
    }
}
