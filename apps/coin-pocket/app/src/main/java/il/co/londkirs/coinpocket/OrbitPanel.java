package il.co.londkirs.coinpocket;

import android.graphics.*;
import android.graphics.drawable.GradientDrawable;

/** Decorative coin medallion drawn in the reserved left margin of the RTL summary. */
final class OrbitPanel extends GradientDrawable {
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    OrbitPanel(float density){
        super(Orientation.LEFT_RIGHT,new int[]{0xff133e50,0xff13273e,0xff121d34});
        this.density=density;
        setCornerRadius(18*density);setStroke(Math.max(1,Math.round(density)),0xff3a7180);
    }
    @Override public void draw(Canvas canvas){
        super.draw(canvas);
        Rect bounds=getBounds();
        float radius=Math.min(bounds.width()*.054f,20*density);
        float x=bounds.left+radius*2.0f,y=bounds.exactCenterY();
        canvas.save();
        canvas.translate(x,y);
        pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(density);
        pen.setColor(0xff437881);
        canvas.drawCircle(0,0,radius*1.55f,pen);
        pen.setColor(0xff74dec9);
        canvas.drawArc(-radius*1.83f,-radius*1.83f,radius*1.83f,radius*1.83f,200,76,false,pen);
        pen.setStyle(Paint.Style.FILL);pen.setColor(0xffd48b3e);
        canvas.drawCircle(0,2*density,radius,pen);
        pen.setColor(0xffffd485);canvas.drawCircle(0,0,radius,pen);
        pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1.5f*density);pen.setColor(0xff86551e);
        canvas.drawCircle(0,0,.77f*radius,pen);
        Path gem=new Path();gem.moveTo(0,-.53f*radius);gem.lineTo(.32f*radius,0);
        gem.lineTo(0,.53f*radius);gem.lineTo(-.32f*radius,0);gem.close();
        pen.setStyle(Paint.Style.FILL);canvas.drawPath(gem,pen);
        canvas.restore();
    }
}
