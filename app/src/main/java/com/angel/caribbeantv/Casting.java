package com.angel.caribbeantv;

import android.app.*;import android.content.*;import android.content.res.Configuration;import android.net.Uri;import android.view.*;import android.widget.*;import java.lang.ref.WeakReference;import org.json.*;
import androidx.mediarouter.app.MediaRouteButton;
import com.google.android.gms.cast.*;import com.google.android.gms.cast.framework.*;import com.google.android.gms.cast.framework.media.RemoteMediaClient;import com.google.android.gms.common.images.WebImage;

/** Google Cast sender. Receiver downloads media directly; no secret-header proxy. */
final class Casting {
 private CastContext context;private WeakReference<PlayerActivity> local=new WeakReference<>(null);
 PlaybackSession queue;private int request;
 static boolean television(Activity a){return (a.getResources().getConfiguration().uiMode&Configuration.UI_MODE_TYPE_MASK)==Configuration.UI_MODE_TYPE_TELEVISION;}
 private CastContext init(Activity a){if(context==null){context=CastContext.getSharedInstance(a);context.getSessionManager().addSessionManagerListener(listener,CastSession.class);}return context;}
 CastSession session(){return context==null?null:context.getSessionManager().getCurrentCastSession();}
 RemoteMediaClient remote(){CastSession s=session();return s!=null&&s.isConnected()?s.getRemoteMediaClient():null;}
 boolean connected(){return remote()!=null;}
 void attach(PlayerActivity a){local=new WeakReference<>(a);}
 void detach(PlayerActivity a){if(local.get()==a)local.clear();}
 View button(Activity a){
  if(!television(a)){
   try{init(a);}catch(Exception error){/* Android screen sharing is still available. */}
  }
  return Glass.icon(a,"cast","Transmitir para a TV",()->options(a));
 }
 void options(Activity a){
  boolean active=connected();
  String google="Google Cast · Chromecast ou TV compatível";
  String smart="Smart TV · enviar vídeo por DLNA";
  String[] labels=active?new String[]{"Controles na TV",google,smart,"Desconectar da TV"}:new String[]{google,smart};
  Runnable[] actions=active
   ?new Runnable[]{()->controls(a),()->devices(a),()->dlna(a),this::disconnect}
   :new Runnable[]{()->devices(a),()->dlna(a)};
  new AlertDialog.Builder(a).setTitle("Transmitir para a TV")
   .setItems(labels,(dialog,index)->actions[index].run())
   .setNegativeButton("Voltar",null).show();
 }
 void devices(Activity a){try{init(a);MediaRouteButton button=new MediaRouteButton(a);button.setAlwaysVisible(true);CastButtonFactory.setUpMediaRouteButton(a,button);FrameLayout box=new FrameLayout(a);box.addView(button,new FrameLayout.LayoutParams(U.dp(a,60),U.dp(a,60),Gravity.CENTER));new AlertDialog.Builder(a).setTitle("Google Cast").setMessage("Celular e TV devem estar na mesma rede Wi-Fi. Toque no ícone para escolher a TV.").setView(box).setNeutralButton("Buscar TVs DLNA",(d,w)->dlna(a)).setNegativeButton("Voltar",null).show();}catch(Exception error){new AlertDialog.Builder(a).setTitle("Google Cast indisponível").setMessage("Verifique se os Serviços do Google Play estão instalados e atualizados. Você também pode buscar receptores DLNA.").setPositiveButton("Buscar TVs DLNA",(d,w)->dlna(a)).setNegativeButton("Voltar",null).show();}}
 void dlna(Activity activity){
  AlertDialog scanning=new AlertDialog.Builder(activity).setTitle("Buscando TVs DLNA")
    .setMessage("A TV precisa estar ligada e conectada à mesma rede local.")
    .setNegativeButton("Cancelar",null).show();
  App.instance.work(Dlna::discover,(receivers,error)->{
   if(activity.isFinishing()||activity.isDestroyed()||!scanning.isShowing())return;
   scanning.dismiss();
   if(error!=null||receivers.isEmpty()){
    new AlertDialog.Builder(activity).setTitle("Nenhuma TV DLNA encontrada")
      .setMessage("Confirme que a TV aceita reprodução remota por DLNA e está na mesma rede do celular.")
      .setPositiveButton("Buscar novamente",(dialog,which)->dlna(activity))
      .setNegativeButton("Voltar",null).show();
    return;
   }
   String[] labels=new String[receivers.size()];
   for(int i=0;i<labels.length;i++)labels[i]=receivers.get(i).name;
   new AlertDialog.Builder(activity).setTitle("Enviar vídeo à TV")
     .setItems(labels,(dialog,which)->sendDlna(activity,receivers.get(which)))
     .setNegativeButton("Voltar",null).show();
  });
 }
 private void sendDlna(Activity activity,Dlna.Receiver receiver){
  if(!(activity instanceof PlayerActivity)||!((PlayerActivity)activity).started){
   U.message(activity,"Escolha um vídeo","Abra um filme, série ou canal e use Transmitir no reprodutor.");
   return;
  }
  PlayerActivity screen=(PlayerActivity)activity;
  PlaybackSession media=screen.session;
  if(!LicenseStore.active(activity)||media==null)return;
  if(media.sources().isEmpty()){
   U.message(activity,"Sem fonte","Escolha outra fonte para transmitir.");
   return;
  }
  JSONObject source=media.sources().get(Math.min(media.source,media.sources().size()-1));
  String url=source.optString("url");
  if(!PlaybackRoutes.isWeb(url)||!StreamProbe.headers(source).isEmpty()){
   U.message(activity,"Fonte incompatível","Escolha uma fonte HTTP ou HTTPS que a TV possa abrir diretamente, sem cabeçalhos especiais.");
   return;
  }
  AlertDialog sending=new AlertDialog.Builder(activity).setTitle("Enviando vídeo")
    .setMessage(receiver.name).setCancelable(false).show();
  App.instance.work(()->{
   String mime=StreamProbe.hint(url);
   if(mime.isEmpty())mime=StreamProbe.detect(source);
   receiver.play(url,media.title(),CastSource.mime(mime));
   return true;
  },(sent,error)->{
   if(activity.isFinishing()||activity.isDestroyed())return;
   sending.dismiss();
   if(error!=null){
    U.message(activity,"Não foi possível transmitir","A TV pode não aceitar esta fonte ou formato. Tente outra fonte.");
    return;
   }
   boolean wasPlaying=screen.player!=null&&screen.player.getPlayWhenReady();
   if(screen.player!=null)screen.player.pause();
   new AlertDialog.Builder(activity).setTitle("Enviado para "+receiver.name)
     .setMessage("Se o vídeo não iniciar na TV, tente outra fonte.")
     .setNegativeButton("Fechar",null)
     .setPositiveButton("Parar na TV",(dialog,which)->App.instance.work(()->{
      receiver.stop();return true;
     },(stopped,stopError)->{
      if(activity.isFinishing()||activity.isDestroyed())return;
      if(stopError!=null)U.message(activity,"TV indisponível","Use o controle da TV para parar a reprodução.");
      else if(wasPlaying&&screen.player!=null)screen.player.play();
     })).show();
  });
 }
 boolean sendIfConnected(Activity a,PlaybackSession media,long position){if(!connected())return false;send(a,media,position);return true;}
 void send(Activity a,PlaybackSession media,long position){
  if(!LicenseStore.active(a)){a.startActivity(new Intent(a,ActivationActivity.class));return;}
  RemoteMediaClient client=remote();if(client==null){devices(a);return;}
  if(media.sources().isEmpty()){U.message(a,"Sem fonte","Escolha outra fonte para transmitir.");return;}
  JSONObject source=media.sources().get(Math.min(media.source,media.sources().size()-1));String problem=CastSource.problem(source);
  if(!problem.isEmpty()){new AlertDialog.Builder(a).setTitle("Fonte não compatível com transmissão direta").setMessage(problem).setPositiveButton("Outra fonte",(d,w)->sources(a,media,position)).setNeutralButton("Espelhar tela",(d,w)->dlna(a)).setNegativeButton("Voltar",null).show();return;}
  int ticket=++request;AlertDialog preparing=new AlertDialog.Builder(a).setTitle("Enviando para a TV").setMessage("Verificando o vídeo…").setNegativeButton("Cancelar",(d,w)->{if(ticket==request)request++;}).create();preparing.setOnCancelListener(d->{if(ticket==request)request++;});preparing.show();
  App.instance.work(()->{String hint=StreamProbe.hint(source.optString("url"));return hint.isEmpty()?StreamProbe.detect(source):hint;},(mime,error)->{
   if(ticket!=request||a.isFinishing()||a.isDestroyed())return;preparing.dismiss();if(error!=null||client!=remote()){U.message(a,"Não foi possível transmitir","Não foi possível verificar a fonte ou a conexão com a TV mudou. Tente outra fonte.");return;}
   MediaMetadata metadata=new MediaMetadata(MediaMetadata.MEDIA_TYPE_MOVIE);metadata.putString(MediaMetadata.KEY_TITLE,media.title());metadata.putString(MediaMetadata.KEY_SUBTITLE,media.live?"Caribbean TV · TV ao vivo":"Caribbean TV");String art=media.live?ChannelArtwork.image(media.item()):media.parent.optString("poster");if(PlaybackRoutes.isWeb(art))metadata.addImage(new WebImage(Uri.parse(art)));
   MediaInfo info=new MediaInfo.Builder(source.optString("url")).setContentType(CastSource.mime(mime)).setStreamType(media.live?MediaInfo.STREAM_TYPE_LIVE:MediaInfo.STREAM_TYPE_BUFFERED).setMetadata(metadata).build();
   client.load(new MediaLoadRequestData.Builder().setMediaInfo(info).setAutoplay(true).setCurrentTime(media.live?0:Math.max(0,position)).build()).setResultCallback(result->{
    if(ticket!=request||a.isFinishing()||a.isDestroyed())return;
    if(!result.getStatus().isSuccess()){new AlertDialog.Builder(a).setTitle("A TV não abriu esta fonte").setMessage("A fonte ou o formato pode não ser compatível com a TV. Escolha outra fonte ou tente espelhar a tela.").setPositiveButton("Outra fonte",(d,w)->sources(a,media,position)).setNeutralButton("Espelhar tela",(d,w)->dlna(a)).setNegativeButton("Voltar",null).show();return;}
    queue=media;App.instance.session=media;App.instance.remember(media.live?media.item():media.parent,media.live||"movie".equals(media.parent.optString("type"))?"":media.item().optString("id"));if(a instanceof PlayerActivity){PlayerActivity p=(PlayerActivity)a;if(p.player!=null)p.player.pause();controls(a);a.finish();}else if(!(a instanceof CastControlActivity))controls(a);
   });
  });
 }
 void sources(Activity a,PlaybackSession media,long position){String[] labels=new String[media.sources().size()];for(int i=0;i<labels.length;i++)labels[i]=(i+1)+" · "+media.sources().get(i).optString("name","Fonte");new AlertDialog.Builder(a).setTitle("Fonte para a TV").setItems(labels,(d,at)->{media.source=at;send(a,media,position);}).setNegativeButton("Voltar",null).show();}
 void controls(Activity a){if(connected())a.startActivity(new Intent(a,CastControlActivity.class));else devices(a);}
 void disconnect(){request++;if(context!=null)context.getSessionManager().endCurrentSession(true);queue=null;}
 private final SessionManagerListener<CastSession> listener=new SessionManagerListener<CastSession>(){
  private void started(){PlayerActivity a=local.get();if(a!=null&&!a.isFinishing()&&a.started&&a.player!=null)send(a,a.session,a.player.getCurrentPosition());}
  public void onSessionStarted(CastSession s,String id){started();}public void onSessionResumed(CastSession s,boolean suspended){}
  public void onSessionStarting(CastSession s){}public void onSessionStartFailed(CastSession s,int error){failure();}public void onSessionEnding(CastSession s){}public void onSessionEnded(CastSession s,int error){request++;queue=null;}public void onSessionResuming(CastSession s,String id){}public void onSessionResumeFailed(CastSession s,int error){failure();}public void onSessionSuspended(CastSession s,int reason){}
  private void failure(){PlayerActivity a=local.get();if(a!=null&&!a.isFinishing())U.message(a,"Conexão com a TV","Não foi possível conectar. Verifique se a TV e o celular estão na mesma rede.");}
 };
}
