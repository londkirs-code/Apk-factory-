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
        control.setThumbTintList(ColorStateList.valueOf(0xfffffaf1));
        control.setTrackTintList(new ColorStateList(
            new int[][] { { android.R.attr.state_checked }, {} },
            new int[] { color(R.attr.coinAccent), 0xff706a70 }));
        control.setChecked(enabled);
        control.setText(title + " · " + (enabled ? "דלוק" : "כבוי"));
        control.setOnCheckedChangeListener((button, checked) -> {
            button.setText(title + " · " + (checked ? "דלוק" : "כבוי"));
            change.apply(checked);
        });
        return control;
    }
}
