package com.angel.caribbeantv;
import java.util.*;import java.nio.file.*;import java.io.*;import java.security.*;import com.angel.caribbean.license.*;import android.content.*;import android.os.SystemClock;
public class OfflineLicenseTests{
 static int checks;
 static void ok(boolean b,String m){if(!b)throw new AssertionError(m);checks++;System.out.println("OK · "+m);}
 static class Prefs implements SharedPreferences,SharedPreferences.Editor{
  Map<String,Object> m=new HashMap<>(),pending=new HashMap<>();
  public String getString(String k,String d){return (String)m.getOrDefault(k,d);}public long getLong(String k,long d){return (Long)m.getOrDefault(k,d);}public int getInt(String k,int d){return (Integer)m.getOrDefault(k,d);}public boolean getBoolean(String k,boolean d){return (Boolean)m.getOrDefault(k,d);}
  public Editor edit(){return this;}public Editor putString(String k,String v){pending.put(k,v);return this;}public Editor putInt(String k,int v){pending.put(k,v);return this;}public Editor putLong(String k,long v){pending.put(k,v);return this;}public Editor putBoolean(String k,boolean v){pending.put(k,v);return this;}public Editor remove(String k){pending.put(k,null);return this;}public boolean commit(){for(String k:pending.keySet()){if(pending.get(k)==null)m.remove(k);else m.put(k,pending.get(k));}pending.clear();return true;}
 }
 static class Ctx extends Context{
  Prefs p=new Prefs();Map<String,byte[]> assets=new HashMap<>();
  Ctx(byte[] secret,byte[] pub){assets.put("offline-code.bin",secret);assets.put("activation-public.der",pub);}
  public SharedPreferences getSharedPreferences(String n,int mode){return p;}
  public android.content.res.AssetManager getAssets(){return new android.content.res.AssetManager(){public InputStream open(String n)throws IOException{if(!assets.containsKey(n))throw new FileNotFoundException(n);return new ByteArrayInputStream(assets.get(n));}};}
 }
 interface Run{void run()throws Exception;}static boolean rejects(Run r){try{r.run();return false;}catch(Exception e){return true;}}
 public static void main(String[] args)throws Exception{
  byte[] secret=Files.readAllBytes(Paths.get("app/src/main/assets/offline-code.bin"));
  byte[] issuer=Files.readAllBytes(Paths.get("../CaribbeanAtivador/app/src/main/assets/offline-code.bin"));
  byte[] pub=Files.readAllBytes(Paths.get("app/src/main/assets/activation-public.der"));
  ok(Arrays.equals(secret,issuer),"Client and issuer use the same offline code seed");
  ok(ShortLicense.ALPHABET.length()==32,"Unambiguous alphabet has 32 symbols");
  ok(ShortLicense.normalize(" a7 k9-mx\n").equals("A7K9MX"),"Whitespace and lowercase normalize correctly");
  Set<String> ids=new HashSet<>();for(int i=0;i<2000;i++){String id=ShortLicense.id();okFormat(id);ids.add(id);for(int kind=1;kind<=3;kind++){String code=ShortLicense.issue(issuer,id,kind);okFormat(code);if(ShortLicense.verify(secret,id,code)!=kind)throw new AssertionError("Mode mismatch");}}
  ok(ids.size()>1990,"Random IDs remain installation-specific in sample");
  ok(ShortLicense.duration(ShortLicense.TRIAL)==18000000L,"Trial lasts exactly 5 hours");
  ok(ShortLicense.duration(ShortLicense.PAID)==7776000000L,"Plan lasts exactly 90 days");
  ok(!ShortLicense.active(1000,1000,false)&&!ShortLicense.active(1000,999,true),"Expiry boundary and clock rollback block access");
  ok(ShortLicense.remind(2,8*ShortLicense.DAY,ShortLicense.DAY),"Reminder begins with 7 days remaining");
  ok(!ShortLicense.remind(2,9*ShortLicense.DAY,ShortLicense.DAY)&&!ShortLicense.remind(1,2*ShortLicense.DAY,ShortLicense.DAY),"No premature paid or trial renewal warning");
  Ctx c=new Ctx(secret,pub);ok(!LicenseStore.active(c),"Fresh installation is gated");
  String id=LicenseStore.id(c),trial=ShortLicense.issue(issuer,id,1);long before=System.currentTimeMillis();LicenseStore.activate(c,trial);
  ok(LicenseStore.active(c)&&LicenseStore.kind(c)==1,"Issuer trial code activates actual client LicenseStore");
  ok(LicenseStore.expires(c)>=before+18000000L&&LicenseStore.expires(c)<before+18005000L,"Trial expiry is anchored at redemption");
  ok(!LicenseStore.id(c).equals(id),"Challenge rotates after redemption");
  ok(rejects(()->LicenseStore.activate(c,trial)),"Consumed code cannot be replayed");
  String secondTrial=ShortLicense.issue(issuer,LicenseStore.id(c),1);
  ok(rejects(()->LicenseStore.activate(c,secondTrial)),"Second free trial in same installation is refused");
  String paid=ShortLicense.issue(issuer,LicenseStore.id(c),2);LicenseStore.activate(c,paid);long paidEnd=LicenseStore.expires(c);
  ok(LicenseStore.active(c)&&LicenseStore.kind(c)==2,"Paid activation upgrades trial to 90 days");
  ok(paidEnd>=System.currentTimeMillis()+ShortLicense.duration(2)-1000,"Upgrade receives full paid duration");
  String renew=ShortLicense.issue(issuer,LicenseStore.id(c),2);LicenseStore.activate(c,renew);
  ok(LicenseStore.expires(c)==paidEnd+ShortLicense.duration(2),"Early renewal adds exactly 90 days");
  String block=ShortLicense.issue(issuer,LicenseStore.id(c),3);LicenseStore.activate(c,block);
  ok(!LicenseStore.active(c),"Manual block code stops access when entered on client");
  String again=ShortLicense.issue(issuer,LicenseStore.id(c),2);LicenseStore.activate(c,again);
  ok(LicenseStore.active(c),"New owner code can renew a manually blocked installation");
  c.p.edit().putLong("expires",System.currentTimeMillis()-1).commit();
  ok(!LicenseStore.active(c),"Expired local client cannot remain active");
  Ctx locked=new Ctx(secret,pub);String blockedId=LicenseStore.id(locked);for(int i=0;i<5;i++)rejects(()->LicenseStore.activate(locked,"111111"));
  ok(rejects(()->LicenseStore.activate(locked,ShortLicense.issue(issuer,blockedId,2))),"Five failures rate-limit even a valid next guess");
  Ctx clock=new Ctx(secret,pub);LicenseStore.activate(clock,ShortLicense.issue(issuer,LicenseStore.id(clock),2));
  clock.p.edit().putLong("clockHigh",System.currentTimeMillis()+10*ShortLicense.DAY).commit();
  ok(!LicenseStore.active(clock)&&LicenseStore.clockBlocked(clock),"Rolling wall clock back cannot extend an active plan");
  // Exercise actual legacy migration with a valid legacy signature, not a boolean fixture.
  KeyPairGenerator k=KeyPairGenerator.getInstance("EC");k.initialize(256);KeyPair pair=k.generateKeyPair();
  Ctx legacy=new Ctx(secret,pair.getPublic().getEncoded());java.lang.reflect.Field f=LicenseStore.class.getDeclaredField("verifier");f.setAccessible(true);f.set(null,pair.getPublic());
  String old=LicenseCode.newId();legacy.p.edit().putString("installation",old).putString("license",LicenseCode.sign(pair.getPrivate(),old)).commit();
  ok(LicenseStore.active(legacy)&&LicenseStore.kind(legacy)==2,"Existing genuine activation migrates to paid plan without retyping");
  long end=LicenseStore.expires(legacy);ok(end>System.currentTimeMillis()+89*ShortLicense.DAY,"Legacy migration grants 90 days from first opening");
  legacy.p.edit().putLong("expires",System.currentTimeMillis()-1).commit();ok(!LicenseStore.active(legacy),"Legacy signature never silently reactivates an expired migration");
  ok(LicenseReminder.schedules>=5,"Redemption reschedules plan reminders");
  System.out.println("PASS: "+checks+" offline activation, migration, expiry, trial, renewal and blocking checks plus 6000 cross-mode issue/verify cases.");
 }
 static void okFormat(String id){if(!ShortLicense.valid(id)||id.length()!=6)throw new AssertionError("Not six characters");}
}
