package com.angel.caribbean.license;
import java.security.*;import java.security.spec.*;import java.util.*;import java.nio.charset.StandardCharsets;
/** Offline signatures are installation-bound. No shared signing secret belongs in the client. */
public final class LicenseCode {
 private static final String ABC="ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
 public static String encode(byte[] input){StringBuilder out=new StringBuilder();int value=0,bits=0;for(byte b:input){value=(value<<8)|(b&255);bits+=8;while(bits>=5){bits-=5;out.append(ABC.charAt((value>>bits)&31));}}if(bits>0)out.append(ABC.charAt((value<<(5-bits))&31));return out.toString();}
 public static byte[] decode(String input){java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();int value=0,bits=0;for(char c:input.toCharArray()){int x=ABC.indexOf(c);if(x<0)throw new IllegalArgumentException("Caracteres inválidos");value=(value<<5)|x;bits+=5;if(bits>=8){bits-=8;out.write((value>>bits)&255);}}if(bits>0&&(value&((1<<bits)-1))!=0)throw new IllegalArgumentException("Código incompleto");byte[] bytes=out.toByteArray();if(!encode(bytes).equals(input))throw new IllegalArgumentException("Tamanho inválido");return bytes;}
 private static int checksum(byte[] b,int length){int crc=0xffff;for(int i=0;i<length;i++){crc^=(b[i]&255)<<8;for(int j=0;j<8;j++)crc=((crc&0x8000)!=0?(crc<<1)^0x1021:crc<<1)&0xffff;}return crc;}
 public static String newId(){byte[] id=new byte[12];new SecureRandom().nextBytes(id);int crc=checksum(id,10);id[10]=(byte)(crc>>8);id[11]=(byte)crc;return formatId(encode(id));}
 private static String clean(String input){return input==null?"":input.toUpperCase(Locale.ROOT).replaceAll("[\\s-]","");}
 private static String formatId(String body){return "CTV-"+body.substring(0,5)+"-"+body.substring(5,10)+"-"+body.substring(10,15)+"-"+body.substring(15);}
 public static String normalizeId(String input){String body=clean(input);if(body.startsWith("CTV"))body=body.substring(3);if(body.length()!=20)throw new IllegalArgumentException("ID de instalação incompleto");byte[] b=decode(body);if(b.length!=12||checksum(b,10)!=((b[10]&255)<<8|(b[11]&255)))throw new IllegalArgumentException("ID digitado incorretamente. Confira com o cliente.");return formatId(body);}
 private static byte[] message(String id){return ("caribbean-tv/full/v1/"+normalizeId(id)).getBytes(StandardCharsets.UTF_8);}
 public static PublicKey publicKey(byte[] der)throws Exception{return KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(der));}
 public static PrivateKey privateKey(byte[] der)throws Exception{return KeyFactory.getInstance("EC").generatePrivate(new PKCS8EncodedKeySpec(der));}
 public static String sign(PrivateKey key,String id)throws Exception{Signature s=Signature.getInstance("SHA256withECDSA");s.initSign(key);s.update(message(id));return "CTV1-"+encode(s.sign());}
 public static String token(String input){if(input!=null){String upper=input.toUpperCase(Locale.ROOT);int at=upper.indexOf("CTV1-");if(at>0){input=input.substring(at);int end=input.indexOf("\n\n");if(end>=0)input=input.substring(0,end);}}String text=clean(input);if(!text.startsWith("CTV1"))throw new IllegalArgumentException("Código de ativação inválido");String body=text.substring(4);if(body.length()<100||body.length()>128)throw new IllegalArgumentException("Código incompleto");decode(body);return "CTV1-"+body;}
 public static boolean verify(PublicKey key,String id,String token){try{byte[] signature=decode(token(token).substring(5));Signature s=Signature.getInstance("SHA256withECDSA");s.initVerify(key);s.update(message(id));return s.verify(signature);}catch(Exception invalid){return false;}}
 private LicenseCode(){}
}
