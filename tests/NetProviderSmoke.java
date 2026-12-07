package com.angel.caribbeantv;
import java.net.*;import java.io.*;import java.nio.file.*;import java.util.*;import org.json.*;
/** Real HttpURLConnection/Net/CatalogDisk path, no curl substitution. */
public final class NetProviderSmoke {
 public static void main(String[] args)throws Exception{
  String proxy=System.getenv("HTTPS_PROXY");if(proxy==null)proxy=System.getenv("https_proxy");if(proxy!=null&&!proxy.isEmpty()){URI p=URI.create(proxy);System.setProperty("https.proxyHost",p.getHost());System.setProperty("https.proxyPort",String.valueOf(p.getPort()>0?p.getPort():80));if(p.getUserInfo()!=null){String[] info=p.getUserInfo().split(":",2);Authenticator.setDefault(new Authenticator(){protected PasswordAuthentication getPasswordAuthentication(){return new PasswordAuthentication(info[0],(info.length>1?info[1]:"").toCharArray());}});}}
  CatalogDisk cache=new CatalogDisk(Files.createTempDirectory("caribbean-live-net").toFile(),(url,limit)->Net.open(url,limit,Collections.emptyMap()));SaimoCatalog c=new SaimoCatalog((url,limit)->CatalogText.read(cache,url,limit),cache);
  int highlights=c.highlights().size(),movies=c.browse("movie","#").size(),channels=c.live("",false).size();SaimoCatalog.Guide guide=c.guide("History");boolean now=false;long time=System.currentTimeMillis();for(SaimoGuide.Programme p:guide.programmes)if(p.start<=time&&p.end>time)now=true;
  if(highlights==0||movies==0||channels==0||!now)throw new AssertionError("Net transport contract failed");System.out.println("PASS: actual app Net/HttpURLConnection transport, streaming cache, home="+highlights+", movies="+movies+", channels="+channels+", current History EPG="+now+".");
 }
}
