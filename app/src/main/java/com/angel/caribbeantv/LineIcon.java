package com.angel.caribbeantv;
import android.graphics.*;import android.graphics.drawable.Drawable;
/** Original vector icons, no font-dependent emoji or borrowed application artwork. */
final class LineIcon extends Drawable {
 final String name;final int tint;final Paint p=new Paint(3);LineIcon(String name){this(name,Color.WHITE);}LineIcon(String name,int tint){this.name=name;this.tint=tint;}
 public void draw(Canvas c){c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/64f,getBounds().height()/64f);p.setColor(tint);p.setStrokeWidth(3);p.setStyle(Paint.Style.STROKE);p.setStrokeJoin(Paint.Join.ROUND);
  if(name.equals("home")){Path a=new Path();a.moveTo(7,29);a.lineTo(32,8);a.lineTo(57,29);c.drawPath(a,p);c.drawRoundRect(15,27,49,56,3,3,p);c.drawRect(27,40,37,56,p);}
  else if(name.equals("cast")){Path box=new Path();box.moveTo(8,22);box.lineTo(8,12);box.lineTo(57,12);box.lineTo(57,48);box.lineTo(34,48);c.drawPath(box,p);c.drawArc(7,28,47,68,-90,90,false,p);c.drawArc(7,39,25,57,-90,90,false,p);p.setStyle(Paint.Style.FILL);c.drawCircle(8,54,3,p);}
  else if(name.equals("search")){c.drawCircle(27,27,18,p);c.drawLine(40,40,57,57,p);}
  else if(name.equals("tv")){c.drawRoundRect(7,17,57,51,5,5,p);c.drawLine(20,7,32,17,p);c.drawLine(44,7,32,17,p);c.drawLine(22,58,42,58,p);}
  else if(name.equals("movie")){c.drawCircle(32,32,25,p);Path t=new Path();t.moveTo(25,19);t.lineTo(45,32);t.lineTo(25,45);t.close();c.drawPath(t,p);}
  else if(name.equals("series")){c.drawRoundRect(8,19,56,55,4,4,p);c.drawLine(8,30,56,30,p);c.drawLine(8,19,51,8,p);for(int x=17;x<53;x+=14)c.drawLine(x,14,x+5,23,p);}
  else if(name.equals("clock")){c.drawCircle(32,32,25,p);c.drawLine(32,13,32,32,p);c.drawLine(32,32,45,40,p);}
  else if(name.equals("grid")){for(int x=9;x<50;x+=26)for(int y=9;y<50;y+=26)c.drawRoundRect(x,y,x+20,y+20,3,3,p);}
  else if(name.equals("gear")){c.drawCircle(32,32,17,p);c.drawCircle(32,32,7,p);for(int i=0;i<8;i++){c.save();c.rotate(i*45,32,32);c.drawLine(32,5,32,15,p);c.restore();}}
  else if(name.equals("star")){Path path=new Path();for(int i=0;i<10;i++){double a=(-90+i*36)*Math.PI/180;float r=i%2==0?26:12,x=32+(float)Math.cos(a)*r,y=32+(float)Math.sin(a)*r;if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}path.close();c.drawPath(path,p);}
  else{c.drawRoundRect(7,11,57,53,6,6,p);c.drawLine(16,24,48,24,p);c.drawLine(16,34,42,34,p);c.drawLine(16,44,34,44,p);}c.restore();}
 public void setAlpha(int alpha){p.setAlpha(alpha);}public void setColorFilter(ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
