package com.angel.caribbeantv;
import org.json.JSONObject;
/** Capability checks for Google's unmodified default receiver, before local playback is paused. */
final class CastSource {
 static String problem(JSONObject source){if(source==null||!PlaybackRoutes.isWeb(source.optString("url")))return "Esta fonte não tem um endereço HTTP/HTTPS de vídeo compatível.";if(!StreamProbe.headers(source).isEmpty())return "Esta fonte exige cabeçalhos de acesso que o receptor padrão do Google Cast não recebe. Escolha outra fonte ou use o espelhamento da tela pelo Android.";return "";}
 static String mime(String detected){if(detected==null||detected.isEmpty())return "video/mp4";if("application/x-mpegURL".equalsIgnoreCase(detected))return "application/vnd.apple.mpegurl";return detected;}
}
