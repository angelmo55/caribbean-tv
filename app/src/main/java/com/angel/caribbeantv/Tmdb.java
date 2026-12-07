package com.angel.caribbeantv;

import android.content.Context;
import org.json.*;
import java.io.*;
import java.net.URLEncoder;
import java.util.*;

/** Enriches a provider item without replacing its identity, episodes or playback links. */
final class Tmdb {
 interface Fetcher { String get(String path) throws Exception; }
 private final Fetcher fetcher;
 private final File cache;
 Tmdb(Context context) {
  cache=new File(context.getCacheDir(),"tmdb");cache.mkdirs();
  fetcher=path->{Properties p=new Properties();try(InputStream in=context.getAssets().open("personal.properties")){p.load(in);}String key=p.getProperty("tmdb.key","");if(key.isEmpty())throw new IOException("TMDB não configurado");return Net.text("https://api.themoviedb.org/3/"+path+(path.contains("?")?"&":"?")+"language=pt-BR&api_key="+key,2500000);};
 }
 Tmdb(Fetcher f,File directory){fetcher=f;cache=directory;cache.mkdirs();}
 private synchronized JSONObject get(String path)throws Exception {
  File f=new File(cache,Integer.toHexString(path.hashCode())+".json");
  if(f.isFile()&&System.currentTimeMillis()-f.lastModified()<3*86400000L)try{return new JSONObject(read(f));}catch(Exception ignored){}
  try{JSONObject result=new JSONObject(fetcher.get(path));try(FileOutputStream out=new FileOutputStream(f)){out.write(result.toString().getBytes("UTF-8"));}trim();return result;}catch(Exception error){if(f.isFile())return new JSONObject(read(f));throw error;}
 }
 private static String read(File f)throws Exception{if(f.length()>3000000)throw new IOException();try(InputStream in=new FileInputStream(f);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];for(int n;(n=in.read(b))!=-1;)out.write(b,0,n);return out.toString("UTF-8");}}
 private void trim(){File[] files=cache.listFiles();if(files==null||files.length<250)return;Arrays.sort(files,Comparator.comparingLong(File::lastModified));for(int i=0;i<files.length-200;i++)files[i].delete();}
 static String kind(JSONObject item){return "movie".equals(item.optString("type"))?"movie":"tv";}
 static boolean sameTitle(JSONObject item,JSONObject candidate){String key=SaimoCatalog.searchKey(item.optString("name"));boolean title=false;for(String field:new String[]{"title","name","original_title","original_name"})if(key.equals(SaimoCatalog.searchKey(candidate.optString(field))))title=true;String year=item.optString("year"),date=candidate.optString("release_date",candidate.optString("first_air_date"));return title&&(year.isEmpty()||date.startsWith(year));}
 JSONObject enrich(JSONObject original)throws Exception {
  JSONObject out=new JSONObject(original.toString());String type=kind(out),id=out.optString("_tmdbId");
  if(!id.matches("[0-9]+")){JSONArray candidates=get("search/"+type+"?include_adult=false&query="+URLEncoder.encode(out.optString("name"),"UTF-8")).optJSONArray("results");id="";for(int i=0;candidates!=null&&i<candidates.length();i++){JSONObject m=candidates.optJSONObject(i);if(m!=null&&sameTitle(out,m)){id=String.valueOf(m.optInt("id"));break;}}}
  if(id.isEmpty())return out;
  JSONObject meta=get(type+"/"+id+"?append_to_response=credits,content_ratings,release_dates");if(meta.optInt("id",-1)!=Integer.parseInt(id))return out;
  out.put("_tmdbId",id);String title=meta.optString("movie".equals(type)?"title":"name");if(!title.isEmpty())out.put("name",title);
  for(String[] pair:new String[][]{{"overview","description"},{"poster_path","poster"},{"backdrop_path","backdrop"}}){String value=meta.optString(pair[0]);if(!value.isEmpty()&&!"null".equals(value))out.put(pair[1],pair[0].endsWith("_path")?"https://image.tmdb.org/t/p/"+("backdrop".equals(pair[1])?"w1280":"w342")+value:value);}
  JSONArray genres=meta.optJSONArray("genres");List<String> labels=new ArrayList<>();for(int i=0;genres!=null&&i<genres.length();i++)labels.add(genres.getJSONObject(i).optString("name"));if(!labels.isEmpty())out.put("genres",androidlessJoin(labels," • "));
  out.put("rating",meta.optDouble("vote_average",0));out.put("runtime",meta.optInt("runtime",0));String date=meta.optString("release_date",meta.optString("first_air_date"));if(date.length()>=4)out.put("year",date.substring(0,4));
  JSONObject credits=meta.optJSONObject("credits");JSONArray cast=credits==null?null:credits.optJSONArray("cast");List<String> actors=new ArrayList<>();for(int i=0;cast!=null&&i<Math.min(5,cast.length());i++)actors.add(cast.getJSONObject(i).optString("name"));if(!actors.isEmpty())out.put("cast",androidlessJoin(actors,", "));
  return out;
 }
 void season(JSONObject item,int number)throws Exception {
  String id=item.optString("_tmdbId");if(!id.matches("[0-9]+"))return;JSONArray details=get("tv/"+id+"/season/"+number).optJSONArray("episodes"),videos=item.optJSONArray("videos");
  for(int i=0;videos!=null&&i<videos.length();i++){JSONObject ep=videos.optJSONObject(i);if(ep==null||ep.optInt("season")!=number)continue;for(int j=0;details!=null&&j<details.length();j++){JSONObject data=details.getJSONObject(j);if(data.optInt("episode_number")==ep.optInt("episode")){if(!data.optString("name").isEmpty())ep.put("title",data.optString("name"));ep.put("description",data.optString("overview"));break;}}}
 }
 static String androidlessJoin(List<String> words,String delimiter){StringBuilder b=new StringBuilder();for(String s:words){if(b.length()>0)b.append(delimiter);b.append(s);}return b.toString();}
}
