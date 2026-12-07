package com.angel.caribbeantv;
import android.app.*;import android.content.*;import android.os.*;import com.angel.caribbean.license.ShortLicense;
public final class LicenseReminder extends BroadcastReceiver {
 static final int NOTICE=901;static final String CHANNEL="plan-expiry";
 static PendingIntent alarm(Context c){return PendingIntent.getBroadcast(c,NOTICE,new Intent(c,LicenseReminder.class).setAction("caribbean.PLAN_CHECK"),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static void schedule(Context c){try{AlarmManager a=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);a.cancel(alarm(c));long end=LicenseStore.expires(c);if(end<=0)return;long start=Math.max(System.currentTimeMillis()+60000,end-7*ShortLicense.DAY);a.setInexactRepeating(AlarmManager.RTC_WAKEUP,start,AlarmManager.INTERVAL_DAY,alarm(c));}catch(Exception ignored){}}
 static String day(long now){return new java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.ROOT).format(new java.util.Date(now));}
 static String message(Context c){return LicenseStore.status(c)+"\nRenove pelo WhatsApp: contato não configurado";}
 static boolean due(Context c,long t){return ShortLicense.remind(LicenseStore.kind(c),LicenseStore.expires(c),t)||LicenseStore.expires(c)>0&&LicenseStore.expires(c)<=t;}
 static void foreground(Activity a){long t=LicenseStore.now(a);if(!due(a,t)||!LicenseStore.active(a))return;String day=day(t);if(day.equals(LicenseStore.prefs(a).getString("dialogDay","")))return;LicenseStore.prefs(a).edit().putString("dialogDay",day).apply();new AlertDialog.Builder(a).setTitle("Seu plano está perto de vencer").setMessage(message(a)).setNegativeButton("Continuar assistindo",null).setPositiveButton("Minha conta",(d,w)->a.startActivity(new Intent(a,ActivationActivity.class).putExtra("account",true))).show();}
 @Override public void onReceive(Context c,Intent intent){if("android.intent.action.BOOT_COMPLETED".equals(intent.getAction()))schedule(c);post(c);}
 static void post(Context c){long t=LicenseStore.now(c);if(!due(c,t))return;String day=day(t);if(day.equals(LicenseStore.prefs(c).getString("noticeDay","")))return;
  if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED)return;
  try{NotificationManager n=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);if(Build.VERSION.SDK_INT>=26)n.createNotificationChannel(new NotificationChannel(CHANNEL,"Validade do plano",NotificationManager.IMPORTANCE_DEFAULT));PendingIntent open=PendingIntent.getActivity(c,NOTICE,new Intent(c,ActivationActivity.class).putExtra("account",true),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
   Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,CHANNEL):new Notification.Builder(c);
   b.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(LicenseStore.active(c)?"Caribbean TV · Renove seu plano":"Caribbean TV · Acesso expirado").setContentText(message(c)).setStyle(new Notification.BigTextStyle().bigText(message(c))).setAutoCancel(true).setContentIntent(open);
   n.notify(NOTICE,b.build());LicenseStore.prefs(c).edit().putString("noticeDay",day).apply();
  }catch(Exception ignored){}
 }
}
