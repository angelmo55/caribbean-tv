package com.angel.caribbeantv;
import org.json.*;
public final class CastSourceTests {
 static int checks;static void ok(boolean test,String message){if(!test)throw new AssertionError(message);checks++;System.out.println("OK · "+message);}
 public static void main(String[] args)throws Exception{
  ok(!CastSource.problem(null).isEmpty(),"Missing remote source is rejected before local playback is paused");
  ok(!CastSource.problem(new JSONObject().put("url","file:///private/video.mp4")).isEmpty(),"Phone-private files are not advertised as TV URLs");
  ok(!CastSource.problem(new JSONObject().put("url","magnet:?xt=test")).isEmpty(),"Torrent URI is never sent as a direct Cast media URL");
  JSONObject direct=new JSONObject().put("url","https://media.example/video.mp4?token=keep");
  String original=direct.toString();ok(CastSource.problem(direct).isEmpty(),"Direct HTTP/HTTPS media may be offered to receiver");
  ok(original.equals(direct.toString()),"Cast validation does not rewrite signed media query parameters");
  JSONObject restricted=new JSONObject(direct.toString()).put("behaviorHints",new JSONObject().put("proxyHeaders",new JSONObject().put("request",new JSONObject().put("Referer","https://provider.example/"))));
  ok(!CastSource.problem(restricted).isEmpty(),"Required access headers are rejected rather than silently dropped");
  ok(restricted.getJSONObject("behaviorHints").getJSONObject("proxyHeaders").getJSONObject("request").has("Referer"),"Local playback access headers stay intact after Cast rejection");
  ok(CastSource.mime(StreamProbe.HLS).equals("application/vnd.apple.mpegurl"),"HLS type is normalized for Google receiver");
  ok(CastSource.mime(StreamProbe.DASH).equals("application/dash+xml"),"DASH detection is preserved");
  ok(CastSource.mime("video/mp4").equals("video/mp4"),"MP4 type remains unchanged");
  ok(CastSource.mime(null).equals("video/mp4"),"Missing MIME fallback has an explicit media type");
  System.out.println("PASS: "+checks+" Cast source compatibility / MIME / header preservation checks.");
 }
}
