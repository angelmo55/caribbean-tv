package com.angel.caribbeantv;
final class CatalogWindow {
 static final int SIZE=80;
 static int start(int page,int count){if(count<=0)return 0;return Math.min(Math.max(0,page)*SIZE,((count-1)/SIZE)*SIZE);}
 static int end(int page,int count){return Math.min(count,start(page,count)+SIZE);}
 static int columns(int width){return Math.max(2,Math.min(7,width/126));}
}
