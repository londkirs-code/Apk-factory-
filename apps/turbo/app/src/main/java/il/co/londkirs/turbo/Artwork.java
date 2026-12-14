package il.co.londkirs.turbo;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Resolution-independent introductory illustrations. */
final class Artwork extends View {
    private final int step;
    private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);

    Artwork(Context context, int step) {
        super(context);
        this.step = step;
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeJoin(Paint.Join.ROUND);
    }

    private void stroke(int color, float width) {
        pen.setStyle(Paint.Style.STROKE);
        pen.setColor(color);
        pen.setStrokeWidth(width);
    }

    private void fill(int color) {
        pen.setStyle(Paint.Style.FILL);
        pen.setColor(color);
    }

    @Override protected void onDraw(Canvas canvas) {
        canvas.translate(getWidth() / 2f, getHeight() / 2f);
        float scale = Math.min(getWidth() / 250f, getHeight() / 160f);
        canvas.scale(scale, scale);
        int aqua = 0xff45f5d8;
        int ice = 0xffe7f5ff;
        int purple = 0xffac9fff;
        fill(0x243dbeff);
        canvas.drawCircle(0, 0, 74, pen);
        stroke(0x406dcaff, 1);
        canvas.drawCircle(0, 0, 79, pen);
        for (int i = 0; i < 8; ++i) {
            fill(i % 2 == 0 ? aqua : purple);
            canvas.drawCircle((i % 2 == 0 ? -1 : 1) * (87 + i * 3), -55 + i * 16, i % 3 + 1, pen);
        }
        if (step == 0) {
            stroke(0xff4973bd, 10);
            canvas.drawArc(-56,-56,56,56,140,260,false,pen);
            stroke(aqua, 10);
            canvas.drawArc(-56,-56,56,56,140,185,false,pen);
            Path bolt = new Path();
            bolt.moveTo(13,-37);
            bolt.lineTo(-28,8);
            bolt.lineTo(-4,8);
            bolt.lineTo(-16,47);
            bolt.lineTo(29,-8);
            bolt.lineTo(4,-8);
            bolt.close();
            fill(ice);
            canvas.drawPath(bolt, pen);
        } else if (step == 1) {
            fill(purple);
            canvas.drawRoundRect(-55,-44,-8,-10,8,8,pen);
            canvas.drawRoundRect(-55,-32,55,39,9,9,pen);
            canvas.rotate(9);
            fill(ice);
            canvas.drawRoundRect(-34,-52,31,14,6,6,pen);
            stroke(0xff658ae5,4);
            for(int y = -40; y <= -20; y += 10) canvas.drawLine(-23,y,17,y,pen);
            canvas.rotate(-9);
            fill(0xff3087fb);
            canvas.drawRoundRect(-56,-12,56,46,10,10,pen);
            fill(aqua);
            canvas.drawCircle(40,31,22,pen);
            stroke(0xff102c69,5);
            canvas.drawLine(31,31,38,38,pen);
            canvas.drawLine(38,38,50,24,pen);
        } else {
            Path shield = new Path();
            shield.moveTo(0,-59);
            shield.lineTo(49,-37);
            shield.quadTo(52,33,0,61);
            shield.quadTo(-52,33,-49,-37);
            shield.close();
            fill(0xff2357ae);
            canvas.drawPath(shield,pen);
            stroke(aqua,5);
            canvas.drawPath(shield,pen);
            for(int y = -19; y <= 19; y += 19) {
                stroke(ice,4);
                canvas.drawLine(-24,y,24,y,pen);
                fill(y == 0 ? purple : aqua);
                canvas.drawCircle(y == 0 ? 12 : -10,y,7,pen);
            }
        }
    }
}
