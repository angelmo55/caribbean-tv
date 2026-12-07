package com.angel.caribbeantv;
import android.app.*;import android.content.*;import android.net.Uri;import org.json.*;import java.util.*;
final class Vlc {
 static boolean open(Activity a,JSONObject source,String title){String url=source.optString("url");if(!PlaybackRoutes.isWeb(url))return false;Intent intent=new Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(url),"video/*").setPackage("org.videolan.vlc").putExtra("title",title);
  JSONObject hints=source.optJSONObject("behaviorHints"),proxy=hints==null?null:hints.optJSONObject("proxyHeaders"),headers=proxy==null?null:proxy.optJSONObject("request");
  if(headers!=null){ArrayList<String> values=new ArrayList<>();for(Iterator<String> k=headers.keys();k.hasNext();){String key=k.next(),value=headers.optString(key);values.add(key);values.add(value);if("Referer".equalsIgnoreCase(key))intent.putExtra("http-referrer",value);if("User-Agent".equalsIgnoreCase(key))intent.putExtra("http-user-agent",value);}intent.putExtra("http-header-fields",values.toArray(new String[0]));}
  try{a.startActivity(intent);return true;}catch(ActivityNotFoundException e){new AlertDialog.Builder(a).setTitle(U.tr(a,"VLC não está instalado","VLC no está instalado","VLC is not installed")).setMessage(U.tr(a,"Instale o VLC ou use o ExoPlayer integrado.","Instala VLC o utiliza ExoPlayer integrado.","Install VLC or use the built-in ExoPlayer.")).setPositiveButton("Google Play",(d,w)->{try{a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://play.google.com/store/apps/details?id=org.videolan.vlc")));}catch(Exception ignored){}}).setNegativeButton("OK",null).show();return false;}
 }
}
