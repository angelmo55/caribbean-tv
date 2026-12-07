package com.angel.caribbeantv;
import org.json.*;import java.util.*;
final class Repository {
 final Tmdb tmdb=new Tmdb(App.instance);
 final CatalogDisk catalogCache=new CatalogDisk(new java.io.File(App.instance.getCacheDir(),"catalogues"),(url,limit)->Net.open(url,limit,Collections.emptyMap()));
 final SaimoCatalog catalog=new SaimoCatalog((url,limit)->CatalogText.read(catalogCache,url,limit),catalogCache);private Map<String,JSONObject> artwork;private long artworkTime;private final Map<String,String> descriptions=new java.util.concurrent.ConcurrentHashMap<>();
 synchronized void art(List<JSONObject> items)throws Exception{
  if(artwork==null||System.currentTimeMillis()-artworkTime>900000){
   artwork=Collections.emptyMap();artworkTime=System.currentTimeMillis();
   String body=CatalogText.read(catalogCache,SaimoCatalog.VIDEOS+"fichas.txt",8000000),base="https://image.tmdb.org/t/p/w342";Map<String,JSONObject> map=new HashMap<>();
   for(String line:body.split("\r?\n")){if(line.startsWith("capa:")){String u=line.substring(5).trim();if(PlaybackRoutes.isWeb(u))base=u.replaceAll("/+$","");}String[] f=line.split("\t",-1);if(f.length<4)continue;JSONObject image=new JSONObject();String url=f[3].startsWith("/")?base+f[3]:f[3];if(PlaybackRoutes.isWeb(url))image.put("poster",url);image.put("_tmdbId",f[2]);if(f.length>4)image.put("genres",f[4]);map.put(f[0]+"|"+f[1],image);}artwork=map;artworkTime=System.currentTimeMillis();
  }
  for(JSONObject item:items){String kind="movie".equals(item.optString("type"))?"f":"s";JSONObject image=artwork.get(kind+"|"+item.optString("_saimoName",item.optString("name")));if(image!=null)for(Iterator<String> it=image.keys();it.hasNext();){String k=it.next();item.put(k,image.get(k));}}
 }
 JSONObject detail(JSONObject item)throws Exception{JSONObject full=catalog.resolve(item);try{art(Collections.singletonList(full));}catch(Exception ignored){}try{full=tmdb.enrich(full);List<JSONObject> eps=episodes(full);if(!eps.isEmpty())tmdb.season(full,eps.get(0).optInt("season",1));}catch(Exception ignored){}return full;}
 String synopsis(JSONObject item){
  if(!item.optString("description").isEmpty())return item.optString("description");
  try{String plot=tmdb.enrich(item).optString("description");if(!plot.isEmpty())return plot;}catch(Exception ignored){}
  String id=item.optString("id");if(descriptions.containsKey(id))return descriptions.get(id);String result="";
  try{String title=item.optString("name"),year=item.optString("year"),tmdb=item.optString("_tmdbId"),type="movie".equals(item.optString("type"))?"movie":"series",base="https://fonte.example.invalid/";
   String query=java.net.URLEncoder.encode(title,"UTF-8").replace("+","%20");JSONArray matches=new JSONObject(Net.text(base+"catalog/"+type+"/top/search="+query+".json",2000000)).optJSONArray("metas");
   for(int i=0;matches!=null&&i<Math.min(matches.length(),3);i++){JSONObject candidate=matches.optJSONObject(i);if(candidate==null||!candidate.optString("id").matches("tt[0-9]+"))continue;JSONObject meta=new JSONObject(Net.text(base+"meta/"+type+"/"+candidate.optString("id")+".json",2000000)).optJSONObject("meta");if(meta==null)continue;
    boolean correct=!tmdb.isEmpty()?tmdb.equals(meta.optString("moviedb_id")):SaimoCatalog.searchKey(title).equals(SaimoCatalog.searchKey(meta.optString("name")))&&(year.isEmpty()||meta.optString("year",meta.optString("releaseInfo")).startsWith(year));
    if(correct){result=meta.optString("description");break;}
   }
  }catch(Exception ignored){}if(descriptions.size()>64)descriptions.clear();descriptions.put(id,result);return result;
 }
 void refresh(){descriptions.clear();catalog.refresh();synchronized(this){artwork=null;}}
 static List<JSONObject> array(JSONArray array){List<JSONObject> out=new ArrayList<>();if(array!=null)for(int i=0;i<array.length();i++)if(array.optJSONObject(i)!=null)out.add(array.optJSONObject(i));return out;}
 static List<JSONObject> episodes(JSONObject m){List<JSONObject> out=array(m.optJSONArray("videos"));Collections.sort(out,(a,b)->{int s=Integer.compare(a.optInt("season"),b.optInt("season"));return s!=0?s:Integer.compare(a.optInt("episode"),b.optInt("episode"));});return out;}
}
