package com.angel.caribbeantv;
import android.content.Context;import android.graphics.*;import android.graphics.drawable.*;import android.view.*;import android.widget.*;
/** Translucent layers use gradients, avoiding expensive per-frame backdrop blur on TV sticks. */
final class Glass {
 static final int MINT=0xff71f6d5,INK=0xff070b17;
 static GradientDrawable panel(Context c,boolean focus){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{focus?0xdd234b52:0xd124455f,focus?0xc524234d:0xdb211d43});d.setCornerRadius(U.dp(c,12));d.setStroke(U.dp(c,focus?2:1),focus?MINT:0xa47e9ab5);return d;}
 static void primary(Button button) {
  Context context=button.getContext();
  StateListDrawable colors=new StateListDrawable();
  for (boolean focused:new boolean[]{true,false}) {
   GradientDrawable fill=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
     new int[]{0xffa0ffe7,0xff49eec4});
   fill.setCornerRadius(U.dp(context,12));
   fill.setStroke(U.dp(context,focused?3:1),focused?0xffffffff:0xff91ffe6);
   colors.addState(focused?new int[]{android.R.attr.state_focused}:new int[]{},fill);
  }
  button.setBackground(colors);
  button.setTextColor(0xff071d24);
  button.setTypeface(null,Typeface.BOLD);
 }
 static Drawable focusBorder(Context c){GradientDrawable d=new GradientDrawable();d.setColor(0x00000000);d.setCornerRadius(U.dp(c,10));d.setStroke(U.dp(c,2),MINT);return d;}
 static Drawable selector(Context c){StateListDrawable s=new StateListDrawable();s.addState(new int[]{android.R.attr.state_focused},panel(c,true));s.addState(new int[]{android.R.attr.state_selected},panel(c,true));s.addState(new int[]{},panel(c,false));return s;}
 static void focus(View v){v.setFocusable(true);v.setBackground(selector(v.getContext()));v.setOnFocusChangeListener((view,on)->{view.setElevation(U.dp(view.getContext(),on?8:0));if(App.instance.prefs.getBoolean("animations",true))view.animate().scaleX(on?1.025f:1f).scaleY(on?1.025f:1f).setDuration(150).start();else{view.setScaleX(1);view.setScaleY(1);}});}
 static ImageButton icon(Context c,String symbol,String description,Runnable action){ImageButton b=new ImageButton(c);b.setImageDrawable(new LineIcon(symbol,0xffe5f4fb));b.setScaleType(ImageView.ScaleType.FIT_CENTER);b.setPadding(U.dp(c,10),U.dp(c,10),U.dp(c,10),U.dp(c,10));b.setContentDescription(description);b.setOnClickListener(v->action.run());focus(b);return b;}
 static final class Sky extends View {
  final Paint paint=new Paint(3);Sky(Context c){super(c);setLayerType(View.LAYER_TYPE_NONE,null);}
  @Override public void onDraw(Canvas canvas){int w=getWidth(),h=getHeight();canvas.drawColor(INK);paint.setShader(new RadialGradient(w*.8f,h*.06f,w*.7f,new int[]{0xff18324b,0xff101325,INK},null,Shader.TileMode.CLAMP));canvas.drawRect(0,0,w,h,paint);paint.setShader(new RadialGradient(w*.04f,h*.72f,w*.4f,new int[]{0x40232e69,0x00382767},null,Shader.TileMode.CLAMP));canvas.drawRect(0,0,w,h,paint);paint.setShader(null);java.util.Random r=new java.util.Random(29);for(int i=0;i<80;i++){paint.setColor(0x506c8aa7);canvas.drawCircle(r.nextFloat()*w,r.nextFloat()*h,.5f+r.nextFloat(),paint);}}
 }
}
