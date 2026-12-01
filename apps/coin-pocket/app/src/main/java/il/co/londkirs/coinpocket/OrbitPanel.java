package il.co.londkirs.coinpocket;

import android.graphics.*;
import android.graphics.drawable.GradientDrawable;

/** Decorative coin medallion drawn in the reserved left margin of the RTL summary. */
final class OrbitPanel extends GradientDrawable {
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    OrbitPanel(float density,boolean night){
        super(Orientation.LEFT_RIGHT,night?new int[]{0xff54232e,0xff3c2229,0xff28272a}:new int[]{0xff9c1c31,0xff74162b,0xff441322});
        this.density=density;
        setCornerRadius(18*density);setStroke(Math.max(1,Math.round(density)),0xff9e4150);
    }
    @Override public void draw(Canvas canvas){
        super.draw(canvas);
        Rect bounds=getBounds();
        float radius=Math.min(bounds.width()*.054f,20*density);
        float x=bounds.left+radius*2.0f,y=bounds.exactCenterY();
        canvas.save();
        canvas.translate(x,y);
        pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(density);
        pen.setColor(0xffb55d68);
        canvas.drawCircle(0,0,radius*1.55f,pen);
        pen.setColor(0xffffc4c8);
        canvas.drawArc(-radius*1.83f,-radius*1.83f,radius*1.83f,radius*1.83f,200,76,false,pen);
        pen.setStyle(Paint.Style.FILL);pen.setColor(0xffc9767a);
        canvas.drawCircle(0,2*density,radius,pen);
        pen.setColor(0xffffe2e4);canvas.drawCircle(0,0,radius,pen);
        pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1.5f*density);pen.setColor(0xff891828);
        canvas.drawCircle(0,0,.77f*radius,pen);
        Path gem=new Path();gem.moveTo(0,-.53f*radius);gem.lineTo(.32f*radius,0);
        gem.lineTo(0,.53f*radius);gem.lineTo(-.32f*radius,0);gem.close();
        pen.setStyle(Paint.Style.FILL);canvas.drawPath(gem,pen);
        canvas.restore();
    }
}
