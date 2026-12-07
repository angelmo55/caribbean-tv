package com.angel.caribbeantv;
import org.json.*;import java.util.*;
final class ChannelArtwork {
 static String asset(String url){
  if(!PlaybackRoutes.isWeb(url))return "";
  try{byte[] hash=java.security.MessageDigest.getInstance("SHA-256").digest(url.getBytes("UTF-8"));StringBuilder name=new StringBuilder("channel-logos/");for(byte b:hash)name.append(String.format(Locale.ROOT,"%02x",b));return name.toString();}catch(Exception ignored){return "";}
 }
 static String image(JSONObject m){if("live".equals(m.optString("type"))&&PlaybackRoutes.isWeb(m.optString("logo")))return m.optString("logo");String poster=m.optString("poster");return PlaybackRoutes.isWeb(poster)?poster:m.optString("backdrop");}
 static boolean repair(JSONObject saved,List<JSONObject> channels)throws JSONException {if(!"live".equals(saved.optString("type")))return false;for(JSONObject fresh:channels)if(saved.optString("id").equals(fresh.optString("id"))){String logo=fresh.optString("logo");if(!PlaybackRoutes.isWeb(logo))return false;boolean changed=!logo.equals(saved.optString("logo"))||!logo.equals(saved.optString("poster"));saved.put("logo",logo).put("poster",logo);if(fresh.has("group"))saved.put("group",fresh.optString("group"));return changed;}return false;}
}
