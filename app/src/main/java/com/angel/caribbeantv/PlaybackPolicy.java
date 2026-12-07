package com.angel.caribbeantv;
import java.util.*;import org.json.*;
/** State rules isolated from Views so rotations/fallbacks can be regression tested. */
final class PlaybackPolicy {
 private int limit=4;void setLimit(int count){limit=Math.max(1,Math.min(12,count));}
 static boolean retryable(int code){return code==1003||code>=2000&&code<6000;}
 private final Set<String> tried=new HashSet<>();
 void reset(){tried.clear();}void started(JSONObject source){tried.add(PlaybackRoutes.key(source));}
 int next(List<JSONObject> sources,int current){if(tried.size()>=limit)return -1;for(int n=1;n<=sources.size();n++){int i=(current+n)%sources.size();JSONObject s=sources.get(i);if(PlaybackRoutes.isWeb(s.optString("url"))&&!tried.contains(PlaybackRoutes.key(s)))return i;}return -1;}
 static boolean spinner(int state,boolean playWhenReady,boolean rendered,boolean error){return state==2&&playWhenReady&&!rendered&&!error;}
 static int columns(int availableDp,boolean channels){return Math.max(2,Math.min(6,availableDp/(channels?120:116)));}
 static int sidebar(int widthDp){return Math.max(165,Math.min(240,widthDp*27/100));}
}
