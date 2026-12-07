package com.angel.caribbeantv;
final class VideoLayout {
 static final int FIT=0,FILL=1,ZOOM=2;
 static int[] dimensions(int w,int h,float aspect,int mode){if(w<=0||h<=0)return new int[]{1,1};if(Float.isNaN(aspect)||Float.isInfinite(aspect)||aspect<.3f||aspect>5f)aspect=16f/9f;double scale=mode==FIT?Math.min(w/aspect,h):Math.max(w/aspect,h);if(mode==ZOOM)scale*=1.15;int height=Math.max(1,(int)Math.ceil(scale)),width=Math.max(1,(int)Math.ceil(scale*aspect));return new int[]{width,height};}
}
