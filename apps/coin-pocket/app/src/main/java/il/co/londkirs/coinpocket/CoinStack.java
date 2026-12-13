package il.co.londkirs.coinpocket;

import android.content.Context;
import android.graphics.*;
import android.view.View;

final class CoinStack extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Shader rim=new LinearGradient(7,0,93,0,
        new int[]{0xffa85804,0xffffba13,0xffffed83,0xfff49d01,0xffb65d03,0xffffc625},
        new float[]{0,.15f,.31f,.65f,.88f,1},Shader.TileMode.CLAMP);
    CoinStack(Context c){super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
    @Override protected void onDraw(Canvas c){
        c.scale(getWidth()/100f,getHeight()/100f);
        paint.setColor(0x20a75208);c.drawOval(6,73,99,97,paint);
        for(int i=0;i<3;i++){
            c.save();c.translate(i==1?-4:i==2?3:0,46-20*i);
            paint.setShader(rim);c.drawOval(7,14,93,48,paint);c.drawRect(7,17,93,31,paint);
            paint.setShader(null);paint.setColor(0xffd58507);c.drawOval(7,0,93,35,paint);
            paint.setColor(0xffffe576);c.drawOval(7,0,93,33,paint);
            paint.setColor(0xffed9e0c);c.drawOval(14,4,86,29,paint);
            paint.setColor(0xffffca23);c.drawOval(15,7,85,29,paint);
            c.restore();
        }
    }
}
