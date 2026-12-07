package com.angel.caribbeantv;
import org.json.*;import java.util.*;import java.nio.file.*;
public final class TvTests {
 static int checks;static void check(boolean yes,String label){if(!yes)throw new AssertionError(label);checks++;System.out.println("OK · "+label);}
 public static void main(String[] args)throws Exception {
  java.io.File dir=Files.createTempDirectory("lumaplay-tmdb-test").toFile();int[] calls={0};
  Tmdb tmdb=new Tmdb(path->{calls[0]++;if(path.startsWith("tv/20/season/1"))return "{\"episodes\":[{\"episode_number\":1,\"name\":\"O começo\",\"overview\":\"Sinopse do episódio\"}]}";if(path.startsWith("search/"))return "{\"results\":[{\"id\":99,\"title\":\"Outro filme\",\"release_date\":\"2024-01-01\"},{\"id\":42,\"title\":\"Filme de teste\",\"release_date\":\"2024-01-01\"}]}";return "{\"id\":"+(path.startsWith("tv/")?20:42)+",\"title\":\"Filme de teste\",\"overview\":\"Uma história em português\",\"poster_path\":\"/poster.jpg\",\"backdrop_path\":\"/backdrop.jpg\",\"runtime\":123,\"vote_average\":8.5,\"release_date\":\"2024-01-01\",\"genres\":[{\"name\":\"Aventura\"}],\"credits\":{\"cast\":[{\"name\":\"Atriz de teste\"}]}}";},dir);
  JSONObject original=new JSONObject("{\"id\":\"provider:one\",\"type\":\"movie\",\"name\":\"Filme de teste\",\"year\":\"2024\",\"_saimoName\":\"Filme de teste (2024)\",\"streams\":[{\"url\":\"https://example.test/video.m3u8\",\"behaviorHints\":{\"proxyHeaders\":{\"request\":{\"Referer\":\"https://example.test/\"}}}}]}");
  JSONObject enriched=tmdb.enrich(original);
  check(enriched.optString("id").equals(original.optString("id")),"TMDB retains provider identity");
  check(enriched.getJSONArray("streams").toString().equals(original.getJSONArray("streams").toString()),"TMDB retains every source and required header");
  check(enriched.optString("_saimoName").equals(original.optString("_saimoName")),"Provider lookup name survives translated title");
  check(enriched.optString("description").contains("português"),"Portuguese synopsis enrichment");
  check(enriched.optString("poster").endsWith("w342/poster.jpg"),"TV memory-conscious poster size");
  check(enriched.optString("backdrop").endsWith("w1280/backdrop.jpg"),"Cinematic backdrop resolution");
  check(enriched.optInt("runtime")==123&&enriched.optString("cast").contains("Atriz"),"Runtime and cast enrichment");
  check(!original.has("description"),"Enrichment never mutates source object");
  int before=calls[0];tmdb.enrich(original);check(calls[0]==before,"Metadata disk cache avoids repeated network requests");
  Tmdb offline=new Tmdb(path->{throw new java.io.IOException("offline");},dir);check(offline.enrich(original).optString("description").contains("português"),"Cached metadata survives offline service");
  check(!Tmdb.sameTitle(original,new JSONObject("{\"title\":\"Filme de teste\",\"release_date\":\"1999-01-01\"}")),"Remakes with different year never matched blindly");
  check(!Tmdb.sameTitle(original,new JSONObject("{\"title\":\"Outro filme\",\"release_date\":\"2024-01-01\"}")),"Unrelated search result rejected");
  JSONObject show=new JSONObject("{\"id\":\"show:one\",\"type\":\"series\",\"_tmdbId\":\"20\",\"name\":\"Série\",\"videos\":[{\"id\":\"show:1:1\",\"season\":1,\"episode\":1,\"streams\":[{\"url\":\"https://example.test/episode.mp4\"}]}]}");
  tmdb.season(show,1);check(show.getJSONArray("videos").getJSONObject(0).optString("title").equals("O começo"),"Episode metadata matched by season and episode number");check(show.getJSONArray("videos").getJSONObject(0).getJSONArray("streams").length()==1,"Episode enrichment preserves playback link");
  for(int mode=0;mode<3;mode++)check(VideoEnhancement.effectiveMode(mode,true,true)==0,"HDR bypass mode "+mode);
  check(VideoEnhancement.effectiveMode(2,false,false)==1,"Unsupported 4K gracefully falls back to Full HD");check(VideoEnhancement.effectiveMode(2,false,true)==2,"4K enabled only on capable output");check(VideoEnhancement.effectiveMode(0,false,true)==0,"Original mode has no enhancement");
  check(CatalogWindow.start(0,0)==0&&CatalogWindow.end(0,0)==0,"Empty catalogue safe bounds");check(CatalogWindow.start(1,81)==80&&CatalogWindow.end(1,81)==81,"Last catalogue page retains final title");check(CatalogWindow.start(999,81)==80,"Pagination clamps oversized page");check(CatalogWindow.start(-1,200)==0,"Pagination clamps negative page");
  int covered=0;for(int page=0;page<59;page++)covered+=CatalogWindow.end(page,4651)-CatalogWindow.start(page,4651);check(covered==4651,"Every one of 4,651 catalogue items reachable exactly once");
  check(CatalogWindow.columns(800)>=2&&CatalogWindow.columns(800)<=7,"TV poster grid remains bounded");
  System.out.println("PASS: "+checks+" TV / TMDB / upscaling policy / pagination checks.");
 }
}
