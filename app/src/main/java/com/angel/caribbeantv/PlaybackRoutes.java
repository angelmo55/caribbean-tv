package com.angel.caribbeantv;
import org.json.JSONObject;
final class PlaybackRoutes {
 static boolean isWeb(String s){return s!=null&&s.matches("(?i)^https?://[^\\s]+$");}
 static String key(JSONObject s){return s==null?"":s.optString("url")+"|"+s.optJSONObject("behaviorHints");}
}
