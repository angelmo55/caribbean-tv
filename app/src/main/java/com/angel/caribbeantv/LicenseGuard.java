package com.angel.caribbeantv;
import android.app.*;import android.content.*;import android.os.*;import java.lang.ref.WeakReference;
/** Checks foreground and active in-app playback every 15 seconds, never waits for the next launch. */
final class LicenseGuard implements Application.ActivityLifecycleCallbacks,Runnable {
 final App app;WeakReference<Activity> visible=new WeakReference<>(null);boolean routing;
 LicenseGuard(App app){this.app=app;app.registerActivityLifecycleCallbacks(this);app.main.post(this);LicenseReminder.schedule(app);}
 boolean protectedScreen(Activity a){return a instanceof MainActivity||a instanceof PlayerActivity||a instanceof CastControlActivity;}
 void check(Activity a){if(a==null||a.isFinishing()||!protectedScreen(a)||routing)return;if(!LicenseStore.active(a)){routing=true;try{if(a instanceof PlayerActivity)((PlayerActivity)a).release();app.casting.disconnect();app.session=null;a.startActivity(new Intent(a,ActivationActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));a.finish();}finally{routing=false;}}}
 public void run(){try{Activity a=visible.get();if(LicenseStore.expires(app)>0&&!LicenseStore.active(app)){app.casting.disconnect();check(a);}else check(a);if(a!=null&&!a.isFinishing()&&protectedScreen(a)&&LicenseStore.active(a))LicenseReminder.foreground(a);}finally{app.main.postDelayed(this,15000);}}
 public void onActivityResumed(Activity a){visible=new WeakReference<>(a);check(a);if(protectedScreen(a)&&!a.isFinishing())LicenseReminder.foreground(a);}
 public void onActivityPaused(Activity a){if(visible.get()==a)visible.clear();}
 public void onActivityCreated(Activity a,Bundle b){}public void onActivityStarted(Activity a){}public void onActivityStopped(Activity a){}public void onActivitySaveInstanceState(Activity a,Bundle b){}public void onActivityDestroyed(Activity a){if(visible.get()==a)visible.clear();}
}
