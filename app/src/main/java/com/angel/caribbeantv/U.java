package com.angel.caribbeantv;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.view.*;import android.widget.*;
final class U {
 static final int BG=0xff070b17,PANEL=0xb0202b40,TEXT=0xfff0f5ff,MUTED=0xff9eafc7,ACCENT=0xff6ee1d4;
 static int dp(Context c,float x){return (int)(x*c.getResources().getDisplayMetrics().density+.5f);}
 static GradientDrawable bg(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(radius);return g;}
 static TextView text(Context c,String s,int size,int color){TextView t=new TextView(c);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
 static TextView heading(Context c,String s,int size){TextView t=text(c,s,size,TEXT);t.setTypeface(null,1);return t;}
 static LinearLayout col(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(1);return l;}
 static LinearLayout row(Context c){LinearLayout l=new LinearLayout(c);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 static Button button(Context c,String s,Runnable action){Button b=new Button(c);b.setText(s);b.setTextSize(13);b.setTextColor(TEXT);b.setAllCaps(false);b.setMinHeight(dp(c,48));b.setMinimumHeight(dp(c,48));Glass.focus(b);b.setPadding(dp(c,16),dp(c,5),dp(c,16),dp(c,5));b.setOnClickListener(v->action.run());return b;}
 static void pad(View v,int p){int d=dp(v.getContext(),p);v.setPadding(d,d,d,d);}
 static void gap(LinearLayout l,int h){View v=new View(l.getContext());l.addView(v,new LinearLayout.LayoutParams(1,dp(l.getContext(),h)));}
 static String tr(Context c,String p,String e,String n){return Words.get(c,p,e,n);}
 static void message(Context c,String title,String body){new AlertDialog.Builder(c).setTitle(title).setMessage(body).setPositiveButton("OK",null).show();}
 static String time(long ms){long s=Math.max(0,ms)/1000;return s>=3600?String.format(java.util.Locale.ROOT,"%d:%02d:%02d",s/3600,s/60%60,s%60):String.format(java.util.Locale.ROOT,"%02d:%02d",s/60,s%60);}
}
