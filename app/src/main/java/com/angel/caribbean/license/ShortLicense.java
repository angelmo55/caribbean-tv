package com.angel.caribbean.license;
import java.security.*;import javax.crypto.Mac;import javax.crypto.spec.SecretKeySpec;import java.util.Locale;
/** Compact offline challenge/response. Shared verifier secret is recoverable from an APK;
 * this is convenience licensing, not public-key signature strength or remote revocation. */
public final class ShortLicense {
 public static final String ALPHABET="ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
 public static final int TRIAL=1,PAID=2,BLOCK=3;
 public static final long HOUR=3600000L,DAY=24*HOUR;
 public static String normalize(String s){if(s==null)return "";return s.toUpperCase(Locale.ROOT).replaceAll("[\\s-]","");}
 public static String id(){return encode(new SecureRandom().nextInt()&0x3fffffff);}
 public static String encode(int n){StringBuilder s=new StringBuilder();for(int i=0;i<6;i++){s.append(ALPHABET.charAt(n&31));n>>>=5;}return s.reverse().toString();}
 public static boolean valid(String s){if(s==null||s.length()!=6)return false;for(int i=0;i<6;i++)if(ALPHABET.indexOf(s.charAt(i))<0)return false;return true;}
 public static String issue(byte[] secret,String raw,int kind)throws Exception{
  String id=normalize(raw);if(!valid(id))throw new IllegalArgumentException("O ID deve ter 6 caracteres.");
  if(kind<TRIAL||kind>BLOCK)throw new IllegalArgumentException("Modalidade inválida");
  if(secret==null||secret.length<32)throw new GeneralSecurityException("Chave de ativação indisponível");
  Mac h=Mac.getInstance("HmacSHA256");h.init(new SecretKeySpec(secret,"HmacSHA256"));byte[] b=h.doFinal(("caribbean-short-v2/"+id+"/"+kind).getBytes("UTF-8"));
  int v=((b[0]&63)<<24)|((b[1]&255)<<16)|((b[2]&255)<<8)|(b[3]&255);return encode(v);
 }
 public static int verify(byte[] secret,String id,String input)throws Exception{
  String code=normalize(input);if(!valid(code))return 0;
  for(int kind:new int[]{BLOCK,PAID,TRIAL})if(MessageDigest.isEqual(issue(secret,id,kind).getBytes("UTF-8"),code.getBytes("UTF-8")))return kind;
  return 0;
 }
 public static long duration(int kind){return kind==TRIAL?5*HOUR:kind==PAID?90*DAY:0;}
 public static boolean active(long expires,long now,boolean rollback){return !rollback&&expires>now;}
 public static int days(long expires,long now){if(expires<=now)return 0;return (int)Math.min(Integer.MAX_VALUE,(expires-now+DAY-1)/DAY);}
 public static boolean remind(int kind,long expires,long now){return kind==PAID&&expires>now&&expires-now<=7*DAY;}
}
