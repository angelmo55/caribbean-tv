package com.angel.caribbeantv;
import java.io.*;import java.util.*;import org.json.*;
public final class ResumeTests {
 static int checks;static void ok(boolean value,String message){if(!value)throw new AssertionError(message);checks++;System.out.println("OK · "+message);}
 static SaimoCatalog fixture(String index,String header){return new SaimoCatalog((url,limit)->"base: 2 https://media.example/",(url,limit)->{
  if(url.endsWith("series-P.txt"))return new StringReader(index);
  if(url.endsWith("series-P-4.txt"))return new StringReader(header);
  if(url.endsWith("links-animes.txt"))return new StringReader("@Percy Anime\t2020\t123\n1\t2\tdub\t2:10\n");
  throw new IOException("Unexpected stale chunk requested: "+url);
 });}
 public static void main(String[] args)throws Exception {
  String index="Percy Jackson e os Olimpianos\t2023\t4\t18\n";
  String header="@Percy Jackson e os Olimpianos\t2023\n1\t1\tdub\t2:10\n1\t2\tdub\t2:11\n2\t3\tdub\t2:12\n";
  SaimoCatalog catalog=fixture(index,header);JSONObject original=catalog.browse("series","P").get(0);
  String id=original.getString("id"),episode=id+":2:3";
  JSONObject saved=new JSONObject(original.toString()).put("_saimoChunk","1").put("_resumeEpisode",episode);
  JSONObject result=catalog.resolve(saved);
  ok(result.getJSONArray("videos").length()==3,"Saved series loads episodes after provider moves its chunk");
  ok(result.optString("_saimoChunk").equals("4"),"Saved chunk is rebound to current index");
  ok(saved.optString("_saimoChunk").equals("1"),"Resolving does not mutate saved object before success");
  ok(result.optString("id").equals(id)&&result.optString("_resumeEpisode").equals(episode),"Parent and resumed episode IDs survive rebinding");
  JSONObject ep=result.getJSONArray("videos").getJSONObject(2);
  ok(ep.optString("id").equals(episode)&&ep.optInt("season")==2&&ep.optInt("episode")==3,"Saved episode maps to the same season and number");
  PlaybackSession session=new PlaybackSession(result,Repository.episodes(result),2,false);
  ok(session.progressKey().equals("progress:"+episode),"Player uses the original progress key after repair");
  saved.remove("_saimoYear");saved.put("year","2024");result=catalog.resolve(saved);
  ok(result.getJSONArray("videos").length()==3&&result.optString("_saimoYear").equals("2023"),"Legacy history recovers provider year despite TMDB display year");
  saved.put("_saimoName","Translated display title");result=catalog.resolve(saved);
  ok(result.getJSONArray("videos").length()==3,"Stable provider ID recovers identity when saved title changed");
  saved.put("id","legacy-saved-id").put("_saimoName","Percy Jackson e os Olimpianos");result=catalog.resolve(saved);
  ok(result.getJSONArray("videos").length()==3&&result.optString("id").equals("legacy-saved-id"),"Unique exact provider name recovers old records without replacing their IDs");
  SaimoCatalog ambiguous=fixture(index+"Percy Jackson e os Olimpianos\t1999\t7\t1\n",header);
  boolean refused=false;try{ambiguous.resolve(saved);}catch(IOException expected){refused=true;}
  ok(refused,"Ambiguous legacy remakes are never silently substituted");
  JSONObject anime=catalog.browse("anime","P").get(0);anime.remove("_saimoYear");anime.put("year","2026");
  result=catalog.resolve(anime);ok(result.getJSONArray("videos").length()==1&&result.optString("_saimoYear").equals("2020"),"Anime history recovers original provider year too");
  // Optional smoke test with actual provider metadata downloaded separately; no playback asserted.
  if(args.length==3){String actualBases=new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(args[2])),"UTF-8");String actualIndex=new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(args[0])),"UTF-8");String chunk=new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(args[1])),"UTF-8");SaimoCatalog real=new SaimoCatalog((url,limit)->actualBases,(url,limit)->new StringReader(url.endsWith("series-P.txt")?actualIndex:chunk));JSONObject percy=null;for(JSONObject show:real.browse("series","P"))if(show.optString("_saimoName").equals("Percy Jackson e os Olimpianos"))percy=show;ok(percy!=null,"Percy Jackson is in current provider index");percy.remove("_saimoYear");percy.put("year","1900").put("_saimoChunk","999");JSONObject fresh=real.resolve(percy);ok(fresh.getJSONArray("videos").length()>0,"Actual Percy Jackson history fixture recovers episodes with stale year/chunk");boolean playable=true;for(JSONObject item:Repository.episodes(fresh))if(item.optJSONArray("streams")==null||item.optJSONArray("streams").length()==0)playable=false;ok(playable,"Recovered Percy episodes retain published playback sources");System.out.println("Current Percy episodes: "+fresh.getJSONArray("videos").length());}
  System.out.println("PASS: "+checks+" history / resume identity checks.");
 }
}
