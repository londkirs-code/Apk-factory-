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
        int unit = px(R.dimen.space_4);
        int[][] states = { { android.R.attr.state_checked }, {} };
        GradientDrawable track = shape(0xffffffff, 0, unit * 4);
        track.setStroke(Math.max(1,unit/4),0xff786566);
        track.setSize(unit * 12, unit * 6);
        control.setTrackDrawable(track);
        track.setColor(new ColorStateList(states, new int[]{0xff227553, 0xfff1e7e4}));
        GradientDrawable thumb = shape(0xffffffff, 0, unit * 3);
        thumb.setStroke(Math.max(1,unit/4),0xff786566);
        thumb.setSize(unit * 4, unit * 4);
        control.setThumbDrawable(thumb);
        thumb.setColor(new ColorStateList(states, new int[]{0xffffffff, 0xffffffff}));
        control.setSplitTrack(false);
        control.setSwitchMinWidth(unit * 12);
        control.setChecked(enabled);
        control.setText(title);
        control.setOnCheckedChangeListener((button, checked) -> change.apply(checked));
        return control;
    }
}
