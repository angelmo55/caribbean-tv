package com.angel.caribbeantv;

/** Shared idle timeout for the full-screen channel drawer and programme badge. */
final class LiveOsd {
 static final long TIMEOUT=5000;
 boolean channels,info;long deadline;
 void open(long now){channels=true;info=true;deadline=now+TIMEOUT;}
 void showInfo(long now){info=true;deadline=now+TIMEOUT;}
 void interact(long now){if(channels||info)deadline=now+TIMEOUT;}
 void expire(long now){if(now>=deadline)close();}
 void close(){channels=false;info=false;deadline=0;}
}
