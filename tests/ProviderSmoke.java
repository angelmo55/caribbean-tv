package com.angel.caribbeantv;
import org.json.*;import java.util.*;import java.io.*;
public final class ProviderSmoke {
 static String fetch(String url,int limit)throws Exception{Process p=new ProcessBuilder("curl","-fsSL","--max-time","25",url).start();ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=p.getInputStream()){byte[] data=new byte[8192];int count=0;for(int n;(n=in.read(data))>=0;){count+=n;if(count>limit){p.destroy();throw new IOException("Limit");}out.write(data,0,n);}}if(p.waitFor()!=0)throw new IOException("Provider HTTP request failed");return out.toString("UTF-8");}
 public static void main(String[] args)throws Exception{
  SaimoCatalog source=new SaimoCatalog(ProviderSmoke::fetch);List<JSONObject> live=source.live("",false);int playable=0,streams=0;for(JSONObject c:live){JSONArray a=c.optJSONArray("streams");if(a!=null&&a.length()>0){playable++;streams+=a.length();}}System.out.println("LIVE records="+live.size()+" playable_records="+playable+" sources="+streams);
  List<JSONObject> sample=source.browse("movie","A");System.out.println("MOVIES letter_A="+sample.size());if(!sample.isEmpty()){JSONObject movie=source.resolve(sample.get(0));System.out.println("MOVIE_SAMPLE sources="+movie.optJSONArray("streams").length());source.populateArtwork(sample.subList(0,Math.min(5,sample.size())));int art=0;for(JSONObject m:sample.subList(0,Math.min(5,sample.size())))if(m.has("poster"))art++;System.out.println("ARTWORK sample="+art+"/"+Math.min(5,sample.size()));}
  List<JSONObject> shows=source.browse("series","A");System.out.println("SERIES letter_A="+shows.size());if(!shows.isEmpty()){JSONObject series=source.resolve(shows.get(0));System.out.println("SERIES_SAMPLE episodes="+series.optJSONArray("videos").length());}
  String config=fetch(SaimoCatalog.CHANNELS+"guia.txt",300000);System.out.println("EPG feeds="+SaimoGuide.feedUrls(config).size());
 }
}
