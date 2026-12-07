package com.angel.caribbeantv;

import android.animation.*;
import android.app.Activity;
import android.graphics.Color;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;

/** A short, local-only intro; no network, sound, loop or delayed navigation. */
final class BrandIntro {
 private FrameLayout cover;private AnimatorSet animation;
 void show(Activity activity){
  ViewGroup decor=(ViewGroup)activity.getWindow().getDecorView();
  cover=new FrameLayout(activity);cover.setBackgroundColor(0xff09121f);
  cover.setClickable(true);cover.setFocusableInTouchMode(true);
  cover.setContentDescription("Caribbean TV · Iniciando");
  LinearLayout brand=U.col(activity);brand.setGravity(Gravity.CENTER);
  ImageView mark=new ImageView(activity);mark.setImageResource(R.drawable.logo);
  mark.setScaleType(ImageView.ScaleType.FIT_CENTER);
  brand.addView(mark,new LinearLayout.LayoutParams(U.dp(activity,160),U.dp(activity,160)));
  TextView title=U.heading(activity,"Caribbean TV",32);title.setTextColor(Color.WHITE);
  title.setGravity(Gravity.CENTER);brand.addView(title);
  TextView caption=U.text(activity,"Sua próxima história começa aqui",12,Glass.MINT);
  caption.setGravity(Gravity.CENTER);U.pad(caption,10);brand.addView(caption);
  cover.addView(brand,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER));
  decor.addView(cover,new ViewGroup.LayoutParams(-1,-1));cover.requestFocus();
  cover.setOnKeyListener((v,key,event)->{if(key==android.view.KeyEvent.KEYCODE_BACK){close();return true;}return true;});
  AnimatorSet reveal=new AnimatorSet();
  reveal.playTogether(ObjectAnimator.ofFloat(mark,"alpha",0f,1f),
   ObjectAnimator.ofFloat(mark,"scaleX",.76f,1f),ObjectAnimator.ofFloat(mark,"scaleY",.76f,1f),
   ObjectAnimator.ofFloat(mark,"rotation",-7f,0f),ObjectAnimator.ofFloat(brand,"translationY",18f,0f),
   ObjectAnimator.ofFloat(title,"alpha",0f,1f),ObjectAnimator.ofFloat(caption,"alpha",0f,1f));
  reveal.setDuration(850);reveal.setInterpolator(new DecelerateInterpolator());
  ObjectAnimator fade=ObjectAnimator.ofFloat(cover,"alpha",1f,0f);fade.setStartDelay(100);fade.setDuration(220);
  animation=new AnimatorSet();animation.playSequentially(reveal,fade);
  animation.addListener(new AnimatorListenerAdapter(){@Override public void onAnimationEnd(Animator a){remove();}});
  animation.start();
 }
 private void remove(){if(cover!=null){ViewGroup parent=(ViewGroup)cover.getParent();if(parent!=null)parent.removeView(cover);cover=null;}}
 void close(){if(animation!=null){animation.cancel();animation=null;}remove();}
}
