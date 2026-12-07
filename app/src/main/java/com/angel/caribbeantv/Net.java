package com.angel.caribbeantv;
import java.net.*;import java.io.*;import java.util.*;import java.util.zip.GZIPInputStream;
final class Net {
 static InputStream open(String address,int limit,Map<String,String> headers)throws Exception{return open(address,limit,headers,6000,15000);}
 static InputStream open(String address,int limit,Map<String,String> headers,int connectMs,int readMs)throws Exception{
  for(int attempt=0;;attempt++)try{return connect(address,limit,headers,connectMs,readMs);}catch(Exception error){if(attempt>=1||!ConnectionPolicy.retry(error))throw error;}
 }
 private static InputStream connect(String address,int limit,Map<String,String> headers,int connectMs,int readMs)throws Exception{
  int temporary=0;
  for(int n=0;n<9;n++){
   if(!PlaybackRoutes.isWeb(address))throw new IOException("URL inválida");
   HttpURLConnection c=(HttpURLConnection)new URL(address).openConnection();c.setConnectTimeout(connectMs);c.setReadTimeout(readMs);c.setInstanceFollowRedirects(false);c.setRequestProperty("User-Agent","LumaPlay/1.0");c.setRequestProperty("Accept-Encoding","gzip");
   for(Map.Entry<String,String> h:headers.entrySet())if(!h.getKey().contains("\n")&&!h.getValue().contains("\n"))c.setRequestProperty(h.getKey(),h.getValue());
   int code=c.getResponseCode();if(Arrays.asList(301,302,303,307,308).contains(code)){String location=c.getHeaderField("Location");if(location==null){c.disconnect();throw new IOException("Redireção sem destino");}address=new URL(new URL(address),location).toString();c.disconnect();continue;}
   if(code<200||code>=300){c.disconnect();if(temporary++==0&&ConnectionPolicy.retryStatus(code))continue;throw new IOException("HTTP "+code);}
   InputStream raw=c.getInputStream();InputStream input="gzip".equalsIgnoreCase(c.getContentEncoding())||(c.getContentType()!=null&&c.getContentType().contains("gzip"))||address.matches(".*\\.gz(?:[?#].*)?")?new GZIPInputStream(raw):raw;
   return new FilterInputStream(input){int count;@Override public int read(byte[] b,int off,int len)throws IOException{int r=super.read(b,off,len);if(r>0&&(count+=r)>limit)throw new IOException("Resposta muito grande");return r;}@Override public int read()throws IOException{int r=super.read();if(r>=0&&++count>limit)throw new IOException("Resposta muito grande");return r;}@Override public void close()throws IOException{try{super.close();}finally{c.disconnect();}}};
  }throw new IOException("Muitas redireções");
 }
 static byte[] bytes(String url,int limit)throws Exception{try(InputStream in=open(url,limit,Collections.emptyMap());ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];for(int n;(n=in.read(b))!=-1;)out.write(b,0,n);return out.toByteArray();}}
 static String text(String url,int limit)throws Exception{return new String(bytes(url,limit),"UTF-8");}
}
