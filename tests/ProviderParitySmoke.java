package com.angel.caribbeantv;
import java.io.*;import java.util.*;import org.json.*;
/** Actual current provider metadata/EPG checks; does not claim all media links play. */
public final class ProviderParitySmoke {
 static String fetch(String url,int limit)throws Exception{Process process=new ProcessBuilder("curl","-fsSL","--retry","1","--connect-timeout","6","--max-time","22",url).start();ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=process.getInputStream()){byte[] b=new byte[8192];for(int n;(n=in.read(b))!=-1;){out.write(b,0,n);if(out.size()>limit){process.destroy();throw new IOException("limit");}}}if(process.waitFor()!=0)throw new IOException("Provider request failed");return out.toString("UTF-8");}
 public static void main(String[] args)throws Exception{
  SaimoCatalog catalog=new SaimoCatalog(ProviderParitySmoke::fetch);
  List<JSONObject> highlights=catalog.highlights();if(highlights.isEmpty())throw new AssertionError("Empty home");System.out.println("HOME highlights="+highlights.size());
  for(String type:new String[]{"movie","series","anime","dorama"}){List<JSONObject> entries=catalog.browse(type,type.equals("movie")?"#":"A");if(entries.isEmpty())throw new AssertionError("Empty "+type);JSONObject detail=catalog.resolve(entries.get(0));int count=type.equals("movie")?detail.getJSONArray("streams").length():detail.getJSONArray("videos").length();if(count==0)throw new AssertionError("Empty detail "+type);System.out.println(type+" catalogue_entries="+entries.size()+" sample_"+(type.equals("movie")?"sources":"episodes")+"="+count);}
  List<JSONObject> channels=catalog.live("",false);int sources=0;for(JSONObject item:channels)if(item.optJSONArray("streams")!=null)sources+=item.getJSONArray("streams").length();if(channels.isEmpty()||sources==0)throw new AssertionError("Empty channels");System.out.println("LIVE channels="+channels.size()+" published_sources="+sources);
  for(String channel:new String[]{"History","Discovery Channel","AMC"}){SaimoCatalog.Guide guide=catalog.guide(channel);int current=0;long now=System.currentTimeMillis();for(SaimoGuide.Programme p:guide.programmes)if(p.start<=now&&p.end>now)current++;System.out.println("EPG "+channel+" programmes="+guide.programmes.size()+" current="+current+" source="+guide.source);if(channel.equals("History")&&current==0)throw new AssertionError("History current EPG absent");}
  System.out.println("PASS: actual current provider catalogue, detail, channels and EPG retrieval.");
 }
}
