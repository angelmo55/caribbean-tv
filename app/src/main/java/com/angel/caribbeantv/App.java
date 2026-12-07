package com.angel.caribbeantv;
import android.app.Application;import android.content.*;import android.os.*;import org.json.*;import java.util.*;import java.util.concurrent.*;
public final class App extends Application {
 final Casting casting=new Casting();
 static App instance;final ExecutorService io=Executors.newFixedThreadPool(3);final Handler main=new Handler(Looper.getMainLooper());Repository repo;android.content.SharedPreferences prefs;
 PlaybackSession session;long lastArtworkRepair;
 boolean repairLiveArtwork(List<JSONObject> channels){boolean changed=false;for(String key:new String[]{"history","favorites"}){List<JSONObject> saved=stored(key);boolean listChanged=false;for(JSONObject item:saved)try{listChanged|=ChannelArtwork.repair(item,channels);}catch(Exception ignored){}if(listChanged){prefs.edit().putString(key,new JSONArray(saved).toString()).apply();changed=true;}}return changed;}

 @Override public void onCreate(){super.onCreate();instance=this;prefs=getSharedPreferences("luma",0);prefs.edit().putString("lang","pt").putBoolean("landscape",true).apply();repo=new Repository();new LicenseGuard(this);}
 interface Work<T>{T run()throws Exception;}interface Done<T>{void done(T value,Exception error);}
 <T>void work(Work<T> task,Done<T> done){io.execute(()->{try{T result=task.run();main.post(()->done.done(result,null));}catch(Exception error){main.post(()->done.done(null,error));}});}
 List<JSONObject> stored(String name){List<JSONObject> out=new ArrayList<>();try{JSONArray a=new JSONArray(prefs.getString(name,"[]"));for(int i=0;i<a.length();i++)if(a.optJSONObject(i)!=null)out.add(a.optJSONObject(i));}catch(Exception ignored){}return out;}
 boolean favorite(JSONObject m){for(JSONObject x:stored("favorites"))if(x.optString("id").equals(m.optString("id")))return true;return false;}
 void toggle(JSONObject m){List<JSONObject> all=stored("favorites");boolean found=false;for(Iterator<JSONObject> i=all.iterator();i.hasNext();)if(i.next().optString("id").equals(m.optString("id"))){i.remove();found=true;}if(!found)all.add(compact(m));prefs.edit().putString("favorites",new JSONArray(all).toString()).apply();}
 static JSONObject compact(JSONObject m){JSONObject out=new JSONObject();for(String k:new String[]{"id","type","name","year","poster","description","_saimoName","_saimoYear","_saimoLetter","_saimoChunk","_resumeEpisode","_tmdbId","backdrop","rating","runtime","genres","logo","group"})try{if(m.has(k))out.put(k,m.get(k));}catch(Exception ignored){}if("live".equals(out.optString("type"))&&PlaybackRoutes.isWeb(out.optString("logo")))try{out.put("poster",out.optString("logo"));}catch(Exception ignored){}return out;}
 void remember(JSONObject m,String episode){try{JSONObject value=compact(m);if(episode!=null&&!episode.isEmpty())value.put("_resumeEpisode",episode);List<JSONObject> all=stored("history");for(Iterator<JSONObject> it=all.iterator();it.hasNext();)if(it.next().optString("id").equals(m.optString("id")))it.remove();all.add(0,value);while(all.size()>30)all.remove(all.size()-1);prefs.edit().putString("history",new JSONArray(all).toString()).apply();}catch(Exception ignored){}}
}
