package com.angel.caribbeantv;
import android.content.*;import android.os.SystemClock;import java.io.*;import java.security.PublicKey;import java.util.Properties;import com.angel.caribbean.license.*;
final class LicenseStore {
 private static PublicKey verifier;
 static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("caribbean.activation",0);}
 static byte[] secret(Context c)throws Exception{try(InputStream in=c.getAssets().open("offline-code.bin");ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[64];for(int n;(n=in.read(b))!=-1;)out.write(b,0,n);return out.toByteArray();}}
 static synchronized String id(Context c){String id=prefs(c).getString("shortId","");if(!ShortLicense.valid(id)){id=ShortLicense.id();if(!prefs(c).edit().putString("shortId",id).commit())throw new IllegalStateException("Não foi possível salvar o ID");}return id;}
 static synchronized PublicKey verifier(Context c)throws Exception{if(verifier==null)try(InputStream in=c.getAssets().open("activation-public.der");ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[1024];for(int n;(n=in.read(b))!=-1;)out.write(b,0,n);verifier=LicenseCode.publicKey(out.toByteArray());}return verifier;}
 private static synchronized void migrate(Context c){
  android.content.SharedPreferences p=prefs(c);if(p.getBoolean("v2migrated",false))return;
  long now=System.currentTimeMillis();boolean old=false;
  try{old=LicenseCode.verify(verifier(c),p.getString("installation",""),p.getString("license",""));}catch(Exception ignored){}
  android.content.SharedPreferences.Editor e=p.edit().putBoolean("v2migrated",true);
  if(old)e.putInt("kind",ShortLicense.PAID).putLong("expires",now+ShortLicense.duration(ShortLicense.PAID)).putLong("clockHigh",now).putLong("clockAnchor",SystemClock.elapsedRealtime()).putBoolean("clockBlocked",false);
  e.commit();
 }
 /** Persist wall-clock high water plus a monotonic anchor. Backward clock changes block access.
  * Without a server or hardware trusted clock, clearing data/modified APKs cannot be prevented. */
 static synchronized long now(Context c){
  migrate(c);android.content.SharedPreferences p=prefs(c);long wall=System.currentTimeMillis(),high=p.getLong("clockHigh",0),elapsed=SystemClock.elapsedRealtime(),anchor=p.getLong("clockAnchor",elapsed);
  boolean backwards=wall+300000L<high;
  long expected=anchor<=elapsed?high+elapsed-anchor:high;
  if(wall+300000L<expected)backwards=true;
  long safe=Math.max(wall,expected);
  if(p.getLong("expires",0)>0)p.edit().putLong("clockHigh",safe).putLong("clockAnchor",elapsed).putBoolean("clockBlocked",p.getBoolean("clockBlocked",false)||backwards).commit();
  return safe;
 }
 static boolean active(Context c){long t=now(c);return ShortLicense.active(prefs(c).getLong("expires",0),t,prefs(c).getBoolean("clockBlocked",false));}
 static int kind(Context c){migrate(c);return prefs(c).getInt("kind",0);}
 static long expires(Context c){migrate(c);return prefs(c).getLong("expires",0);}
 static boolean clockBlocked(Context c){now(c);return prefs(c).getBoolean("clockBlocked",false);}
 static String status(Context c){
  long t=now(c),end=expires(c);if(clockBlocked(c))return "Relógio alterado. Corrija a data e solicite uma nova ativação.";
  if(kind(c)==ShortLicense.BLOCK)return "Acesso bloqueado. Entre em contato com o responsável.";
  if(end<=0)return "Aguardando ativação";
  if(end<=t)return "Acesso expirado. Entre em contato para renovar.";
  String date=new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm",java.util.Locale.getDefault()).format(new java.util.Date(end));
  if(kind(c)==ShortLicense.TRIAL){long minutes=Math.max(1,(end-t+59999)/60000);return "Teste grátis de 5 horas · Restam "+minutes/60+" h "+minutes%60+" min\nExpira em: "+date;}
  return "Plano de 90 dias · Expira em "+ShortLicense.days(end,t)+" dias\nVálido até: "+date;
 }
 static synchronized void activate(Context c,String input)throws Exception{
  long t=now(c);android.content.SharedPreferences p=prefs(c);
  long lock=p.getLong("tryUntil",0);if(lock>t)throw new IllegalArgumentException("Muitas tentativas. Aguarde "+Math.max(1,(lock-t+59999)/60000)+" minutos.");
  int mode=ShortLicense.verify(secret(c),id(c),input);
  if(mode==0){int failures=lock>0?1:p.getInt("tries",0)+1;p.edit().putInt("tries",failures>=5?0:failures).putLong("tryUntil",failures>=5?t+15*60000L:0).commit();throw new IllegalArgumentException("Código inválido. Confira os 6 caracteres e o ID atual com o responsável.");}
  if(mode==ShortLicense.TRIAL&&p.getBoolean("trialUsed",false))throw new IllegalArgumentException("O teste gratuito já foi utilizado nesta instalação.");
  if(mode==ShortLicense.TRIAL&&active(c)&&kind(c)==ShortLicense.PAID)throw new IllegalArgumentException("Seu plano de 90 dias já está ativo.");
  long start=mode==ShortLicense.PAID&&active(c)&&kind(c)==ShortLicense.PAID?Math.max(t,expires(c)):t;
  long end=mode==ShortLicense.BLOCK?0:start+ShortLicense.duration(mode);
  android.content.SharedPreferences.Editor e=p.edit().putInt("kind",mode).putLong("expires",end).putLong("clockHigh",System.currentTimeMillis()).putLong("clockAnchor",SystemClock.elapsedRealtime()).putBoolean("clockBlocked",false).putString("shortId",ShortLicense.id()).putInt("tries",0).putLong("tryUntil",0).remove("license");
  if(mode==ShortLicense.TRIAL)e.putBoolean("trialUsed",true);
  if(!e.commit())throw new IOException("Não foi possível salvar a ativação.");
  LicenseReminder.schedule(c);
 }
 static Properties payment(Context c){Properties p=new Properties();try(InputStream in=c.getAssets().open("payment.properties")){p.load(in);}catch(Exception ignored){}return p;}
}
