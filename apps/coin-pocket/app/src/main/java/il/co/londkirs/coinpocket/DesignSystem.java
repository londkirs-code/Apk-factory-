package il.co.londkirs.coinpocket;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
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
