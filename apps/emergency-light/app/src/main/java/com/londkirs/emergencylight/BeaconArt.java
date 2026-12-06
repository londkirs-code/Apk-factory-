package com.londkirs.emergencylight;

import android.content.Context;
import android.graphics.*;
import android.view.View;

final class BeaconArt extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean on;
    BeaconArt(Context c,boolean on){super(c);this.on=on;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
    @Override protected void onDraw(Canvas c){
        float scale=Math.min(getWidth()/230f,getHeight()/110f);
        c.translate(getWidth()/2f,getHeight()/2f);c.scale(scale,scale);
        int glow=on?0xFFFFCF78:0xFF9FBAD0;
        p.setShader(new RadialGradient(0,4,83,new int[]{on?0x80F5AE41:0x553B789B,0x00000000},null,Shader.TileMode.CLAMP));
        c.drawCircle(0,4,83,p);p.setShader(null);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1);p.setColor(0x337D9BB8);
        for(int r=34;r<=82;r+=16)c.drawArc(-r,4-r,r,4+r,180,180,false,p);
        p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(3);p.setColor(glow);
        for(int a=0;a<=180;a+=30){double t=Math.toRadians(a);float x=(float)Math.cos(t),y=(float)Math.sin(t);c.drawLine(x*34,10-y*34,x*40,10-y*40,p);}
        p.setStyle(Paint.Style.FILL);p.setColor(glow);
        c.drawRoundRect(-22,-15,22,30,22,22,p);c.drawRect(-22,6,22,21,p);
        p.setColor(0xFF162D47);c.drawRect(-25,18,25,35,p);
        p.setColor(0xFFE7EEF3);c.drawRoundRect(-27,21,27,29,4,4,p);
    }
}
