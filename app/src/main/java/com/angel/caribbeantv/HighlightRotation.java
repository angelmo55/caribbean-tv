package com.angel.caribbeantv;
/** Monotonic clock policy, independent of the Activity and lifecycle-safe scheduling. */
final class HighlightRotation {
 static final long INTERVAL=8000,HOLD=12000;
 private int count,index;private long deadline,holdUntil;
 void reset(int size,long now){count=Math.max(0,size);index=0;deadline=now+INTERVAL;holdUntil=0;}
 void interacted(long now){holdUntil=now+HOLD;deadline=Math.max(deadline,now+INTERVAL);}
 boolean ready(long now,boolean active,boolean enabled,boolean busy,boolean controlFocused,boolean inView){
  if(!active||!enabled||busy||controlFocused||!inView){deadline=now+INTERVAL;return false;}
  return count>1&&now>=deadline&&now>=holdUntil;
 }
 int step(int direction,long now){if(count==0)return -1;index=(index+(direction>=0?1:-1)+count)%count;deadline=now+INTERVAL;return index;}
 void select(int selected){if(selected>=0&&selected<count)index=selected;}
 int current(){return count==0?-1:index;}
}
