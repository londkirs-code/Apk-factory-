package il.co.londkirs.turbo;

import android.graphics.*;
import android.view.View;
import android.os.SystemClock;

/** Measured fill is separate from the direction of the warning scale. */
final class Pulse extends View {
 static int tone(int pct,boolean battery,boolean night){
  int i=pct<0?5:battery?(pct<=10?4:pct<=20?3:pct<=35?2:pct<=55?1:0)
                         :(pct>=95?4:pct>=85?3:pct>=75?2:pct>=60?1:0);
  return (night?new int[]{0xff37d6a4,0xff4ac9eb,0xffffcf51,0xffff944d,0xffff6172,0xff91a6bf}:
    new int[]{0xff00a77c,0xff059bcc,0xffe9a007,0xfff36b20,0xffdf304a,0xff91a6bf})[i];
 }
 private final Paint p=new Paint(3);
 private final RectF r=new RectF();
 private final Path clip=new Path();
 private final boolean animate;
 private final int active;
 private final Bitmap logo;
 private Shader sky,halo;
 private final long birth=SystemClock.uptimeMillis();
 Pulse(Home h,int count){
  super(h);active=count;animate=h.motion();
  logo=BitmapFactory.decodeResource(getResources(),R.drawable.turbo_mark);
  setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
 }
 protected void onSizeChanged(int w,int h,int oldW,int oldH){
  sky=new LinearGradient(0,0,w,h,new int[]{0xff081947,0xff103ba4,0xff087ed6},null,Shader.TileMode.CLAMP);
  halo=new RadialGradient(0,0,89,new int[]{0xbb40efff,0x553086ff,0x000956ff},null,Shader.TileMode.CLAMP);
 }
 void paint(int col,float width){
  p.setShader(null);p.setColor(col);p.setStyle(width==0?Paint.Style.FILL:Paint.Style.STROKE);
  p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);
 }
 protected void onDraw(Canvas c){
  float time=animate?(SystemClock.uptimeMillis()-birth)/1000f:1.5f;
  float w=getWidth(),h=getHeight();
  {
   paint(0xffffffff,0);p.setShader(sky);c.drawRect(0,0,w,h,p);c.save();
   c.translate(w/2,(h-18*getResources().getDisplayMetrics().density)*.50f);float k=Math.min(w/285f,h/162f);c.scale(k,k);
   paint(0xffffffff,0);p.setShader(halo);c.drawCircle(0,0,89,p);
   for(int j=0;j<4;j++){
    c.save();c.rotate(-13+j*2);paint(0x3666eaff,0.8f);r.set(-247,-28-j*9,247,28+j*9);c.drawOval(r,p);
    float angle=(time*(.7f+j*.12f)+j*1.73f);
    paint(0x99b8ffff,0);c.drawCircle(247*(float)Math.cos(angle),(28+j*9)*(float)Math.sin(angle),1.9f,p);c.restore();
   }
   for(int j=0;j<31;j++){
    float x=(j*137+time*(9+j%4*4))%460-230,y=(j*43)%160-80;
    paint(0xffbdfaff,0);p.setAlpha((int)(115+88*Math.sin(j+time*2)));c.drawCircle(x,y,0.7f+j%3*.32f,p);
   }
   r.set(-51,-51,51,51);float t=Math.min(1,time/.86f);
   for(int i=0;i<4;i++){
    paint(0x49d5edff,3.5f);c.drawArc(r,-86+90*i,82,false,p);
    if(i<active){paint(0xff51ffe4,3.5f);c.drawArc(r,-86+90*i,82*Math.max(0,Math.min(1,4*t-i)),false,p);}
   }
   c.save();c.rotate(time*50);paint(0x99a3efff,1);c.drawArc(-60,-60,60,60,0,52,false,p);c.drawArc(-60,-60,60,60,180,52,false,p);paint(0xffffffff,0);c.drawCircle(60,0,2.4f,p);c.restore();
   c.translate(0,(float)Math.sin(time*2.5)*2);float z=1-.2f*(1-t)*(1-t);c.scale(z,z);r.set(-37,-37,37,37);
   clip.reset();clip.addRoundRect(r,19,19,Path.Direction.CW);paint(0x96cceaff,1.6f);c.drawPath(clip,p);c.clipPath(clip);paint(0xffffffff,0);c.drawBitmap(logo,null,r,p);c.restore();
  }
  if(animate&&isShown()&&hasWindowFocus())postInvalidateOnAnimation();
 }
 public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)invalidate();}
}
